package com.youyun.zymusic

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.audio.AudioProcessor
import org.pytorch.executorch.EValue
import org.pytorch.executorch.Module
import org.pytorch.executorch.Tensor
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class VocalModel(
    val id: String,
    val name: String,
    val tier: String,
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val fftSize: Int,
    val hop: Int,
    val bins: Int,
    val frames: Int,
    val memoryMb: Int,
    val note: String
) {
    val windowFrames: Int get() = (frames - 1) * hop
}

object VocalSeparation {
    private const val RELEASE_BASE =
        "https://github.com/cwuom/NeriPlayer/releases/download/vocal-separation-v3/"
    val models = listOf(
        VocalModel(
            "nvs-m-v1", "标准模型", "standard", "nvs-m-v1.pte", 26636672L,
            "ec4d847ff9dd4ec3f5d56d9dcb8f80bfca0de9ff04e52a5d8a39749a9a28e756",
            4096, 1024, 2048, 256, 115, "约 25.4MB，老设备和安卓 10 可用，推荐先装这个"
        ),
        VocalModel(
            "nvs-p-v4", "极致模型", "ultra", "nvs-p-v4.pte", 109215552L,
            "3308408247610e8c73da6eaa558ad5363163280e8b5a128ef0c7100f6e18bc6c",
            2048, 441, 1024, 768, 315, "约 104MB，分离更干净，运算量大得多，低端机可能跟不上"
        ),
        VocalModel(
            "nvs-p-v4-npu", "NPU 模型", "npu", "nvs-p-v4-f16.gguf", 210359392L,
            "1a0b8b02fb561d4843c178f84d561bb21731f938b36370660ba7b2e467f0bdb3",
            2048, 441, 1024, 768, 340, "约 201MB，极致模型权重，骁龙 Hexagon NPU 计算，安卓 12 以上，省电且快"
        )
    )

