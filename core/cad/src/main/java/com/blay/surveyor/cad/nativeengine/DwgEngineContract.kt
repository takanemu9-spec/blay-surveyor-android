package com.blay.surveyor.cad.nativeengine

/**
 * Boundary for a licensed native DWG SDK integration.
 *
 * The app deliberately does not pretend that DWG is DXF. A production implementation
 * must be supplied by a licensed vendor SDK and must preserve the original DWG file.
 */
interface DwgEngine {
    val engineName: String
    fun isAvailable(): Boolean
    fun open(bytes: ByteArray, fileName: String): DwgOpenResult
}

sealed interface DwgOpenResult {
    data class Opened(val drawingHandle: Long, val entityCount: Int) : DwgOpenResult
    data class Unsupported(val reason: String) : DwgOpenResult
}

object DwgEngineRegistry {
    /** No native vendor SDK is bundled until a licence and Android AAR/JNI package are configured. */
    fun current(): DwgEngine = MissingLicensedDwgEngine
}

private object MissingLicensedDwgEngine : DwgEngine {
    override val engineName: String = "DWG native engine (SDK not configured)"
    override fun isAvailable(): Boolean = false
    override fun open(bytes: ByteArray, fileName: String): DwgOpenResult =
        DwgOpenResult.Unsupported("DWG native SDK belum dipasang. File DWG tidak akan diperlakukan sebagai DXF.")
}
