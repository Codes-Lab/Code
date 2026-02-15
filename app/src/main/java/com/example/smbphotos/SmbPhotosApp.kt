package com.example.smbphotos

import android.app.Application
import com.example.smbphotos.smb.SmbClientManager

class SmbPhotosApp : Application() {

    val smbClientManager = SmbClientManager()

    override fun onTerminate() {
        super.onTerminate()
        smbClientManager.close()
    }
}