    var enabled by mutableStateOf(false)
    var vocalGain by mutableFloatStateOf(1f)
    var accompGain by mutableFloatStateOf(1f)
    var appliedModelId by mutableStateOf("")
    var status by mutableStateOf("")
    var downloadingId by mutableStateOf("")
    var downloadProgress by mutableFloatStateOf(0f)
    var runtimeInstalled by mutableStateOf(false)
    var runtimeDownloading by mutableStateOf(false)
    var runtimeProgress by mutableFloatStateOf(0f)
    var npuRuntimeInstalled by mutableStateOf(false)
    var npuRuntimeDownloading by mutableStateOf(false)
    var npuRuntimeProgress by mutableFloatStateOf(0f)
    @Volatile var resetSignal = 0
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val prefs = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
        enabled = prefs.getBoolean("vocal_enabled", false)
        vocalGain = prefs.getFloat("vocal_gain", 1f)
        accompGain = prefs.getFloat("accomp_gain", 1f)
        appliedModelId = prefs.getString("vocal_model", "") ?: ""
        runtimeInstalled = isRuntimeInstalled(context)
        npuRuntimeInstalled = isNpuRuntimeInstalled(context)
        VocalEngine.installNativeLoaderDelegate(context.applicationContext)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)

    fun setEnabled(context: Context, value: Boolean) {
        init(context); enabled = value
        if (value) resetSignal++
        prefs(context).edit().putBoolean("vocal_enabled", value).apply()
    }

    fun setGains(context: Context, vocal: Float, accomp: Float) {
        init(context); vocalGain = vocal; accompGain = accomp
        prefs(context).edit().putFloat("vocal_gain", vocal).putFloat("accomp_gain", accomp).apply()
    }

    fun modelDir(context: Context): File = File(context.filesDir, "vocal-models").apply { mkdirs() }
    fun modelFile(context: Context, model: VocalModel): File = File(modelDir(context), model.fileName)
    fun isDownloaded(context: Context, model: VocalModel): Boolean {
        val f = modelFile(context, model)
        return f.isFile && f.length() == model.sizeBytes
    }

    fun appliedModel(context: Context): VocalModel? {
        init(context)
        return models.firstOrNull { it.id == appliedModelId && isDownloaded(context, it) }
    }

    fun apply(context: Context, model: VocalModel) {
        init(context); appliedModelId = model.id
        prefs(context).edit().putString("vocal_model", model.id).apply()
        File(runtimeDir(context), "npu-attempts").delete()
        VocalEngine.resetModel()
        resetSignal++
    }

    private const val RUNTIME_URL =
        "https://repo1.maven.org/maven2/org/pytorch/executorch-android/1.5.1/executorch-android-1.5.1.aar"
    private const val RUNTIME_SHA256 =
        "d67d39eb51e00c996162e1d9898519a622918b20e4e18ea479f5fee4fe920e72"
    private const val RUNTIME_SIZE = 7584141L

    fun runtimeDir(context: Context): File = File(context.filesDir, "vocal-runtime")
    fun runtimeFile(context: Context): File = File(runtimeDir(context), "libexecutorch.so")
    fun runtimeLib(context: Context, name: String): File = File(runtimeDir(context), name)
    fun isRuntimeInstalled(context: Context): Boolean =
        runtimeFile(context).let { it.isFile && it.length() > 1000000L } &&
            runtimeLib(context, "libc++_shared.so").let { it.isFile && it.length() > 500000L } &&
            runtimeLib(context, "libfbjni.so").let { it.isFile && it.length() > 50000L }

    fun appliedRuntimeInstalled(context: Context): Boolean {
        val model = appliedModel(context) ?: return runtimeInstalled
        return if (model.tier == "npu") npuRuntimeInstalled else runtimeInstalled
    }

    private const val FBJNI_URL =
        "https://repo1.maven.org/maven2/com/facebook/fbjni/fbjni/0.7.0/fbjni-0.7.0.aar"
    private const val FBJNI_SHA256 =
        "7e319ae110ac5e5ef18904170aea5c3e753e915d196699d7fd39d36c8e1dfe36"
    private const val FBJNI_SIZE = 4349156L

    private fun downloadVerified(url: String, size: Long, sha256: String, dest: File, base: Float, span: Float, progress: (Float) -> Unit) {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 20000
        conn.readTimeout = 60000
        conn.setRequestProperty("User-Agent", "ZYMusic")
        conn.instanceFollowRedirects = true
        if (conn.responseCode !in 200..299) throw IllegalStateException("下载失败 HTTP ${conn.responseCode}")
        conn.inputStream.use { input ->
            dest.outputStream().use { output ->
                val buf = ByteArray(1 shl 16)
                var done = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    done += n
                    progress(base + span * (done.toFloat() / size).coerceIn(0f, 1f))
                }
            }
        }
        if (dest.length() != size) throw IllegalStateException("文件大小不对，请重试")
        val digest = MessageDigest.getInstance("SHA-256")
        dest.inputStream().use { input ->
            val buf = ByteArray(1 shl 16)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        if (digest.digest().joinToString("") { "%02x".format(it) } != sha256) {
            dest.delete()
            throw IllegalStateException("文件校验不通过，请重试")
        }
    }

    private fun extractEntry(zipFile: File, entryName: String, target: File): Boolean {
        val tmp = File(target.parentFile, target.name + ".part")
        var found = false
        ZipInputStream(zipFile.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == entryName) {
                    tmp.outputStream().use { zip.copyTo(it) }
                    found = true
                    break
                }
            }
        }
        if (!found || tmp.length() == 0L) { tmp.delete(); return false }
        if (target.exists()) target.delete()
        return tmp.renameTo(target)
    }

    fun downloadRuntime(context: Context, onDone: (String) -> Unit) {
        if (runtimeDownloading) return
        runtimeDownloading = true
        runtimeProgress = 0f
        Thread {
            var error = ""
            try {
                val abi = Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" || it == "x86_64" }
                    ?: throw IllegalStateException("当前设备架构不支持运行库")
                runtimeDir(context).mkdirs()
                val total = (RUNTIME_SIZE + FBJNI_SIZE).toFloat()
                val aar = File(runtimeDir(context), "runtime.aar.part")
                downloadVerified(RUNTIME_URL, RUNTIME_SIZE, RUNTIME_SHA256, aar, 0f, RUNTIME_SIZE / total) { runtimeProgress = it }
                val okMain = extractEntry(aar, "jni/$abi/libexecutorch.so", runtimeFile(context))
                aar.delete()
                if (!okMain) throw IllegalStateException("运行库解压失败")
                val fbjni = File(runtimeDir(context), "fbjni.aar.part")
                downloadVerified(FBJNI_URL, FBJNI_SIZE, FBJNI_SHA256, fbjni, RUNTIME_SIZE / total, FBJNI_SIZE / total) { runtimeProgress = it }
                val okCpp = extractEntry(fbjni, "jni/$abi/libc++_shared.so", runtimeLib(context, "libc++_shared.so"))
                val okFbjni = extractEntry(fbjni, "jni/$abi/libfbjni.so", runtimeLib(context, "libfbjni.so"))
                fbjni.delete()
                if (!okCpp || !okFbjni) throw IllegalStateException("依赖库解压失败")
                runtimeInstalled = true
                status = ""
                resetSignal++
            } catch (e: Exception) {
                error = e.message ?: "运行库下载失败"
            }
            runtimeDownloading = false
            runtimeProgress = 0f
            onDone(error)
        }.apply { isDaemon = true }.start()
    }

    fun uninstallRuntime(context: Context) {
        init(context)
        VocalEngine.resetModel()
        runtimeDir(context).deleteRecursively()
        runtimeInstalled = false
        enabled = false
        prefs(context).edit().putBoolean("vocal_enabled", false).apply()
        status = "运行库已卸载"
        resetSignal++
    }

    fun delete(context: Context, model: VocalModel) {
        modelFile(context, model).delete()
        if (appliedModelId == model.id) {
            appliedModelId = ""
            prefs(context).edit().remove("vocal_model").apply()
            VocalEngine.resetModel()
        }
    }

    fun totalRamGb(context: Context): Double {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.totalMem / 1073741824.0
    }

    fun cpuSupported(): Boolean =
        Build.SUPPORTED_ABIS.any { it == "arm64-v8a" || it == "x86_64" }

    fun modelAvailable(context: Context, model: VocalModel): Pair<Boolean, String> {
        if (model.tier == "npu") {
            val arch = npuArchitecture() ?: return false to npuNote()
            if (totalRamGb(context) < 5.5) return false to "内存不足，NPU 模型需要约 6GB 以上内存"
            return true to "当前设备可用，Hexagon $arch"
        }
        if (!cpuSupported()) return false to "当前设备架构不支持"
        if (model.tier == "ultra" && totalRamGb(context) < 5.5)
            return false to "内存不足，极致模型需要约 6GB 以上内存"
        return true to if (model.tier == "standard") "当前设备可用" else "当前设备可用，运算量大"
    }

    private val npuArchitectures = mapOf(
        "SM8550" to "v73", "SM8650" to "v75", "SM8750" to "v79", "SM8850" to "v81"
    )
    private val npuPackages = mapOf(
        "v73" to Triple("nvs-npu-2-v73.zip", 2050782L, "168f6ff8b4535962320dce36c2f6e140694fd99942e7c8e0199fa44b79c6c1fe"),
        "v75" to Triple("nvs-npu-2-v75.zip", 2054754L, "366896499357f31b81fc5a5dd111f9f840ee595948dff3f940fcb6297f9d7df7"),
        "v79" to Triple("nvs-npu-2-v79.zip", 2048695L, "a7553f011382ba70548855a157b07b07eaca2ba42f1b7b48f24aa44a535271b6"),
        "v81" to Triple("nvs-npu-2-v81.zip", 2064824L, "9d6fd2e44b5788d81a74a80b146174e17ea0d65fa3ca53e5d9df10a01497f9ae")
    )

    fun npuArchitecture(): String? {
        if (Build.VERSION.SDK_INT < 31) return null
        if (Build.SUPPORTED_ABIS.firstOrNull() != "arm64-v8a") return null
        return npuArchitectures[Build.SOC_MODEL ?: ""]
    }

    fun npuNote(): String {
        val arch = npuArchitecture()
        return when {
            Build.VERSION.SDK_INT < 31 -> "NPU 版需要安卓 12 以上，当前设备不可用"
            arch == null -> "NPU 版只支持骁龙 8 Gen 2 以上 Hexagon，当前设备不可用"
            npuRuntimeInstalled -> "Hexagon $arch，NPU 运行库已安装"
            else -> "Hexagon $arch，先安装 NPU 运行库再下载模型"
        }
    }

    fun npuRuntimeDir(context: Context): File = File(context.filesDir, "vocal-npu-runtime")
    fun isNpuRuntimeInstalled(context: Context): Boolean {
        val arch = npuArchitecture() ?: return false
        val dir = npuRuntimeDir(context)
        return File(dir, "libnvsnpu.so").let { it.isFile && it.length() > 1000000L } &&
            File(dir, "libggml-htp-$arch.so").let { it.isFile && it.length() > 1000000L }
    }

    fun downloadNpuRuntime(context: Context, onDone: (String) -> Unit) {
        if (npuRuntimeDownloading) return
        val arch = npuArchitecture()
        if (arch == null) { onDone(npuNote()); return }
        npuRuntimeDownloading = true
        npuRuntimeProgress = 0f
        Thread {
            var error = ""
            try {
                val (fileName, size, sha) = npuPackages[arch]!!
                npuRuntimeDir(context).mkdirs()
                val zip = File(npuRuntimeDir(context), "npu.zip.part")
                downloadVerified(RELEASE_BASE + fileName, size, sha, zip, 0f, 1f) { npuRuntimeProgress = it }
                val okMain = extractEntry(zip, "libnvsnpu.so", File(npuRuntimeDir(context), "libnvsnpu.so"))
                val okHtp = extractEntry(zip, "libggml-htp-$arch.so", File(npuRuntimeDir(context), "libggml-htp-$arch.so"))
                zip.delete()
                if (!okMain || !okHtp) throw IllegalStateException("NPU 运行库解压失败")
                npuRuntimeInstalled = true
                status = ""
                resetSignal++
            } catch (e: Exception) {
                error = e.message ?: "NPU 运行库下载失败"
            }
            npuRuntimeDownloading = false
            npuRuntimeProgress = 0f
            onDone(error)
        }.apply { isDaemon = true }.start()
    }

    fun downloadAllRuntimes(context: Context, onDone: (String) -> Unit) {
        if (runtimeDownloading || npuRuntimeDownloading) return
        val needCpu = !isRuntimeInstalled(context)
        val needNpu = npuArchitecture() != null && !isNpuRuntimeInstalled(context)
        if (!needCpu && !needNpu) { onDone(""); return }
        fun afterCpu(error: String) {
            if (error.isNotBlank()) { onDone(error); return }
            if (needNpu) downloadNpuRuntime(context, onDone) else onDone("")
        }
        if (needCpu) downloadRuntime(context) { afterCpu(it) } else afterCpu("")
    }

    fun uninstallAllRuntimes(context: Context) {
        uninstallNpuRuntime(context)
        uninstallRuntime(context)
        status = "运行库已卸载"
    }

    fun uninstallNpuRuntime(context: Context) {
        init(context)
        VocalEngine.resetModel()
        npuRuntimeDir(context).deleteRecursively()
        npuRuntimeInstalled = false
        if (appliedModel(context)?.tier == "npu") {
            enabled = false
            prefs(context).edit().putBoolean("vocal_enabled", false).apply()
        }
        status = "NPU 运行库已卸载"
        resetSignal++
    }

    fun download(context: Context, model: VocalModel, onDone: (String) -> Unit) {
        if (downloadingId.isNotEmpty()) return
        downloadingId = model.id
        downloadProgress = 0f
        Thread {
            var error = ""
            try {
                val target = modelFile(context, model)
                val tmp = File(modelDir(context), model.fileName + ".part")
                val conn = URL(RELEASE_BASE + model.fileName).openConnection() as HttpURLConnection
                conn.connectTimeout = 20000
                conn.readTimeout = 60000
                conn.setRequestProperty("User-Agent", "ZYMusic")
                conn.instanceFollowRedirects = true
                if (conn.responseCode !in 200..299) throw IllegalStateException("下载失败 HTTP ${conn.responseCode}")
                val total = if (conn.contentLengthLong > 0) conn.contentLengthLong else model.sizeBytes
                conn.inputStream.use { input ->
                    tmp.outputStream().use { output ->
                        val buf = ByteArray(1 shl 16)
                        var done = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            done += n
                            downloadProgress = (done.toFloat() / total).coerceIn(0f, 1f)
                        }
                    }
                }
                if (tmp.length() != model.sizeBytes) throw IllegalStateException("文件大小不对，请重试")
                val digest = MessageDigest.getInstance("SHA-256")
                tmp.inputStream().use { input ->
                    val buf = ByteArray(1 shl 16)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        digest.update(buf, 0, n)
                    }
                }
                val hash = digest.digest().joinToString("") { "%02x".format(it) }
                if (hash != model.sha256) {
                    tmp.delete()
                    throw IllegalStateException("文件校验不通过，请重试")
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) throw IllegalStateException("保存模型失败")
            } catch (e: Exception) {
                error = e.message ?: "下载失败"
            }
            downloadingId = ""
            downloadProgress = 0f
            onDone(error)
        }.apply { isDaemon = true }.start()
    }
}

