package moe.ouom.neriplayer.core.player.karaoke.engine

import java.io.File
import java.nio.FloatBuffer

object NpuVocalNativeBridge {
    fun open(directory: File, model: File, bins: Int, frames: Int): Long =
        nativeOpen(directory.absolutePath, model.absolutePath, bins, frames)

    fun run(handle: Long, input: FloatBuffer, output: FloatBuffer): Boolean =
        nativeRun(handle, input, output)

    fun close(handle: Long) {
        if (handle != 0L) nativeClose(handle)
    }

    @JvmStatic
    private external fun nativeOpen(directory: String, model: String, bins: Int, frames: Int): Long

    @JvmStatic
    private external fun nativeRun(handle: Long, input: FloatBuffer, output: FloatBuffer): Boolean

    @JvmStatic
    private external fun nativeClose(handle: Long)
}
