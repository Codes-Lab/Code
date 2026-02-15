package com.example.smbphotos.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smbphotos.SmbPhotosApp
import com.example.smbphotos.databinding.ActivityConnectBinding
import com.example.smbphotos.model.SmbConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ConnectActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConnectBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConnectBinding.inflate(layoutInflater)
        setContentView(binding.root)

        title = "Connect to SMB Share"

        // Restore last used values from preferences
        val prefs = getSharedPreferences("smb_prefs", MODE_PRIVATE)
        binding.editServerAddress.setText(prefs.getString("server", ""))
        binding.editShareName.setText(prefs.getString("share", ""))
        binding.editRemotePath.setText(prefs.getString("path", ""))
        binding.editUsername.setText(prefs.getString("username", ""))
        binding.editDomain.setText(prefs.getString("domain", ""))

        binding.btnConnect.setOnClickListener { attemptConnect() }
    }

    private fun attemptConnect() {
        val server = binding.editServerAddress.text.toString().trim()
        val share = binding.editShareName.text.toString().trim()
        val path = binding.editRemotePath.text.toString().trim()
        val username = binding.editUsername.text.toString().trim()
        val password = binding.editPassword.text.toString()
        val domain = binding.editDomain.text.toString().trim()

        if (server.isBlank()) {
            binding.editServerAddress.error = "Server address is required"
            return
        }
        if (share.isBlank()) {
            binding.editShareName.error = "Share name is required"
            return
        }

        val config = SmbConfig(
            serverAddress = server,
            shareName = share,
            remotePath = path,
            username = username,
            password = password,
            domain = domain
        )

        setLoading(true)
        binding.txtError.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val smbClient = (application as SmbPhotosApp).smbClientManager

                withContext(Dispatchers.IO) {
                    smbClient.connect(config)
                }

                // Save preferences (not password) for convenience
                getSharedPreferences("smb_prefs", MODE_PRIVATE).edit().apply {
                    putString("server", server)
                    putString("share", share)
                    putString("path", path)
                    putString("username", username)
                    putString("domain", domain)
                    apply()
                }

                val intent = Intent(this@ConnectActivity, GalleryActivity::class.java).apply {
                    putExtra("remote_path", path)
                    putExtra("server_name", "$server/$share")
                }
                startActivity(intent)

            } catch (e: Exception) {
                binding.txtError.text = getString(
                    com.example.smbphotos.R.string.error_connection,
                    e.message ?: "Unknown error"
                )
                binding.txtError.visibility = View.VISIBLE
            } finally {
                setLoading(false)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnConnect.isEnabled = !loading
        binding.btnConnect.text = if (loading) {
            getString(com.example.smbphotos.R.string.connecting)
        } else {
            getString(com.example.smbphotos.R.string.connect)
        }
    }
}