private class Fft(private val size: Int) {
    private val rev = IntArray(size)
    private val cosT = FloatArray(size / 2)
    private val sinT = FloatArray(size / 2)

    init {
        var bits = 0
        while ((1 shl bits) < size) bits++
        for (i in 0 until size) {
            var r = 0
            var v = i
            repeat(bits) { r = (r shl 1) or (v and 1); v = v shr 1 }
            rev[i] = r
        }
        for (i in 0 until size / 2) {
            val a = -2.0 * PI * i / size
            cosT[i] = cos(a).toFloat()
            sinT[i] = sin(a).toFloat()
        }
    }

    fun transform(re: FloatArray, im: FloatArray, inverse: Boolean) {
        for (i in 0 until size) {
            val j = rev[i]
            if (j > i) {
                var t = re[i]; re[i] = re[j]; re[j] = t
                t = im[i]; im[i] = im[j]; im[j] = t
            }
        }
        var len = 2
        while (len <= size) {
            val step = size / len
            val half = len / 2
            var base = 0
            while (base < size) {
                for (k in 0 until half) {
                    val wr = cosT[k * step]
                    val wi = if (inverse) -sinT[k * step] else sinT[k * step]
                    val a = base + k
                    val b = a + half
                    val xr = re[b] * wr - im[b] * wi
                    val xi = re[b] * wi + im[b] * wr
                    re[b] = re[a] - xr
                    im[b] = im[a] - xi
                    re[a] += xr
                    im[a] += xi
                }
                base += len
            }
            len = len shl 1
        }
        if (inverse) {
            val scale = 1f / size
            for (i in 0 until size) { re[i] *= scale; im[i] *= scale }
        }
    }
}

