package com.blay.surveyor.cad.io

import com.blay.surveyor.cad.model.CadDrawing

sealed interface CadImportResult {
    data class Success(val drawing: CadDrawing) : CadImportResult
    data class Unsupported(val message: String) : CadImportResult
}

/**
 * DWG is deliberately behind an adapter boundary.
 * Connect a licensed native DWG SDK (for example ODA Drawings SDK) here
 * after obtaining Android binaries and the appropriate redistribution license.
 */
interface DwgReader {
    fun read(bytes: ByteArray, sourceName: String): CadDrawing
}

object CadFileAdapter {
    fun importDxf(text: String, sourceName: String) =
        CadImportResult.Success(DxfAsciiReader.read(text, sourceName))

    fun importDwg(bytes: ByteArray, sourceName: String, dwgReader: DwgReader? = null): CadImportResult {
        if (dwgReader == null) return CadImportResult.Unsupported(
            "Pembacaan DWG native belum diaktifkan. Integrasi memerlukan SDK DWG berlisensi dan binary Android."
        )
        return CadImportResult.Success(dwgReader.read(bytes, sourceName))
    }
}
