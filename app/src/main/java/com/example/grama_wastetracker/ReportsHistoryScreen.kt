package com.example.grama_wastetracker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

data class WasteReport(
    val id: String = "",
    val description: String = "",
    val status: String = "Pending",
    val timestamp: Long = 0
)

@Composable
fun ReportsHistoryScreen() {
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val reports = remember { mutableStateListOf<WasteReport>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            val database = FirebaseDatabase.getInstance().getReference("reports")
            val query = database.orderByChild("userId").equalTo(userId)
            
            query.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    reports.clear()
                    snapshot.children.forEach { child ->
                        val report = child.getValue(WasteReport::class.java)
                        if (report != null) {
                            reports.add(report)
                        }
                    }
                    isLoading = false
                }

                override fun onCancelled(error: DatabaseError) {
                    isLoading = false
                }
            })
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("My Reports", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator()
        } else if (reports.isEmpty()) {
            Text("No reports found.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(reports) { report ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(report.description, style = MaterialTheme.typography.bodyLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Status: ${report.status}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    java.text.SimpleDateFormat("dd/MM/yyyy HH:mm")
                                        .format(java.util.Date(report.timestamp)),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