private class SpectrumCodec(private val model: VocalModel) {
    private val fft = Fft(model.fftSize)
    private val window = FloatArray(model.fftSize) {
        (0.5 - 0.5 * cos(2.0 * PI * it / model.fftSize)).toFloat()
    }
    private val inverseEnvelope = FloatArray(model.windowFrames)
    val spectrum: FloatBuffer = ByteBuffer
        .allocateDirect(4 * model.bins * model.frames * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val re = FloatArray(model.fftSize)
    private val im = FloatArray(model.fftSize)
    private val padded = FloatArray(model.windowFrames + model.fftSize)

    init {
        val envelope = DoubleArray(model.windowFrames + model.fftSize)
        for (f in 0 until model.frames) {
            val start = f * model.hop
            for (n in 0 until model.fftSize) {
                val w = window[n].toDouble()
                envelope[start + n] += w * w
            }
        }
        val pad = model.fftSize / 2
        for (i in 0 until model.windowFrames) {
            val e = envelope[pad + i]
            inverseEnvelope[i] = if (e > 1e-8) (1.0 / e).toFloat() else 0f
        }
    }

    fun analyze(stereo: FloatArray): Float {
        var sum = 0.0
        for (v in stereo) sum += v.toDouble() * v
        val rms = sqrt(sum / max(1, stereo.size)).toFloat()
        val gain = 0.1f / max(rms, 1e-3f)
        val pad = model.fftSize / 2
        val planeSize = model.bins * model.frames
        spectrum.clear()
        for (channel in 0..1) {
            for (i in 0 until model.windowFrames) padded[pad + i] = stereo[i * 2 + channel] * gain
            for (i in 0 until pad) {
                padded[i] = padded[2 * pad - i]
                padded[pad + model.windowFrames + i] = padded[pad + model.windowFrames - 2 - i]
            }
            for (f in 0 until model.frames) {
                val start = f * model.hop
                for (n in 0 until model.fftSize) {
                    re[n] = padded[start + n] * window[n]
                    im[n] = 0f
                }
                fft.transform(re, im, false)
                for (bin in 0 until model.bins) {
                    spectrum.put(channel * planeSize + bin * model.frames + f, re[bin])
                    spectrum.put((2 + channel) * planeSize + bin * model.frames + f, im[bin])
                }
            }
        }
        spectrum.rewind()
        return gain
    }

    fun synthesize(estimate: FloatBuffer, gain: Float, output: FloatArray) {
        val pad = model.fftSize / 2
        val planeSize = model.bins * model.frames
        val scale = 1f / gain
        for (channel in 0..1) {
            padded.fill(0f)
            for (f in 0 until model.frames) {
                re.fill(0f); im.fill(0f)
                for (bin in 0 until model.bins) {
                    re[bin] = estimate.get(channel * planeSize + bin * model.frames + f)
                    im[bin] = estimate.get((2 + channel) * planeSize + bin * model.frames + f)
                }
                for (bin in 1 until model.fftSize / 2) {
                    re[model.fftSize - bin] = re[bin]
                    im[model.fftSize - bin] = -im[bin]
                }
                fft.transform(re, im, true)
                val start = f * model.hop
                for (n in 0 until model.fftSize) padded[start + n] += re[n] * window[n]
            }
            for (i in 0 until model.windowFrames) {
                output[i * 2 + channel] = padded[pad + i] * inverseEnvelope[i] * scale
            }
        }
    }
}

object VocalEngine {
    @Volatile private var runtimeLoaded = false
    @Volatile private var npuRuntimeLoaded = false
    @Volatile private var module: Module? = null
    @Volatile private var npuHandle = 0L
    @Volatile private var npuProven = false
    @Volatile private var codec: SpectrumCodec? = null
    @Volatile private var loadedPath = ""
    private val lock = Any()
    @Volatile private var delegateInstalled = false

