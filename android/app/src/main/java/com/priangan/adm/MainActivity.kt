package com.priangan.adm

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import android.graphics.Color
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowInsetsController

class MainActivity : Activity() {

    private var webView: WebView? = null
    private var pendingWebPermission: PermissionRequest? = null
    private var pendingGeoCallback: GeolocationPermissions.Callback? = null
    private var pendingGeoOrigin: String? = null

    companion object {
        private const val TAG = "ADM_PRIANGAN_STARTUP"
        private const val REQUEST_CAMERA = 101
        private const val REQUEST_LOCATION = 102
        private const val APP_URL = "https://anf99-stack.github.io/ADMPRIANGAN-2/apk-test/"
    }

    private fun enableFullScreen() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false)
                window.insetsController?.let { controller ->
                    controller.hide(
                        WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars()
                    )
                    controller.systemBarsBehavior =
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility =
                    (View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fullscreen setup failed", e)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(TAG, "onCreate started; SDK=${Build.VERSION.SDK_INT}; device=${Build.MANUFACTURER} ${Build.MODEL}")

        try {
            enableFullScreen()
            initializeWebView(savedInstanceState)
        } catch (e: Throwable) {
            Log.e(TAG, "FATAL startup error", e)
            showStartupError(e)
        }
    }

    private fun initializeWebView(savedInstanceState: Bundle?) {
        val view = WebView(this)
        webView = view

        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            cacheMode = WebSettings.LOAD_DEFAULT
            setGeolocationEnabled(true)
            mediaPlaybackRequiresUserGesture = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
        }

        view.webViewClient = object : WebViewClient() {
            override fun onReceivedError(
                view: WebView,
                request: android.webkit.WebResourceRequest,
                error: android.webkit.WebResourceError
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    Log.e(TAG, "Main frame load error: ${error.errorCode} ${error.description}")
                }
            }
        }

        view.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    if (isFinishing || isDestroyed) {
                        request.deny()
                        return@runOnUiThread
                    }

                    val requested = request.resources.toSet()
                    val cameraRequested = requested.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
                    val audioRequested = requested.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)

                    // Do not grant resources that the app has not explicitly checked.
                    if (requested.any {
                            it != PermissionRequest.RESOURCE_VIDEO_CAPTURE &&
                            it != PermissionRequest.RESOURCE_AUDIO_CAPTURE
                        }) {
                        request.deny()
                        return@runOnUiThread
                    }

                    val cameraGranted = !cameraRequested ||
                        checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    val audioGranted = !audioRequested ||
                        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

                    if (cameraGranted && audioGranted) {
                        request.grant(request.resources)
                    } else {
                        // This app manifest currently declares CAMERA only. Deny audio requests safely.
                        if (audioRequested && !audioGranted) {
                            request.deny()
                        } else {
                            pendingWebPermission = request
                            requestPermissions(arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA)
                        }
                    }
                }
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String,
                callback: GeolocationPermissions.Callback
            ) {
                val fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

                if (fine || coarse) {
                    callback.invoke(origin, true, false)
                } else {
                    pendingGeoOrigin = origin
                    pendingGeoCallback = callback
                    requestPermissions(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ),
                        REQUEST_LOCATION
                    )
                }
            }
        }

        setContentView(view)
        if (savedInstanceState != null) {
            view.restoreState(savedInstanceState)
        }
        if (view.url.isNullOrEmpty()) {
            view.loadUrl(APP_URL)
        }
        Log.i(TAG, "WebView initialized and navigation requested")
    }

    private fun showStartupError(error: Throwable) {
        val details = Log.getStackTraceString(error)
        val message = TextView(this).apply {
            text = "ADM PRIANGAN 2 gagal dimulai.\n\nSilakan kirim screenshot pesan ini kepada tim pengembang.\n\n${error.javaClass.simpleName}: ${error.message ?: "Tidak ada detail"}\n\n$details"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(25, 25, 25))
            textSize = 13f
            setPadding(28, 36, 28, 36)
            gravity = Gravity.CENTER_VERTICAL
        }
        setContentView(message)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            REQUEST_CAMERA -> {
                val granted = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                pendingWebPermission?.let { request ->
                    if (granted && !isFinishing && !isDestroyed) {
                        request.grant(request.resources)
                    } else {
                        request.deny()
                    }
                }
                pendingWebPermission = null
            }

            REQUEST_LOCATION -> {
                val granted =
                    checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

                pendingGeoCallback?.invoke(pendingGeoOrigin, granted, false)
                pendingGeoCallback = null
                pendingGeoOrigin = null
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableFullScreen()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        pendingWebPermission?.deny()
        pendingWebPermission = null
        pendingGeoCallback?.invoke(pendingGeoOrigin, false, false)
        pendingGeoCallback = null
        pendingGeoOrigin = null
        webView?.apply {
            stopLoading()
            webChromeClient = null
            webViewClient = WebViewClient()
            destroy()
        }
        webView = null
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val view = webView
        if (view != null && view.canGoBack()) {
            view.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
