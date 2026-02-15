package com.example.smbphotos.model

/**
 * Holds SMB connection configuration.
 */
data class SmbConfig(
    val serverAddress: String,
    val shareName: String,
    val remotePath: String,
    val username: String,
    val password: String,
    val domain: String = ""
)
