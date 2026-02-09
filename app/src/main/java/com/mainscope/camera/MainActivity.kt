package com.mainscope.camera

import android.hardware.usb.UsbDevice
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mainscope.camera.ui.theme.CameraTheme

class MainActivity : ComponentActivity() {

    private lateinit var camera: UVCCamera

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        camera = UVCCamera(this)

        setContent {
            CameraTheme() {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    UVCCameraScreen(camera)
                }
            }
        }

        camera.initialize()
    }

    override fun onDestroy() {
        super.onDestroy()
        camera.release()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UVCCameraScreen(camera: UVCCamera) {
    val context = LocalContext.current
    val isCameraActive by camera.isActive.collectAsState()
    val attachedDevice by camera.attachedDevice.collectAsState()
    var deviceList by remember { mutableStateOf<List<UsbDevice>>(emptyList()) }
    var showDeviceList by remember { mutableStateOf(false) }

    LaunchedEffect(attachedDevice) {
        attachedDevice?.let { device ->
            Toast.makeText(
                context,
                "USB Device attached: ${device.deviceName}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("USB Camera") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    IconButton(onClick = {
                        deviceList = camera.getDeviceList()
                        showDeviceList = !showDeviceList
                    }) {
                        Text("Devices")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isCameraActive) {
                CameraPreview(
                    cameraHelper = camera,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            "No USB Camera Connected",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            "Please connect a USB camera",
                            color = Color.Gray,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Button(
                            onClick = {
                                deviceList = camera.getDeviceList()
                                if (deviceList.isEmpty()) {
                                    Toast.makeText(
                                        context,
                                        "No USB devices found",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    showDeviceList = true
                                }
                            }
                        ) {
                            Text("Scan for Devices")
                        }
                    }
                }
            }

            Card(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isCameraActive)
                        Color(0xFF4CAF50).copy(alpha = 0.8f)
                    else
                        Color(0xFFF44336).copy(alpha = 0.8f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(
                                if (isCameraActive) Color.White else Color.Black,
                                shape = MaterialTheme.shapes.small
                            )
                    )
                    Text(
                        if (isCameraActive) "Camera Active" else "Camera Inactive",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (showDeviceList) {
                DeviceListDialog(
                    devices = deviceList,
                    onDismiss = { showDeviceList = false },
                    onDeviceSelected = { device ->
                        camera.requestPermission(device)
                        showDeviceList = false
                    }
                )
            }
        }
    }
}

@Composable
fun DeviceListDialog(
    devices: List<UsbDevice>,
    onDismiss: () -> Unit,
    onDeviceSelected: (UsbDevice) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("USB Devices") },
        text = {
            if (devices.isEmpty()) {
                Text("No USB devices found. Please connect a USB camera.")
            } else {
                LazyColumn {
                    items(devices) { device ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            onClick = { onDeviceSelected(device) }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    "Device: ${device.deviceName}",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    "Product ID: ${device.productId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                                Text(
                                    "Vendor ID: ${device.vendorId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
