package com.mainscope.camera

import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.usb.UsbDevice
import android.util.Log
import android.view.Surface
import com.serenegiant.usb.IFrameCallback
import com.serenegiant.usb.USBMonitor
import com.serenegiant.usb.UVCCamera
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer

class UVCCamera(private val context: Context) {

    private var usbMonitor: USBMonitor? = null
    private var uvcCamera: UVCCamera? = null
    private var surfaceTexture: SurfaceTexture? = null
    private var surface: Surface? = null

    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    private val _attachedDevice = MutableStateFlow<UsbDevice?>(null)
    val attachedDevice: StateFlow<UsbDevice?> = _attachedDevice.asStateFlow()

    private val onDeviceConnectListener = object : USBMonitor.OnDeviceConnectListener {
        override fun onAttach(device: UsbDevice?) {
            Log.i(TAG, "USB Device attached: ${device?.deviceName}")
            device?.let {
                _attachedDevice.value = it
                usbMonitor?.requestPermission(it)
            }
        }

        override fun onConnect(
            device: UsbDevice?,
            ctrlBlock: USBMonitor.UsbControlBlock?,
            createNew: Boolean
        ) {
            Log.i(TAG, "USB Device connected: ${device?.deviceName}")
            ctrlBlock?.let {
                openCamera(it)
            }
        }

        override fun onDisconnect(device: UsbDevice?, ctrlBlock: USBMonitor.UsbControlBlock?) {
            Log.i(TAG, "USB Device disconnected: ${device?.deviceName}")
            closeCamera()
        }

        override fun onDettach(device: UsbDevice?) {
            Log.i(TAG, "USB Device detached: ${device?.deviceName}")
            _attachedDevice.value = null
            closeCamera()
        }

        override fun onCancel(device: UsbDevice?) {
            Log.i(TAG, "USB permission cancelled for: ${device?.deviceName}")
        }
    }

    fun initialize() {
        usbMonitor = USBMonitor(context, onDeviceConnectListener)
        usbMonitor?.register()
    }

    fun startPreview(texture: SurfaceTexture) {
        surfaceTexture = texture
        surface = Surface(texture)

        Log.e("TESLA", "DUARTE: $uvcCamera")

        uvcCamera?.let { camera ->
            try {
                camera.setPreviewSize(
                    PREVIEW_WIDTH,
                    PREVIEW_HEIGHT,
                    UVCCamera.FRAME_FORMAT_MJPEG
                )
                camera.setPreviewDisplay(surface)
                camera.startPreview()
                _isActive.value = true
                Log.i(TAG, "Preview started")
            } catch (e: Exception) {
                Log.i(TAG, "Error starting preview: ${e.message}", e)
                _isActive.value = false
            }
        }
    }

    fun stopPreview() {
        try {
            uvcCamera?.stopPreview()
            _isActive.value = false
            Log.i(TAG, "Preview stopped")
        } catch (e: Exception) {
            Log.i(TAG, "Error stopping preview: ${e.message}", e)
        }
    }

    private fun openCamera(ctrlBlock: USBMonitor.UsbControlBlock) {
        try {
            uvcCamera = UVCCamera()
            uvcCamera?.open(ctrlBlock)

            Log.i(TAG, "Camera opened successfully: $surfaceTexture")

            surfaceTexture?.let { texture ->
                startPreview(texture)
            }
        } catch (e: Exception) {
            Log.i(TAG, "Error opening camera: ${e.message}", e)
            uvcCamera = null
            _isActive.value = false
        }
    }

    private fun closeCamera() {
        try {
            stopPreview()
            uvcCamera?.close()
            uvcCamera?.destroy()
            uvcCamera = null

            surface?.release()
            surface = null

            Log.i(TAG, "Camera closed")
        } catch (e: Exception) {
            Log.i(TAG, "Error closing camera: ${e.message}", e)
        }
    }

    fun getDeviceList(): List<UsbDevice> {
        return usbMonitor?.deviceList?.toList() ?: emptyList()
    }

    fun requestPermission(device: UsbDevice) {
        usbMonitor?.requestPermission(device)
    }

    fun release() {
        closeCamera()
        usbMonitor?.unregister()
        usbMonitor?.destroy()
        usbMonitor = null
    }

    fun takePicture(callback: (ByteBuffer) -> Unit) {
        uvcCamera?.setFrameCallback(object : IFrameCallback {
            override fun onFrame(frame: ByteBuffer?) {
                frame?.let {
                    callback(it)
                    // Remove callback after capturing one frame
                    uvcCamera?.setFrameCallback(null, UVCCamera.PIXEL_FORMAT_RGB565)
                }
            }
        }, UVCCamera.PIXEL_FORMAT_RGB565)
    }

    companion object {
        private const val TAG = "UVCCamera"
        private const val PREVIEW_WIDTH = 640
        private const val PREVIEW_HEIGHT = 480
//        private const val PREVIEW_MODE = UVCCamera.FRAME_FORMAT_MJPEG
    }
}
