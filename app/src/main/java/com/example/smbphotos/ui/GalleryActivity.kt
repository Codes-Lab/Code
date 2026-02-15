package com.example.smbphotos.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.smbphotos.R
import com.example.smbphotos.SmbPhotosApp
import com.example.smbphotos.adapter.PhotoAdapter
import com.example.smbphotos.databinding.ActivityGalleryBinding
import com.example.smbphotos.model.SmbPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GalleryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGalleryBinding
    private lateinit var adapter: PhotoAdapter
    private var remotePath: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGalleryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        remotePath = intent.getStringExtra("remote_path") ?: ""
        val serverName = intent.getStringExtra("server_name") ?: "SMB Share"
        title = serverName

        val smbClient = (application as SmbPhotosApp).smbClientManager

        adapter = PhotoAdapter(smbClient, lifecycleScope) { photo ->
            openPhotoViewer(photo)
        }

        binding.recyclerPhotos.layoutManager = GridLayoutManager(this, 2)
        binding.recyclerPhotos.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener { loadPhotos() }

        loadPhotos()
    }

    private fun loadPhotos() {
        binding.progressBar.visibility = View.VISIBLE
        binding.emptyView.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val smbClient = (application as SmbPhotosApp).smbClientManager
                val photos = withContext(Dispatchers.IO) {
                    smbClient.listPhotos(remotePath)
                }

                adapter.submitList(photos)

                if (photos.isEmpty()) {
                    binding.emptyView.visibility = View.VISIBLE
                }

                supportActionBar?.subtitle = getString(R.string.photo_count, photos.size)

            } catch (e: Exception) {
                Toast.makeText(
                    this@GalleryActivity,
                    getString(R.string.error_loading, e.message),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun openPhotoViewer(photo: SmbPhoto) {
        val intent = Intent(this, PhotoViewerActivity::class.java).apply {
            putExtra("remote_path", photo.remotePath)
            putExtra("file_name", photo.fileName)
        }
        startActivity(intent)
    }
}
