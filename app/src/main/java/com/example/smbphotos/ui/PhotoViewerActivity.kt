package com.example.smbphotos.ui

import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smbphotos.SmbPhotosApp
import com.example.smbphotos.databinding.ActivityPhotoViewerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PhotoViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPhotoViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPhotoViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val remotePath = intent.getStringExtra("remote_path") ?: run {
            finish()
            return
        }
        val fileName = intent.getStringExtra("file_name") ?: "Photo"

        title = fileName
        binding.txtFileName.text = fileName

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        loadFullImage(remotePath)
    }

    private fun loadFullImage(remotePath: String) {
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val smbClient = (application as SmbPhotosApp).smbClientManager
                val bytes = withContext(Dispatchers.IO) {
                    smbClient.downloadPhoto(remotePath)
                }

                val bitmap = withContext(Dispatchers.Default) {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }

                if (bitmap != null) {
                    binding.imageViewFull.setImageBitmap(bitmap)
                } else {
                    Toast.makeText(
                        this@PhotoViewerActivity,
                        "Failed to decode image",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@PhotoViewerActivity,
                    "Error loading photo: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
