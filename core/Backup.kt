package ai.venice.goldeneyes.core

import android.content.Context
import java.io.File

object Backup {
    fun backup(ctx: Context, pkg: String, destRoot: File): File? {
        val out = File(destRoot, "backup_$pkg").apply { mkdirs() }
        val r = Shell.run("sh", "-c", "run-as $pkg tar -cf - . 2>/dev/null | tar -xf - -C ${out.absolutePath}")
        return if (r.code == 0 && out.listFiles()?.isNotEmpty() == true) out else null
    }

    fun restore(ctx: Context, pkg: String, src: File) {
        Shell.run("sh", "-c", "tar -cf - -C ${src.absolutePath} . | run-as $pkg tar -xf - 2>/dev/null")
    }
}
