package com.example.smbphotos.smb

import com.example.smbphotos.model.SmbConfig
import com.example.smbphotos.model.SmbPhoto
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2CreateOptions
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig as SmbjConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.util.EnumSet
import java.util.concurrent.TimeUnit

class SmbClientManager : Closeable {

    private var client: SMBClient? = null
    private var connection: Connection? = null
    private var session: Session? = null
    private var share: DiskShare? = null
    private var config: SmbConfig? = null

    companion object {
        private val PHOTO_EXTENSIONS = setOf(
            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp", ".heic", ".heif"
        )

        fun isPhotoFile(fileName: String): Boolean {
            val lower = fileName.lowercase()
            return PHOTO_EXTENSIONS.any { lower.endsWith(it) }
        }
    }

    fun connect(config: SmbConfig) {
        close()
        this.config = config

        val smbConfig = SmbjConfig.builder()
            .withTimeout(30, TimeUnit.SECONDS)
            .withSoTimeout(30, TimeUnit.SECONDS)
            .build()

        client = SMBClient(smbConfig)
        connection = client!!.connect(config.serverAddress)

        val authContext = if (config.username.isNotBlank()) {
            AuthenticationContext(
                config.username,
                config.password.toCharArray(),
                config.domain.ifBlank { null }
            )
        } else {
            AuthenticationContext.guest()
        }

        session = connection!!.authenticate(authContext)
        share = session!!.connectShare(config.shareName) as DiskShare
    }

    fun listPhotos(remotePath: String): List<SmbPhoto> {
        val diskShare = share ?: throw IllegalStateException("Not connected to SMB share")

        val normalizedPath = remotePath.trimStart('\\', '/')
        val listing = diskShare.list(normalizedPath)

        return listing
            .filter { entry ->
                val name = entry.fileName
                name != "." && name != ".." && isPhotoFile(name)
            }
            .map { entry ->
                val fullPath = if (normalizedPath.isEmpty()) {
                    entry.fileName
                } else {
                    "$normalizedPath\\${entry.fileName}"
                }
                SmbPhoto(
                    fileName = entry.fileName,
                    remotePath = fullPath,
                    fileSize = entry.endOfFile
                )
            }
            .sortedBy { it.fileName.lowercase() }
    }

    fun downloadPhoto(remotePath: String): ByteArray {
        val diskShare = share ?: throw IllegalStateException("Not connected to SMB share")

        val file = diskShare.openFile(
            remotePath,
            EnumSet.of(AccessMask.GENERIC_READ),
            EnumSet.of(FileAttributes.FILE_ATTRIBUTE_NORMAL),
            EnumSet.of(SMB2ShareAccess.FILE_SHARE_READ),
            SMB2CreateDisposition.FILE_OPEN,
            EnumSet.noneOf(SMB2CreateOptions::class.java)
        )

        return file.use { f ->
            val inputStream = f.inputStream
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var bytesRead: Int
            while (inputStream.read(chunk).also { bytesRead = it } != -1) {
                buffer.write(chunk, 0, bytesRead)
            }
            buffer.toByteArray()
        }
    }

    fun downloadThumbnail(remotePath: String, maxBytes: Long = 512 * 1024): ByteArray {
        val diskShare = share ?: throw IllegalStateException("Not connected to SMB share")

        val file = diskShare.openFile(
            remotePath,
            EnumSet.of(AccessMask.GENERIC_READ),
            EnumSet.of(FileAttributes.FILE_ATTRIBUTE_NORMAL),
            EnumSet.of(SMB2ShareAccess.FILE_SHARE_READ),
            SMB2CreateDisposition.FILE_OPEN,
            EnumSet.noneOf(SMB2CreateOptions::class.java)
        )

        return file.use { f ->
            val inputStream = f.inputStream
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var totalRead = 0L
            var bytesRead: Int
            while (inputStream.read(chunk).also { bytesRead = it } != -1 && totalRead < maxBytes) {
                buffer.write(chunk, 0, bytesRead)
                totalRead += bytesRead
            }
            buffer.toByteArray()
        }
    }

    override fun close() {
        try { share?.close() } catch (_: Exception) {}
        try { session?.close() } catch (_: Exception) {}
        try { connection?.close() } catch (_: Exception) {}
        try { client?.close() } catch (_: Exception) {}
        share = null
        session = null
        connection = null
        client = null
        config = null
    }
}
