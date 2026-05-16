package com.example.grama_wastetracker

import android.Manifest
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.storage.FirebaseStorage
import java.io.ByteArrayOutputStream

@Composable
fun ReportBlackspotScreen() {
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    
    var description by remember { mutableStateOf("") }
    var capturedImage by remember { mutableStateOf<Bitmap?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        capturedImage = bitmap
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) cameraLauncher.launch()
        else Toast.makeText(context, "Camera permission denied", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.report_blackspot),
            style = MaterialTheme.typography.headlineMedium
        )

        capturedImage?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.size(200.dp)
            )
        }

        Button(
            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isSubmitting
        ) {
            Text(stringResource(if (capturedImage == null) R.string.take_photo else R.string.take_photo))
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Describe the waste spot...") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            enabled = !isSubmitting
        )

        if (isSubmitting) {
            CircularProgressIndicator()
        } else {
            Button(
                onClick = {
                    if (capturedImage == null) {
                        Toast.makeText(context, "Please take a photo", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (description.isBlank()) {
                        Toast.makeText(context, "Please add a description", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    
                    isSubmitting = true
                    
                    // 1. Get Location
                    try {
                        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                            val lat = location?.latitude ?: 0.0
                            val lng = location?.longitude ?: 0.0
                            
                            // 2. Upload Image
                            val storageRef = FirebaseStorage.getInstance().getReference("reports/${System.currentTimeMillis()}.jpg")
                            val baos = ByteArrayOutputStream()
                            capturedImage?.compress(Bitmap.CompressFormat.JPEG, 70, baos)
                            
                            storageRef.putBytes(baos.toByteArray())
                                .addOnSuccessListener {
                                    storageRef.downloadUrl.addOnSuccessListener { uri ->
                                        // 3. Save to Database
                                        saveReportToDatabase(uri.toString(), description, lat, lng) { success ->
                                            isSubmitting = false
                                            if (success) {
                                                description = ""
                                                capturedImage = null
                                                Toast.makeText(context, "Report submitted!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Database error", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                                .addOnFailureListener {
                                    isSubmitting = false
                                    Toast.makeText(context, "Upload failed: ${it.message}", Toast.LENGTH_SHORT).show()
                                }
                        }.addOnFailureListener {
                            isSubmitting = false
                            Toast.makeText(context, "Location error", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: SecurityException) {
                        isSubmitting = false
                        Toast.makeText(context, "Location permission missing", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.submit_report))
            }
        }
    }
}

private fun saveReportToDatabase(
    imageUrl: String,
    desc: String,
    lat: Double,
    lng: Double,
    onComplete: (Boolean) -> Unit
) {
    val database = FirebaseDatabase.getInstance().getReference("reports")
    val reportId = database.push().key ?: return
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: "anonymous"
    
    val report = mapOf(
        "id" to reportId,
        "userId" to userId,
        "imageUrl" to imageUrl,
        "description" to desc,
        "lat" to lat,
        "lng" to lng,
        "timestamp" to ServerValue.TIMESTAMP,
        "status" to "Pending"
    )
    
    database.child(reportId).setValue(report)
        .addOnCompleteListener { onComplete(it.isSuccessful) }
}
