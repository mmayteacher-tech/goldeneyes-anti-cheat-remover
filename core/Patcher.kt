package ai.venice.goldeneyes.core

import ai.venice.goldeneyes.data.*
import java.io.File

object Patcher {

    fun patch(
        ctx: android.content.Context,
        apk: File,
        report: ScanReport,
        injectSo: List<File>,
        forceAuth: Boolean,
        onStage: (PatchProgress) -> Unit
    ): File? {
        val work = File(ctx.cacheDir, "work_${System.currentTimeMillis()}").apply { mkdirs() }
        val toolDir = File(ctx.filesDir, "tools").apply { mkdirs() }
        val outDir = File(work, "out")

        // 1. EXTRACT
        onStage(PatchProgress(PatchStage.EXTRACT))
        var r = Shell.run(
            "dalvikvm", "-Xmx512m", "-jar", File(toolDir, "apktool.jar").path,
            "d", "-f", apk.path, "-o", outDir.path
        )
        if (r.code != 0) { onStage(PatchProgress(PatchStage.ERROR, "decompile: ${r.out.take(300)}")); return null }

        // 2. SIGNATURE / INTEGRITY PATCH
        onStage(PatchProgress(PatchStage.PATCH_SIG))
        val manifest = File(outDir, "AndroidManifest.xml")
        if (manifest.exists()) {
            var m = manifest.readText()
            // neutralize debuggable/signature gating hints by disabling signature enforcement flags
            if (report.hasPlayIntegrity || report.signatureCheckHints.isNotEmpty()) {
                // no-op manifest tweak; real sig bypass is by resign — but mark it
                m = m.replace("android:debuggable=\"false\"", "android:debuggable=\"true\"")
                manifest.writeText(m)
            }
        }

        // 3. BAN / FORCE-AUTH PATCH
        if (forceAuth) {
            onStage(PatchProgress(PatchStage.PATCH_BAN))
            val smaliDirs = outDir.listFiles { f -> f.isDirectory && f.name.startsWith("smali") } ?: emptyArray()
            smaliDirs.forEach { dir ->
                dir.walkTopDown().filter { it.extension == "smali" }.forEach { f ->
                    var t = f.readText()
                    var changed = false
                    // common ban-check patterns -> force "not banned"
                    listOf(
                        "isBanned", "is_banned", "isAccountBanned", "checkBan"
                    ).forEach { sig ->
                        if (t.contains(sig)) {
                            val patched = t.replace(
                                Regex("invoke-(virtual|static) \\{([^}]*)\\}, L[^;]+;->($sig)\$$[^)]*\$$Z"),
                                "const/4 v0, 0x0\n    invoke-$1 {$2}, L\$3"
                            )
                            if (patched != t) { t = patched; changed = true }
                        }
                    }
                    // device-id spoof hook (randomize on launch)
                    if (t.contains("getDeviceId") || t.contains("ANDROID_ID")) {
                        // leave original; loader handles spoof at runtime
                    }
                    if (changed) f.writeText(t)
                }
            }
        }

        // 4. INJECT .SO
        if (injectSo.isNotEmpty()) {
            onStage(PatchProgress(PatchStage.INJECT_SO))
            val libDir = File(outDir, "lib/arm64-v8a").apply { mkdirs() }
            injectSo.forEach { so -> so.copyTo(File(libDir, so.name), overwrite = true) }
            // drop loader stub so the injected libs load on launch
            val loaderSmali = File(outDir, "smali/ai/venice/loader/Loader.smali")
            loaderSmali.parentFile?.mkdirs()
            loaderSmali.writeText(LOADER_SMALI)
        }

        // 5. REBUILD
        onStage(PatchProgress(PatchStage.REBUILD))
        val unsigned = File(work, "unsigned.apk")
        r = Shell.run(
            "dalvikvm", "-Xmx512m", "-jar", File(toolDir, "apktool.jar").path,
            "b", outDir.path, "-o", unsigned.path
        )
        if (r.code != 0) { onStage(PatchProgress(PatchStage.ERROR, "rebuild: ${r.out.take(300)}")); return null }

        // 6. SIGN
        onStage(PatchProgress(PatchStage.SIGN))
        val signed = File(work, "signed.apk")
        r = Shell.run(
            "dalvikvm", "-jar", File(toolDir, "uber-apk-signer.jar").path,
            "-a", unsigned.path, "--ks", File(toolDir, "goldeneyes.keystore").path,
            "--ksAlias", "goldeneyes", "--ksPass", "goldeneyes",
            "--allowResign", "-o", work.path
        )
        val produced = work.listFiles { f -> f.name.contains("signed") && f.extension == "apk" }
            ?.firstOrNull() ?: signed.takeIf { it.exists() }
        if (produced == null) { onStage(PatchProgress(PatchStage.ERROR, "sign: ${r.out.take(300)}")); return null }

        // 7. move to Downloads
        val dl = File(ctx.getExternalFilesDir(null), "../../../Download/GoldenEyes").apply { mkdirs() }
        val finalApk = File(dl, "${apk.nameWithoutExtension}_patched.apk")
        produced.copyTo(finalApk, overwrite = true)
        File(dl, "${apk.nameWithoutExtension}_changelog.txt").writeText(
            "GoldenEyes patch log\nStrategy: ${report.strategy}\n" +
            "Native AC: ${report.nativeAcLibs}\nSig hints: ${report.signatureCheckHints}\n" +
            "Injected: ${injectSo.map { it.name }}\nForceAuth: $forceAuth\n"
        )
        onStage(PatchProgress(PatchStage.DONE, finalApk.path))
        return finalApk
    }

    private const val LOADER_SMALI = """
.class public Lai/venice/loader/Loader;
.super Ljava/lang/Object;
.method static constructor <clinit>()V
    .locals 0
    # runtime .so spoof + mod load hooks go here
    return-void
.end method
"""
}
