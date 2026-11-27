package ai.venice.goldeneyes.core

import java.io.File

object Shell {
    data class Result(val code: Int, val out: String)

    fun run(vararg cmd: String, workDir: File? = null): Result {
        return try {
            val p = ProcessBuilder(*cmd)
                .redirectErrorStream(true)
                .apply { workDir?.let { directory = it } }
                .start()
            val out = p.inputStream.bufferedReader().readText()
            Result(p.waitFor(), out)
        } catch (e: Exception) {
            Result(-1, e.message ?: "exec failed")
        }
    }
}
