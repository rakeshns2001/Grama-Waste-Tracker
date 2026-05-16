package com.example.grama_wastetracker

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.maps.android.compose.*
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.CameraPosition
import com.google.firebase.database.*

@Composable
fun LiveMapScreen(onAlertClick: () -> Unit) {
    var tractorLocation by remember { mutableStateOf(LatLng(12.9716, 77.5946)) }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(tractorLocation, 15f)
    }

    // Listen for live tractor movement from Firebase
    LaunchedEffect(Unit) {
        val database = FirebaseDatabase.getInstance().getReference("tractor_location")
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lat = snapshot.child("lat").getValue(Double::class.java) ?: 12.9716
                val lng = snapshot.child("lng").getValue(Double::class.java) ?: 77.5946
                tractorLocation = LatLng(lat, lng)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {
            Marker(
                state = MarkerState(position = tractorLocation),
                title = "Live Tractor",
                snippet = "Collection in progress"
            )
        }
        
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                )
            ) {
                Text(
                    text = "Tractor is Live",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Button(onClick = onAlertClick) {
                Text("Simulate Arrival Alert")
            }
        }
    }
}
