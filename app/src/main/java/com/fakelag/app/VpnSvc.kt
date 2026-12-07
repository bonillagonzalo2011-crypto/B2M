package com.fakelag.app

import android.content.Intent
import android.net.VpnService

class VpnSvc : VpnService() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_NOT_STICKY
    }
}
