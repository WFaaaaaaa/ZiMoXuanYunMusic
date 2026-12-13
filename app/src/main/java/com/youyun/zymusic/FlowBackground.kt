package com.youyun.zymusic

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.os.Handler
import android.os.Looper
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
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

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
    Box(modifier = modifier.background(Color(0xFF101216))) {
        val bmp = bitmap
        if (glFailed) {
            if (bmp != null) {
                val small = remember(bmp) {
                    runCatching { Bitmap.createScaledBitmap(bmp, 40, 40, true) }.getOrNull()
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
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
        } else {
            val lifecycleOwner = LocalLifecycleOwner.current
            var glView by remember { mutableStateOf<FlowGlView?>(null) }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE -> glView?.pauseRendering()
                        Lifecycle.Event.ON_RESUME -> glView?.resumeRendering()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    glView?.pauseRendering()
                }
            }
            AndroidView(
                factory = { ctx ->
                    FlowGlView(ctx).also { view ->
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

class FlowGlView(context: Context) : GLSurfaceView(context) {
    var onGlFailed: (() -> Unit)? = null
    var lastBitmap: Bitmap? = null
    private val renderer = FlowRenderer { post { onGlFailed?.invoke() } }
    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var playing = false
    @Volatile private var active = true
    @Volatile private var lifecycleResumed = true
    @Volatile private var dirtyFrames = 3
    private var loopRunning = false

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!shouldRender()) {
                loopRunning = false
                return
            }
            requestRender()
            if (dirtyFrames > 0) dirtyFrames--
            handler.postDelayed(this, 33L)
        }
    }

    init {
        runCatching {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = RENDERMODE_WHEN_DIRTY
        }.onFailure { post { onGlFailed?.invoke() } }
    }

    private fun shouldRender(): Boolean =
        lifecycleResumed && active && (playing || renderer.isCrossfading() || dirtyFrames > 0)

    private fun kickLoop() {
        if (!loopRunning && shouldRender()) {
            loopRunning = true
            handler.post(frameRunnable)
        }
    }

    fun setPlaybackState(playing: Boolean, active: Boolean) {
        val changed = this.playing != playing || this.active != active
        this.playing = playing
        this.active = active
        renderer.playing = playing
        if (changed) {
            dirtyFrames = maxOf(dirtyFrames, 2)
            kickLoop()
        }
    }

    fun setCoverBitmap(bitmap: Bitmap) {
        queueEvent { renderer.setBitmap(bitmap) }
        dirtyFrames = maxOf(dirtyFrames, 3)
        kickLoop()
    }

    fun pauseRendering() {
        lifecycleResumed = false
        handler.removeCallbacks(frameRunnable)
        loopRunning = false
        runCatching { onPause() }
    }

    fun resumeRendering() {
        lifecycleResumed = true
        runCatching { onResume() }
        dirtyFrames = maxOf(dirtyFrames, 3)
        kickLoop()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            runCatching { holder.setFixedSize(maxOf(1, w / 4), maxOf(1, h / 4)) }
        }
        dirtyFrames = maxOf(dirtyFrames, 3)
        kickLoop()
    }
}

private class FlowRenderer(private val onFailed: () -> Unit) : GLSurfaceView.Renderer {
    @Volatile var playing = false
    private var program = 0
    private var positionHandle = 0
    private var texCurrentHandle = 0
    private var texPrevHandle = 0
    private var timeHandle = 0
    private var mixHandle = 0
    private var uvScaleHandle = 0
    private var hasTexHandle = 0
    private var surfaceWidth = 1
    private var surfaceHeight = 1
    private var texCurrent = 0
    private var texPrev = 0
    private var texAspect = 1f
    private var mixStartMs = 0L
    @Volatile private var crossfading = false
    private var flowTime = 0f
    private var lastFrameMs = 0L
    private var failed = false
    @Volatile private var pendingBitmap: Bitmap? = null
    @Volatile private var uploadedBitmap: Bitmap? = null

    private val vertices: FloatBuffer = ByteBuffer
        .allocateDirect(8 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
            position(0)
        }

    fun isCrossfading(): Boolean = crossfading

    fun setBitmap(bitmap: Bitmap) {
        if (failed) return
        pendingBitmap = bitmap
        if (program == 0) return
        uploadBitmap(bitmap)
    }

    private fun uploadBitmap(bitmap: Bitmap) {
        if (failed || program == 0) return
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

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.06f, 0.07f, 0.09f, 1f)
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        if (vertexShader == 0 || fragmentShader == 0) {
            fail()
            return
        }
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            fail()
            return
        }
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
        pendingBitmap?.let { uploadBitmap(it) }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = maxOf(1, width)
        surfaceHeight = maxOf(1, height)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (failed || program == 0) return
        val pending = pendingBitmap
        if (pending != null && pending !== uploadedBitmap) uploadBitmap(pending)
        val now = System.currentTimeMillis()
        if (playing && lastFrameMs > 0L) {
            flowTime += ((now - lastFrameMs).coerceIn(0L, 100L)) / 1000f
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

        val screenAspect = surfaceWidth.toFloat() / surfaceHeight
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

    private fun fail() {
        if (!failed) {
            failed = true
            onFailed()
        }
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
                    float radius = 0.165 * sqrt((fi + 0.5) / 24.0);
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
                float zoom = 1.05 + 0.035 * sin(uTime * 0.07);
                uv = (uv - 0.5) / zoom + 0.5;
                vec2 p = vUv * vec2(1.7, 2.7);
                vec2 warp = vec2(
                    fbm(p + vec2(uTime * 0.028, uTime * 0.012)),
                    fbm(p + vec2(5.2 - uTime * 0.02, 1.3 + uTime * 0.017))
                ) - 0.5;
                uv += warp * 0.13;
                vec3 color;
                if (uHasTex < 0.5) {
                    color = mix(vec3(0.14, 0.16, 0.22), vec3(0.24, 0.27, 0.36), vUv.y);
                } else {
                    vec3 current = sampleBlur(uTexCurrent, uv);
                    vec3 previous = sampleBlur(uTexPrev, uv);
                    color = mix(previous, current, uMix);
                }
                float gray = dot(color, vec3(0.299, 0.587, 0.114));
                color = mix(vec3(gray), color, 1.30);
                color = mix(color, sqrt(max(color, vec3(0.0))), 0.30);
                color *= 0.62;
                color = color * 0.96 + 0.030;
                float vignette = smoothstep(1.25, 0.45, length(vUv - 0.5) * 1.6);
                color *= mix(0.86, 1.0, vignette);
                gl_FragColor = vec4(color, 1.0);
            }
        """
    }
}
