package com.fakelag.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast

private val JS_EXTRA = """
(function(){
  if(window.__x){return;}
  window.__x=1;
  document.addEventListener('click',function(e){
    var t=e.target;
    var p=t.closest('#power');
    if(p){
      e.stopPropagation();
      e.preventDefault();
      if(document.getElementById('sw1').checked){Android.alternarBola();}
      return;
    }
    var rs=document.getElementById('nuevo2').children[1].children;
    for(var i=0;i<rs.length;i++){
      if(rs[i].contains(t)){
        e.stopPropagation();
        e.preventDefault();
        Android.permiso(i);
        return;
      }
    }
  },true);
  document.getElementById('sw1').addEventListener('change',function(){
    if(!this.checked){Android.apagarBola();}
  });
})();
"""

class MainActivity : Activity() {

    private lateinit var web: WebView
    private var notifIntentos = 0
    private var bolaActiva = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        web = WebView(this)
        web.setBackgroundColor(Color.BLACK)
        setContentView(web)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.addJavascriptInterface(Puente(), "Android")
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                view?.evaluateJavascript(JS_EXTRA, null)
                refrescar()
            }
        }
        web.loadUrl("file:///android_asset/index.html")
    }

    override fun onResume() {
        super.onResume()
        refrescar()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        refrescar()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refrescar()
    }

    inner class Puente {
        @JavascriptInterface
        fun permiso(i: Int) {
            runOnUiThread { pedirPermiso(i) }
        }

        @JavascriptInterface
        fun alternarBola() {
            runOnUiThread { alternar() }
        }

        @JavascriptInterface
        fun apagarBola() {
            runOnUiThread { detenerBola() }
        }
    }

    private fun aviso(texto: String) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show()
    }

    private fun notificacionesOk(): Boolean {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.areNotificationsEnabled()
    }

    private fun pedirPermiso(i: Int) {
        when (i) {
            0 -> {
                val v = VpnService.prepare(this)
                if (v != null) {
                    startActivityForResult(v, 10)
                } else {
                    aviso("VPN ya permitida")
                }
            }
            1 -> {
                if (Settings.canDrawOverlays(this)) {
                    aviso("Ya permitido")
                } else {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + packageName)
                        )
                    )
                }
            }
            2 -> {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                if (pm.isIgnoringBatteryOptimizations(packageName)) {
                    aviso("Ya permitido")
                } else {
                    startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:" + packageName)
                        )
                    )
                }
            }
            3 -> {
                if (notificacionesOk()) {
                    aviso("Ya permitido")
                } else {
                    notifIntentos++
                    if (Build.VERSION.SDK_INT >= 33 && notifIntentos == 1) {
                        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 11)
                    } else {
                        val n = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        n.putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        startActivity(n)
                    }
                }
            }
        }
    }

    private fun alternar() {
        if (!Settings.canDrawOverlays(this)) {
            aviso("Primero permite: Mostrar sobre otras apps")
            return
        }
        if (bolaActiva) detenerBola() else iniciarBola()
    }

    private fun iniciarBola() {
        startForegroundService(Intent(this, BubbleService::class.java))
        bolaActiva = true
    }

    private fun detenerBola() {
        stopService(Intent(this, BubbleService::class.java))
        bolaActiva = false
    }

    private fun refrescar() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val a = VpnService.prepare(this) == null
        val b = Settings.canDrawOverlays(this)
        val c = pm.isIgnoringBatteryOptimizations(packageName)
        val d = notificacionesOk()
        web.evaluateJavascript(
            "(function(){try{estado=[$a,$b,$c,$d];for(var i=0;i<4;i++){pintar(i);}}catch(e){}})();",
            null
        )
    }
}
