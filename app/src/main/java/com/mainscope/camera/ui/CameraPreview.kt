package com.mainscope.camera

import android.graphics.SurfaceTexture
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun CameraPreview(
    cameraHelper: UVCCamera,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        onDispose {
            cameraHelper.stopPreview()
        }
    }

    AndroidView(
        factory = { context ->
            TextureView(context).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        surface: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        cameraHelper.startPreview(surface)
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surface: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) { }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        cameraHelper.stopPreview()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) { }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