    fun installNativeLoaderDelegate(context: Context) {
        if (delegateInstalled) return
        synchronized(lock) {
            if (delegateInstalled) return
            val appContext = context.applicationContext
            runCatching {
                val nativeLoader = Class.forName("com.facebook.soloader.nativeloader.NativeLoader")
                val initialized = nativeLoader.getMethod("isInitialized").invoke(null) as Boolean
                if (!initialized) {
                    val delegateClass = Class.forName("com.facebook.soloader.nativeloader.NativeLoaderDelegate")
                    val loaded = java.util.Collections.synchronizedSet(mutableSetOf<String>())
                    val delegate = java.lang.reflect.Proxy.newProxyInstance(
                        delegateClass.classLoader, arrayOf(delegateClass)
                    ) { _, method, args ->
                        when (method.name) {
                            "loadLibrary" -> {
                                val shortName = args?.firstOrNull() as? String ?: ""
                                val file = File(VocalSeparation.runtimeDir(appContext), "lib" + shortName + ".so")
                                when {
                                    shortName in loaded -> true
                                    file.isFile -> runCatching {
                                        if (shortName == "executorch") {
                                            listOf("libc++_shared.so", "libfbjni.so").forEach { dep ->
                                                val depFile = File(VocalSeparation.runtimeDir(appContext), dep)
                                                if (depFile.isFile && dep !in loaded) {
                                                    System.load(depFile.absolutePath); loaded.add(dep)
                                                }
                                            }
                                        }
                                        System.load(file.absolutePath); loaded.add(shortName); true
                                    }.getOrDefault(false)
                                    else -> runCatching { System.loadLibrary(shortName); true }.getOrDefault(false)
                                }
                            }
                            "getSoFilePath" -> {
                                val soName = args?.firstOrNull() as? String ?: ""
                                val file = File(VocalSeparation.runtimeDir(appContext), soName)
                                if (file.isFile) file.absolutePath else null
                            }
                            "toString" -> "ZYMusicExternalRuntimeDelegate"
                            "hashCode" -> System.identityHashCode(appContext)
                            "equals" -> false
                            else -> null
                        }
                    }
                    nativeLoader.getMethod("init", delegateClass).invoke(null, delegate)
                }
                delegateInstalled = true
            }
        }
    }

    private fun ensureRuntimeLoaded(context: Context) {
        if (runtimeLoaded) return
        installNativeLoaderDelegate(context)
        System.load(VocalSeparation.runtimeLib(context, "libc++_shared.so").absolutePath)
        System.load(VocalSeparation.runtimeLib(context, "libfbjni.so").absolutePath)
        System.load(VocalSeparation.runtimeFile(context).absolutePath)
        runtimeLoaded = true
    }

    fun resetModel() {
        synchronized(lock) {
            runCatching { module?.destroy() }
            if (npuHandle != 0L) runCatching { moe.ouom.neriplayer.core.player.karaoke.engine.NpuVocalNativeBridge.close(npuHandle) }
            module = null; codec = null; loadedPath = ""; npuHandle = 0L; npuProven = false
        }
    }

