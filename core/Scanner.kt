package ai.venice.goldeneyes.core

import ai.venice.goldeneyes.data.ScanReport
import java.io.File
import java.util.zip.ZipFile

object Scanner {
    private val acHints = listOf("anticheat", "integrity", "cheat", "root", "safetynet", "attest")

    fun scan(apk: File): ScanReport {
        var unity = false; var integrity = false; var il2cpp = false; var mono = false
        val nativeAc = mutableListOf<String>()
        val sigHints = mutableListOf<String>()
        var backend = "unknown"

        ZipFile(apk).use { z ->
            val names = z.entries().toList().map { it.name }
            unity = names.any { it.startsWith("lib/arm64-v8a/libunity.so") || it.endsWith("global-metadata.dat") }
            il2cpp = names.any { it.endsWith("libil2cpp.so") }
            mono = names.any { it.endsWith("libmonobdwgc-2.0.so") || it.endsWith("libmono.so") }
            integrity = names.any { it.contains("integrity", true) || it.contains("attest", true) }

            names.filter { it.startsWith("lib/") && it.endsWith(".so") }.forEach { n ->
                val base = n.substringAfterLast('/').lowercase()
                if (acHints.any { base.contains(it) }) nativeAc += base
            }

            // scan dex + manifest strings for signature-check hints
            z.entries().toList().filter { it.name.endsWith(".dex") || it.name == "AndroidManifest.xml" }
                .forEach { e ->
                    val txt = z.getInputStream(e).readBytes().toString(Charsets.ISO_8859_1)
                    listOf("getPackageInfo", "signatures", "GET_SIGNATURES", "signingInfo", "GET_SIGNING_CERTIFICATES")
                        .forEach { if (txt.contains(it)) sigHints += it }
                    listOf("photon", "playfab", "nakama", "mirror", "colyseus", "socket.io")
                        .forEach { if (txt.contains(it, true)) backend = it }
                }
        }
        return ScanReport(unity, backend, integrity, nativeAc.distinct(), sigHints.distinct(), il2cpp, mono)
    }
}
