package ai.venice.goldeneyes.data

data class InstalledApp(
    val label: String,
    val packageName: String,
    val apkPaths: List<String>,
    val isSplit: Boolean,
    val versionName: String?
)

data class ScanReport(
    val unity: Boolean,
    val backend: String,
    val hasPlayIntegrity: Boolean,
    val nativeAcLibs: List<String>,
    val signatureCheckHints: List<String>,
    val il2cpp: Boolean,
    val mono: Boolean
) {
    val strategy: String get() = when {
        nativeAcLibs.isNotEmpty() -> "Native AC suppression + sig patch"
        hasPlayIntegrity -> "Integrity call patch + resign"
        signatureCheckHints.isNotEmpty() -> "Signature check patch"
        else -> "Standard resign + loader inject"
    }
}

enum class PatchStage { SCAN, EXTRACT, MERGE, PATCH_SIG, PATCH_BAN, INJECT_SO, REBUILD, SIGN, INSTALL, DONE, ERROR }

data class PatchProgress(val stage: PatchStage, val detail: String = "")