    fun separate(context: Context, model: VocalModel, stereo: FloatArray): FloatArray {
        if (model.tier == "npu") return separateNpu(context, model, stereo)
        synchronized(lock) {
            val file = VocalSeparation.modelFile(context, model)
            if (loadedPath != file.absolutePath || module == null) {
                if (!VocalSeparation.isRuntimeInstalled(context))
                    throw IllegalStateException("运行库未安装，请到设置-模型安装运行库")
                ensureRuntimeLoaded(context)
                runCatching { module?.destroy() }
                val threads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 4)
                val loaded = Module.load(file.absolutePath, Module.LOAD_MODE_MMAP, threads)
                loaded.loadMethod("forward")
                module = loaded
                codec = SpectrumCodec(model)
                loadedPath = file.absolutePath
            }
            val c = codec!!
            val gain = c.analyze(stereo)
            val shape = longArrayOf(1L, 4L, model.bins.toLong(), model.frames.toLong())
            val result = module!!.forward(EValue.from(Tensor.fromBlob(c.spectrum, shape)))
            val tensor = result.firstOrNull()?.toTensor() ?: error("模型没有返回结果")
            val expected = 4 * model.bins * model.frames
            check(tensor.numel() == expected.toLong()) { "模型输出大小不对" }
            val buffer = (tensor.getRawDataBuffer() as? FloatBuffer)?.takeIf { it.isDirect }
                ?: ByteBuffer.allocateDirect(expected * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
                    .also { tensor.copyDataInto(it) }
            val output = FloatArray(model.windowFrames * 2)
            c.synthesize(buffer, gain, output)
            return output
        }
    }

    private fun separateNpu(context: Context, model: VocalModel, stereo: FloatArray): FloatArray {
        synchronized(lock) {
            val file = VocalSeparation.modelFile(context, model)
            if (loadedPath != file.absolutePath || npuHandle == 0L) {
                if (!VocalSeparation.isNpuRuntimeInstalled(context))
                    throw IllegalStateException("NPU 运行库未安装，请到设置-模型安装 NPU 运行库")
                val guard = File(VocalSeparation.runtimeDir(context), "npu-attempts")
                val attempts = runCatching { guard.readText().trim().toIntOrNull() ?: 0 }.getOrDefault(0)
                if (attempts >= 2)
                    throw IllegalStateException("NPU 上次异常已停用，重新应用 NPU 模型可重试，或换 CPU 模型")
                if (!npuRuntimeLoaded) {
                    System.load(File(VocalSeparation.npuRuntimeDir(context), "libnvsnpu.so").absolutePath)
                    npuRuntimeLoaded = true
                }
                runCatching { module?.destroy() }; module = null
                if (npuHandle != 0L) runCatching { moe.ouom.neriplayer.core.player.karaoke.engine.NpuVocalNativeBridge.close(npuHandle) }
                guard.parentFile?.mkdirs()
                guard.writeText((attempts + 1).toString())
                val handle = moe.ouom.neriplayer.core.player.karaoke.engine.NpuVocalNativeBridge.open(
                    VocalSeparation.npuRuntimeDir(context), file, model.bins, model.frames
                )
                if (handle == 0L) {
                    guard.delete()
                    throw IllegalStateException("NPU 打开失败，已播放原声，可换 CPU 模型")
                }
                npuHandle = handle
                npuProven = false
                codec = SpectrumCodec(model)
                loadedPath = file.absolutePath
            }
            val c = codec!!
            val gain = c.analyze(stereo)
            val estimate = ByteBuffer.allocateDirect(4 * model.bins * model.frames * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer()
            check(moe.ouom.neriplayer.core.player.karaoke.engine.NpuVocalNativeBridge.run(npuHandle, c.spectrum, estimate)) {
                "NPU 推理失败，已播放原声，可换 CPU 模型"
            }
            if (!npuProven) {
                npuProven = true
                File(VocalSeparation.runtimeDir(context), "npu-attempts").delete()
            }
            val output = FloatArray(model.windowFrames * 2)
            c.synthesize(estimate, gain, output)
            return output
        }
    }
}

@UnstableApi
class VocalAudioProcessor : AudioProcessor {
    private var format = AudioProcessor.AudioFormat.NOT_SET
    private var passthrough = true
    private var downmix = false
    private val passthroughQueue = ArrayDeque<ByteBuffer>()
    private val lock = Object()
    private val ringSize = 1 shl 21
    private val orig = FloatArray(ringSize * 2)
    private val vocal = FloatArray(ringSize * 2)
    private val weight = FloatArray(ringSize)
    private var inTotal = 0L
    private var outTotal = 0L
    private var finalized = 0L
    private var nextWindow = 0L
    private var generation = 0L
    private var endOfStream = false
    private var worker: Thread? = null
    private var outBuffer: ByteBuffer = EMPTY
    @Volatile private var failed = false
    @Volatile private var tooSlow = false
    @Volatile private var stopped = false
    private var lastResetSignal = -1
    private var waitStartMs = 0L

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        format = inputAudioFormat
        val supportedEncoding = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        downmix = inputAudioFormat.channelCount > 2 && supportedEncoding
        passthrough = !downmix && (inputAudioFormat.channelCount !in 1..2 ||
            !supportedEncoding ||
            inputAudioFormat.sampleRate !in 22050..192000)
        stopped = false
        flush()
        AppLog.event(
            AppLog.PLAY, "audio_format",
            "sampleRate" to inputAudioFormat.sampleRate,
            "channels" to inputAudioFormat.channelCount,
            "encoding" to inputAudioFormat.encoding,
            "downmixToStereo" to downmix,
            "passthrough" to passthrough
        )
        return if (downmix) AudioProcessor.AudioFormat(inputAudioFormat.sampleRate, 2, inputAudioFormat.encoding)
        else inputAudioFormat
    }

