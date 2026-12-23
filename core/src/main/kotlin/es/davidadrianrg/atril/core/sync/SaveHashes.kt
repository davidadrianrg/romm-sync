package es.davidadrianrg.atril.core.sync

import java.io.File
import java.security.MessageDigest

/**
 * Hashes de blobs de saves.
 *
 * RomM espera el MD5 del blob subido en `content_hash` (no el SHA-1 que usa
 * el Device Sync Protocol para negociar): sin él guarda `last_sync_hash = null`
 * para el device y cada negotiate lo trata como «el cliente cambió» → falsos
 * conflictos.
 */
object SaveHashes {

    fun md5(file: File, bufferSize: Int = 64 * 1024): String = digest(file, "MD5", bufferSize)

    fun sha1(file: File, bufferSize: Int = 64 * 1024): String = digest(file, "SHA-1", bufferSize)

    fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    private fun digest(file: File, algorithm: String, bufferSize: Int): String {
        val md = MessageDigest.getInstance(algorithm)
        file.inputStream().use { input ->
            val buf = ByteArray(bufferSize)
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                md.update(buf, 0, read)
            }
        }
        return hex(md.digest())
    }
}
