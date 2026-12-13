package com.youyun.zymusic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

@Composable
fun FlowCoverBackground(
    coverUrl: String,
    playing: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(coverUrl) { mutableStateOf(ImageCache.cached(coverUrl)) }
    var glFailed by remember { mutableStateOf(false) }
    LaunchedEffect(coverUrl) {
        if (coverUrl.isNotBlank() && bitmap == null) {
            bitmap = withContext(Dispatchers.IO) { ImageCache.load(context.applicationContext, coverUrl) }
        }
    }
    Box(modifier = modifier.background(Color(0xFF1A1D26))) {
        val bmp = bitmap
        if (glFailed) {
            if (bmp != null) {
                val small = remember(bmp) {
                    runCatching { Bitmap.createScaledBitmap(bmp, 48, 48, true) }.getOrNull()
                }
                if (small != null) {
                    Image(
                        bitmap = small.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
        } else {
            val lifecycleOwner = LocalLifecycleOwner.current
            var glView by remember { mutableStateOf<FlowTextureView?>(null) }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE -> glView?.setResumed(false)
                        Lifecycle.Event.ON_RESUME -> glView?.setResumed(true)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    glView?.release()
                }
            }
            AndroidView(
                factory = { ctx ->
                    FlowTextureView(ctx).also { view ->
                        view.isOpaque = true
                        view.onGlFailed = { glFailed = true }
                        glView = view
                    }
                },
                update = { view ->
                    view.setPlaybackState(playing = playing, active = active)
                    if (bmp != null && view.lastBitmap !== bmp) {
                        view.lastBitmap = bmp
                        view.setCoverBitmap(bmp)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

class FlowTextureView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {
    var onGlFailed: (() -> Unit)? = null
    var lastBitmap: Bitmap? = null

    @Volatile private var playing = false
    @Volatile private var active = true
    @Volatile private var resumed = true
    @Volatile private var surfaceReady = false
    @Volatile private var released = false
    @Volatile private var pendingBitmap: Bitmap? = null
    @Volatile private var dirtyFrames = 5
    private var surfaceTextureRef: SurfaceTexture? = null
    private var renderThread: Thread? = null
    private val lock = Object()

    init {
        surfaceTextureListener = this
    }

    fun setPlaybackState(playing: Boolean, active: Boolean) {
        if (this.playing != playing || this.active != active) {
            this.playing = playing
            this.active = active
            dirtyFrames = maxOf(dirtyFrames, 3)
            wake()
        }
    }

    fun setCoverBitmap(bitmap: Bitmap) {
        pendingBitmap = bitmap
        dirtyFrames = maxOf(dirtyFrames, 5)
        wake()
    }

    fun setResumed(value: Boolean) {
        resumed = value
        if (value) dirtyFrames = maxOf(dirtyFrames, 3)
        wake()
    }

    fun release() {
        released = true
        wake()
    }

    private fun wake() {
        synchronized(lock) { lock.notifyAll() }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        surfaceTextureRef = surface
        surface.setDefaultBufferSize(maxOf(1, width / 2), maxOf(1, height / 2))
        surfaceReady = true
        dirtyFrames = maxOf(dirtyFrames, 5)
        startThread()
        wake()
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        surface.setDefaultBufferSize(maxOf(1, width / 2), maxOf(1, height / 2))
        dirtyFrames = maxOf(dirtyFrames, 3)
        wake()
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        surfaceReady = false
        wake()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    private fun startThread() {
        if (renderThread?.isAlive == true) return
        renderThread = Thread({ renderLoop() }, "flow-gl").apply {
            isDaemon = true
            start()
        }
    }

    private fun renderLoop() {
        val egl = EglCore()
        if (!egl.init()) {
            post { onGlFailed?.invoke() }
            return
        }
        val renderer = FlowRenderer()
        var eglSurface: EGLSurface? = null
        var programReady = false
        try {
            while (!released) {
                val st = surfaceTextureRef
                if (!surfaceReady || st == null) {
                    synchronized(lock) { lock.wait(200) }
                    continue
                }
                if (eglSurface == null) {
                    eglSurface = egl.createWindowSurface(st)
                    if (eglSurface == null) {
                        post { onGlFailed?.invoke() }
                        return
                    }
                    egl.makeCurrent(eglSurface)
                    programReady = renderer.initProgram()
                    if (!programReady) {
                        post { onGlFailed?.invoke() }
                        return
                    }
                    dirtyFrames = maxOf(dirtyFrames, 5)
                }
                val shouldDraw = resumed && active && (playing || renderer.isCrossfading() || dirtyFrames > 0)
                if (!shouldDraw) {
                    synchronized(lock) { lock.wait(200) }
                    continue
                }
                egl.makeCurrent(eglSurface)
                val w = maxOf(1, width / 2)
                val h = maxOf(1, height / 2)
                pendingBitmap?.let { bmp ->
                    if (bmp !== renderer.uploadedBitmap) renderer.uploadBitmap(bmp)
                }
                renderer.draw(w, h, playing)
                egl.swapBuffers(eglSurface)
                if (dirtyFrames > 0) dirtyFrames--
                Thread.sleep(33)
            }
        } catch (_: InterruptedException) {
        } catch (_: Exception) {
            post { onGlFailed?.invoke() }
        } finally {
            eglSurface?.let { egl.destroySurface(it) }
            egl.release()
        }
    }
}

private class EglCore {
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var config: EGLConfig? = null

    fun init(): Boolean {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display == EGL14.EGL_NO_DISPLAY) return false
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) return false
        val attribList = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!EGL14.eglChooseConfig(display, attribList, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] <= 0) return false
        config = configs[0]
        val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
        return context != EGL14.EGL_NO_CONTEXT
    }

    fun createWindowSurface(surfaceTexture: SurfaceTexture): EGLSurface? {
        val attribs = intArrayOf(EGL14.EGL_NONE)
        val surface = EGL14.eglCreateWindowSurface(display, config, surfaceTexture, attribs, 0)
        return if (surface == EGL14.EGL_NO_SURFACE) null else surface
    }

    fun makeCurrent(surface: EGLSurface) {
        EGL14.eglMakeCurrent(display, surface, surface, context)
    }

    fun swapBuffers(surface: EGLSurface) {
        EGL14.eglSwapBuffers(display, surface)
    }

    fun destroySurface(surface: EGLSurface) {
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(display, surface)
    }

    fun release() {
        if (display != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
            EGL14.eglTerminate(display)
        }
        display = EGL14.EGL_NO_DISPLAY
        context = EGL14.EGL_NO_CONTEXT
    }
}

private class FlowRenderer {
    private var program = 0
    private var positionHandle = 0
    private var texCurrentHandle = 0
    private var texPrevHandle = 0
    private var timeHandle = 0
    private var mixHandle = 0
    private var uvScaleHandle = 0
    private var hasTexHandle = 0
    private var texCurrent = 0
    private var texPrev = 0
    private var texAspect = 1f
    private var mixStartMs = 0L
    @Volatile private var crossfading = false
    private var flowTime = 0f
    private var lastFrameMs = 0L
    @Volatile var uploadedBitmap: Bitmap? = null

    private val vertices: FloatBuffer = ByteBuffer
        .allocateDirect(8 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
            position(0)
        }

    fun isCrossfading(): Boolean = crossfading

    fun initProgram(): Boolean {
        GLES20.glClearColor(0.16f, 0.18f, 0.28f, 1f)
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        if (vertexShader == 0 || fragmentShader == 0) return false
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) return false
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        texCurrentHandle = GLES20.glGetUniformLocation(program, "uTexCurrent")
        texPrevHandle = GLES20.glGetUniformLocation(program, "uTexPrev")
        timeHandle = GLES20.glGetUniformLocation(program, "uTime")
        mixHandle = GLES20.glGetUniformLocation(program, "uMix")
        uvScaleHandle = GLES20.glGetUniformLocation(program, "uUvScale")
        hasTexHandle = GLES20.glGetUniformLocation(program, "uHasTex")
        texCurrent = 0
        texPrev = 0
        crossfading = false
        uploadedBitmap = null
        return true
    }

    fun uploadBitmap(bitmap: Bitmap) {
        if (program == 0) return
        val scaled = if (bitmap.width > 256 || bitmap.height > 256) {
            val ratio = 256f / maxOf(bitmap.width, bitmap.height)
            runCatching {
                Bitmap.createScaledBitmap(
                    bitmap,
                    maxOf(1, (bitmap.width * ratio).toInt()),
                    maxOf(1, (bitmap.height * ratio).toInt()),
                    true
                )
            }.getOrNull()
        } else null
        val source = scaled ?: bitmap
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        val texId = textures[0]
        if (texId == 0) {
            if (scaled != null && scaled !== bitmap) scaled.recycle()
            return
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        runCatching { GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, source, 0) }
        texAspect = source.width.toFloat() / maxOf(1, source.height)
        if (scaled != null && scaled !== bitmap) scaled.recycle()
        if (texCurrent == 0) {
            texCurrent = texId
            crossfading = false
        } else {
            if (texPrev != 0) GLES20.glDeleteTextures(1, intArrayOf(texPrev), 0)
            texPrev = texCurrent
            texCurrent = texId
            mixStartMs = System.currentTimeMillis()
            crossfading = true
        }
        uploadedBitmap = bitmap
    }

    fun draw(width: Int, height: Int, playing: Boolean) {
        GLES20.glViewport(0, 0, width, height)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (program == 0) return
        val now = System.currentTimeMillis()
        if (lastFrameMs > 0L) {
            val delta = ((now - lastFrameMs).coerceIn(0L, 100L)) / 1000f
            flowTime += if (playing) delta else delta * 0.25f
        }
        lastFrameMs = now
        val mix = if (crossfading) {
            val progress = ((now - mixStartMs) / 800f).coerceIn(0f, 1f)
            if (progress >= 1f) {
                crossfading = false
                if (texPrev != 0) {
                    GLES20.glDeleteTextures(1, intArrayOf(texPrev), 0)
                    texPrev = 0
                }
            }
            progress
        } else 1f

        GLES20.glUseProgram(program)
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 2, GLES20.GL_FLOAT, false, 0, vertices)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCurrent)
        GLES20.glUniform1i(texCurrentHandle, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (texPrev != 0) texPrev else texCurrent)
        GLES20.glUniform1i(texPrevHandle, 1)

        val screenAspect = width.toFloat() / maxOf(1, height)
        val uvScaleX: Float
        val uvScaleY: Float
        if (screenAspect < texAspect) {
            uvScaleX = screenAspect / texAspect
            uvScaleY = 1f
        } else {
            uvScaleX = 1f
            uvScaleY = texAspect / screenAspect
        }
        GLES20.glUniform2f(uvScaleHandle, uvScaleX, uvScaleY)
        GLES20.glUniform1f(timeHandle, flowTime)
        GLES20.glUniform1f(mixHandle, mix)
        GLES20.glUniform1f(hasTexHandle, if (texCurrent != 0) 1f else 0f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(positionHandle)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) return 0
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec2 aPosition;
            varying vec2 vUv;
            void main() {
                vUv = aPosition * 0.5 + 0.5;
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vUv;
            uniform sampler2D uTexCurrent;
            uniform sampler2D uTexPrev;
            uniform float uTime;
            uniform float uMix;
            uniform vec2 uUvScale;
            uniform float uHasTex;

            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
            }
            float noise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                return mix(
                    mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
                    mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x),
                    u.y
                );
            }
            float fbm(vec2 p) {
                float value = 0.0;
                float amplitude = 0.55;
                for (int i = 0; i < 3; i++) {
                    value += amplitude * noise(p);
                    p = p * 2.03 + vec2(11.7, 7.3);
                    amplitude *= 0.5;
                }
                return value;
            }
            vec3 sampleBlur(sampler2D tex, vec2 uv) {
                vec3 color = texture2D(tex, uv).rgb;
                float total = 1.0;
                for (int i = 0; i < 24; i++) {
                    float fi = float(i);
                    float angle = fi * 2.39996;
                    float radius = 0.20 * sqrt((fi + 0.5) / 24.0);
                    vec2 offset = vec2(cos(angle), sin(angle)) * radius;
                    offset.x *= uUvScale.x;
                    color += texture2D(tex, uv + offset).rgb;
                    total += 1.0;
                }
                return color / total;
            }
            void main() {
                vec2 uv = (vUv - 0.5) * uUvScale + 0.5;
                uv.y = 1.0 - uv.y;
                float zoom = 1.08 + 0.05 * sin(uTime * 0.10);
                uv = (uv - 0.5) / zoom + 0.5;
                vec2 p = vUv * vec2(1.7, 2.7);
                vec2 warp = vec2(
                    fbm(p + vec2(uTime * 0.055, uTime * 0.024)),
                    fbm(p + vec2(5.2 - uTime * 0.04, 1.3 + uTime * 0.034))
                ) - 0.5;
                uv += warp * 0.17;
                vec3 color;
                if (uHasTex < 0.5) {
                    float n = fbm(p + vec2(uTime * 0.05, -uTime * 0.03));
                    vec3 deep = vec3(0.16, 0.20, 0.42);
                    vec3 violet = vec3(0.38, 0.22, 0.55);
                    vec3 rose = vec3(0.55, 0.28, 0.38);
                    color = mix(deep, violet, smoothstep(0.25, 0.75, n));
                    color = mix(color, rose, smoothstep(0.55, 0.95, fbm(p * 1.3 - uTime * 0.04)));
                    color = mix(color, color * 0.75, vUv.y * 0.35);
                } else {
                    vec3 current = sampleBlur(uTexCurrent, uv);
                    vec3 previous = sampleBlur(uTexPrev, uv);
                    color = mix(previous, current, uMix);
                    float gray = dot(color, vec3(0.299, 0.587, 0.114));
                    color = mix(vec3(gray), color, 1.38);
                    color = mix(color, sqrt(max(color, vec3(0.0))), 0.22);
                    color *= 0.80;
                    color = color * 0.97 + 0.022;
                }
                float vignette = smoothstep(1.30, 0.45, length(vUv - 0.5) * 1.6);
                color *= mix(0.90, 1.0, vignette);
                gl_FragColor = vec4(color, 1.0);
            }
        """
    }
}