    override fun isActive(): Boolean = format != AudioProcessor.AudioFormat.NOT_SET

    private fun separating(): Boolean {
        if (passthrough || failed || tooSlow) return false
        val ctx = runCatching { AppContextHolder.context }.getOrNull() ?: return false
        VocalSeparation.init(ctx)
        val model = VocalSeparation.appliedModel(ctx) ?: return false
        val runtimeOk = if (model.tier == "npu") VocalSeparation.npuRuntimeInstalled else VocalSeparation.runtimeInstalled
        return runtimeOk &&
            VocalSeparation.enabled &&
            VocalSeparation.vocalGain != VocalSeparation.accompGain
    }

    private fun windowInputFrames(model: VocalModel): Long =
        (model.windowFrames.toDouble() * format.sampleRate / 44100.0).roundToInt().toLong()

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (passthrough) {
            if (inputBuffer.hasRemaining()) {
                val copy = ByteBuffer.allocateDirect(inputBuffer.remaining()).order(ByteOrder.nativeOrder())
                copy.put(inputBuffer)
                copy.flip()
                synchronized(lock) { passthroughQueue.addLast(copy); lock.notifyAll() }
            }
            return
        }
        val bytesPerFrame = format.channelCount * if (format.encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        if (bytesPerFrame <= 0) return
        val frames = inputBuffer.remaining() / bytesPerFrame
        synchronized(lock) {
            if (lastResetSignal != VocalSeparation.resetSignal) {
                lastResetSignal = VocalSeparation.resetSignal
                failed = false
                tooSlow = false
                waitStartMs = 0L
                finalized = outTotal
                nextWindow = outTotal
            }
            for (i in 0 until frames) {
                val idx = ((inTotal + i) % ringSize).toInt() * 2
                var l: Float
                var r: Float
                if (downmix) {
                    val samples = FloatArray(format.channelCount)
                    for (c in samples.indices) {
                        samples[c] = if (format.encoding == C.ENCODING_PCM_FLOAT) inputBuffer.float
                        else inputBuffer.short / 32768f
                    }
                    val center = if (samples.size > 2) samples[2] * 0.707f else 0f
                    val surroundL = if (samples.size > 4) samples[4] * 0.707f else 0f
                    val surroundR = if (samples.size > 5) samples[5] * 0.707f else 0f
                    l = (samples[0] + center + surroundL).coerceIn(-1f, 1f)
                    r = (samples[1] + center + surroundR).coerceIn(-1f, 1f)
                } else if (format.encoding == C.ENCODING_PCM_FLOAT) {
                    l = inputBuffer.float
                    r = if (format.channelCount == 2) inputBuffer.float else l
                } else {
                    l = inputBuffer.short / 32768f
                    r = if (format.channelCount == 2) inputBuffer.short / 32768f else l
                }
                orig[idx] = l; orig[idx + 1] = r
                vocal[idx] = 0f; vocal[idx + 1] = 0f
                weight[((inTotal + i) % ringSize).toInt()] = 0f
            }
            inTotal += frames
            if (separating()) ensureWorker()
            lock.notifyAll()
        }
    }

    private fun ensureWorker() {
        if (worker?.isAlive == true) return
        worker = Thread {
            while (true) {
                var job: Triple<Long, Long, VocalModel>? = null
                synchronized(lock) {
                    while (job == null) {
                        if (stopped || !separating()) return@Thread
                        val ctx = AppContextHolder.context
                        val model = VocalSeparation.appliedModel(ctx) ?: return@Thread
                        val win = windowInputFrames(model)
                        val advance = win * 3 / 4
                        if (nextWindow < outTotal - advance) {
                            nextWindow = outTotal - advance
                            if (finalized < outTotal) finalized = outTotal
                        }
                        if (nextWindow + win <= inTotal) {
                            job = Triple(nextWindow, generation, model)
                        } else {
                            try { lock.wait(200) } catch (_: InterruptedException) { return@Thread }
                        }
                    }
                }
                val (start, gen, model) = job!!
                try {
                    val win = windowInputFrames(model)
                    val stereo = FloatArray(model.windowFrames * 2)
                    synchronized(lock) {
                        for (i in 0 until model.windowFrames) {
                            val pos = start + i.toDouble() * win / model.windowFrames
                            val base = pos.toLong()
                            val frac = (pos - base).toFloat()
                            val a = (base % ringSize).toInt() * 2
                            val b = ((base + 1) % ringSize).toInt() * 2
                            stereo[i * 2] = orig[a] * (1 - frac) + orig[b] * frac
                            stereo[i * 2 + 1] = orig[a + 1] * (1 - frac) + orig[b + 1] * frac
                        }
                    }
                    val separated = VocalEngine.separate(AppContextHolder.context, model, stereo)
                    synchronized(lock) {
                        if (gen == generation) {
                            for (j in 0 until win.toInt()) {
                                val frame = start + j
                                if (frame < outTotal) continue
                                val pos = j.toDouble() * model.windowFrames / win
                                val base = pos.toInt().coerceAtMost(model.windowFrames - 2)
                                val frac = (pos - base).toFloat()
                                val w = sin(PI * j / win).let { (it * it).toFloat() }
                                val idx = (frame % ringSize).toInt() * 2
                                vocal[idx] += (separated[base * 2] * (1 - frac) + separated[(base + 1) * 2] * frac) * w
                                vocal[idx + 1] += (separated[base * 2 + 1] * (1 - frac) + separated[(base + 1) * 2 + 1] * frac) * w
                                weight[(frame % ringSize).toInt()] += w
                            }
                            val advance = win * 3 / 4
                            nextWindow = start + advance
                            if (finalized < start + advance) finalized = start + advance
                            VocalSeparation.status = ""
                        }
                        lock.notifyAll()
                    }
                } catch (e: Throwable) {
                    failed = true
                    VocalSeparation.status = "人声分离失败，已播放原声：${e.javaClass.name}: ${e.message ?: ""}" +
                        (e.cause?.let { "（cause: ${it.javaClass.name}: ${it.message ?: ""}）" } ?: "")
                    synchronized(lock) { finalized = inTotal; lock.notifyAll() }
                    return@Thread
                }
            }
        }.apply { isDaemon = true; name = "vocal-separation"; start() }
    }

