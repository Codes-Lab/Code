package com.example.smbphotos.adapter

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.smbphotos.R
import com.example.smbphotos.databinding.ItemPhotoBinding
import com.example.smbphotos.model.SmbPhoto
import com.example.smbphotos.smb.SmbClientManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PhotoAdapter(
    private val smbClient: SmbClientManager,
    private val scope: CoroutineScope,
    private val onPhotoClick: (SmbPhoto) -> Unit
) : ListAdapter<SmbPhoto, PhotoAdapter.PhotoViewHolder>(PhotoDiffCallback()) {

    private val thumbnailCache = mutableMapOf<String, ByteArray>()

    inner class PhotoViewHolder(
        private val binding: ItemPhotoBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var loadJob: Job? = null

        fun bind(photo: SmbPhoto) {
            binding.txtPhotoName.text = photo.fileName
            binding.imageThumb.setImageResource(android.R.color.darker_gray)

            binding.root.setOnClickListener {
                onPhotoClick(photo)
            }

            loadJob?.cancel()
            loadJob = scope.launch {
                try {
                    val bytes = thumbnailCache[photo.remotePath]
                        ?: withContext(Dispatchers.IO) {
                            smbClient.downloadThumbnail(photo.remotePath)
                        }.also { thumbnailCache[photo.remotePath] = it }

                    val bitmap = withContext(Dispatchers.Default) {
                        val options = BitmapFactory.Options().apply {
                            inJustDecodeBounds = true
                        }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

                        val scaleFactor = maxOf(1,
                            minOf(options.outWidth / 300, options.outHeight / 300)
                        )
                        val scaleOptions = BitmapFactory.Options().apply {
                            inSampleSize = scaleFactor
                        }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, scaleOptions)
                    }

                    binding.imageThumb.setImageBitmap(bitmap)
                } catch (_: Exception) {
                    binding.imageThumb.setImageResource(android.R.drawable.ic_menu_report_image)
                }
            }
        }

        fun cancelLoad() {
            loadJob?.cancel()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        val binding = ItemPhotoBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PhotoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onViewRecycled(holder: PhotoViewHolder) {
        super.onViewRecycled(holder)
        holder.cancelLoad()
    }

    class PhotoDiffCallback : DiffUtil.ItemCallback<SmbPhoto>() {
        override fun areItemsTheSame(oldItem: SmbPhoto, newItem: SmbPhoto): Boolean =
            oldItem.remotePath == newItem.remotePath

        override fun areContentsTheSame(oldItem: SmbPhoto, newItem: SmbPhoto): Boolean =
            oldItem == newItem
    }
}
