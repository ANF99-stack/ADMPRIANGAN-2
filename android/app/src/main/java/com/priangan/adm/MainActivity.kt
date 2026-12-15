
package com.priangan.adm

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.os.Build

class MainActivity : Activity() {

    private lateinit var webView: WebView

    private var pendingPermissionRequest: PermissionRequest? = null
    private var pendingGeoCallback: GeolocationPermissions.Callback? = null
    private var pendingGeoOrigin: String? = null

    private val cameraPermission = Manifest.permission.CAMERA
    private val fineLocation = Manifest.permission.ACCESS_FINE_LOCATION
    private val coarseLocation = Manifest.permission.ACCESS_COARSE_LOCATION

    private fun enableFullScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let {
                it.hide(
                    WindowInsets.Type.statusBars() or
                    WindowInsets.Type.navigationBars()
                )
                it.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableFullScreen()

        webView = WebView(this)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = false
        webView.settings.cacheMode =
            android.webkit.WebSettings.LOAD_NO_CACHE
        webView.settings.setGeolocationEnabled(true)

        webView.webViewClient = WebViewClient()

        webView.webChromeClient = object : WebChromeClient() {

            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    val needed = mutableListOf<String>()

                    if (request.resources.contains(
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE
                        ) &&
                        checkSelfPermission(cameraPermission) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        needed.add(cameraPermission)
                    }

                    if (needed.isEmpty()) {
                        request.grant(request.resources)
                    } else {
                        pendingPermissionRequest = request
                        requestPermissions(needed.toTypedArray(), 101)
                    }
                }
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String,
                callback: GeolocationPermissions.Callback
            ) {
                val fineGranted =
                    checkSelfPermission(fineLocation) ==
                    PackageManager.PERMISSION_GRANTED

                val coarseGranted =
                    checkSelfPermission(coarseLocation) ==
                    PackageManager.PERMISSION_GRANTED

                if (fineGranted || coarseGranted) {
                    callback.invoke(origin, true, false)
                } else {
                    pendingGeoOrigin = origin
                    pendingGeoCallback = callback

                    requestPermissions(
                        arrayOf(fineLocation, coarseLocation),
                        102
                    )
                }
            }
        }

        setContentView(webView)

        webView.loadUrl(
            "https://anf99-stack.github.io/ADMPRIANGAN-2/"
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        when (requestCode) {
            101 -> {
                val granted =
                    checkSelfPermission(cameraPermission) ==
                    PackageManager.PERMISSION_GRANTED

                pendingPermissionRequest?.let { request ->
                    if (granted) {
                        request.grant(request.resources)
                    } else {
                        request.deny()
                    }
                }

                pendingPermissionRequest = null
            }

            102 -> {
                val granted =
                    checkSelfPermission(fineLocation) ==
                    PackageManager.PERMISSION_GRANTED ||
                    checkSelfPermission(coarseLocation) ==
                    PackageManager.PERMISSION_GRANTED

                pendingGeoCallback?.invoke(
                    pendingGeoOrigin,
                    granted,
                    false
                )

                pendingGeoCallback = null
                pendingGeoOrigin = null
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableFullScreen()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