    override fun queueEndOfStream() {
        synchronized(lock) { endOfStream = true; lock.notifyAll() }
    }

    override fun getOutput(): ByteBuffer {
        if (passthrough) {
            synchronized(lock) {
                return if (passthroughQueue.isEmpty()) EMPTY else passthroughQueue.removeFirst()
            }
        }
        if (outBuffer.hasRemaining()) return outBuffer
        synchronized(lock) {
            val sep = separating()
            var available = if (sep) min(inTotal, finalized) else inTotal
            if (sep && available <= outTotal && !endOfStream) {
                if (inTotal - outTotal > ringSize * 3L / 4) {
                    tooSlow = true
                    VocalSeparation.status = "推理跟不上，已播放原声，建议换标准模型或关闭人声分离"
                    available = inTotal
                } else {
                    val now = System.currentTimeMillis()
                    if (waitStartMs == 0L) {
                        waitStartMs = now
                        VocalSeparation.status = "人声分离缓冲中，稍等几秒"
                    } else if (now - waitStartMs > 25000) {
                        tooSlow = true
                        VocalSeparation.status = "推理跟不上，已播放原声，建议换标准模型或关闭人声分离"
                        available = inTotal
                    }
                }
            } else if (available > outTotal) {
                waitStartMs = 0L
            }
            if (endOfStream) available = inTotal
            val frames = min(available - outTotal, 8192L).toInt()
            if (frames <= 0) return EMPTY
            val outChannels = if (downmix) 2 else format.channelCount
            val bytesPerFrame = outChannels * if (format.encoding == C.ENCODING_PCM_FLOAT) 4 else 2
            val buffer = ByteBuffer.allocateDirect(frames * bytesPerFrame).order(ByteOrder.nativeOrder())
            val vocalGain = VocalSeparation.vocalGain
            val accompGain = VocalSeparation.accompGain
            for (i in 0 until frames) {
                val frame = outTotal + i
                val idx = (frame % ringSize).toInt() * 2
                val w = weight[(frame % ringSize).toInt()]
                var l = orig[idx]
                var r = orig[idx + 1]
                if (sep && w > 0.05f) {
                    val vl = vocal[idx] / w
                    val vr = vocal[idx + 1] / w
                    l = accompGain * l + (vocalGain - accompGain) * vl
                    r = accompGain * r + (vocalGain - accompGain) * vr
                } else if (VocalSeparation.enabled && vocalGain == accompGain) {
                    l *= vocalGain; r *= vocalGain
                }
                if (format.encoding == C.ENCODING_PCM_FLOAT) {
                    buffer.putFloat(l.coerceIn(-1f, 1f))
                    if (outChannels == 2) buffer.putFloat(r.coerceIn(-1f, 1f))
                } else {
                    buffer.putShort((l.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())
                    if (outChannels == 2) buffer.putShort((r.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())
                }
            }
            outTotal += frames
            buffer.flip()
            outBuffer = buffer
            lock.notifyAll()
            return outBuffer
        }
    }

    override fun isEnded(): Boolean = synchronized(lock) {
        endOfStream && passthroughQueue.isEmpty() && outTotal >= inTotal && !outBuffer.hasRemaining()
    }

    override fun flush() {
        synchronized(lock) {
            inTotal = 0; outTotal = 0; finalized = 0; nextWindow = 0
            endOfStream = false
            failed = false
            tooSlow = false
            waitStartMs = 0L
            generation++
            passthroughQueue.clear()
            outBuffer = EMPTY
            lock.notifyAll()
        }
    }

    override fun reset() {
        stopped = true
        flush()
        format = AudioProcessor.AudioFormat.NOT_SET
    }

    companion object {
        private val EMPTY: ByteBuffer = ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder())
    }
}
