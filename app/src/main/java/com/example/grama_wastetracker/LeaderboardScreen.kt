package com.example.grama_wastetracker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.firebase.database.*

data class UserScore(
    val userId: String = "",
    val name: String = "Anonymous",
    val score: Int = 0
)

@Composable
fun LeaderboardScreen() {
    val scores = remember { mutableStateListOf<UserScore>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val database = FirebaseDatabase.getInstance().getReference("scores")
        database.orderByChild("score").limitToLast(10).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                scores.clear()
                val list = mutableListOf<UserScore>()
                snapshot.children.forEach { child ->
                    val score = child.getValue(UserScore::class.java)
                    if (score != null) {
                        list.add(score)
                    }
                }
                // Firebase order is ascending, we want descending for leaderboard
                scores.addAll(list.reversed())
                isLoading = false
            }

            override fun onCancelled(error: DatabaseError) {
                isLoading = false
            }
        })
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Leaderboard", style = MaterialTheme.typography.headlineMedium)
        Text("Top Waste Trackers", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(scores) { index, userScore ->
                    LeaderboardItem(rank = index + 1, userScore = userScore)
                }
            }
        }
    }
}

@Composable
fun LeaderboardItem(rank: Int, userScore: UserScore) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (rank == 1) CardDefaults.cardColors(containerColor = Color(0xFFFFD700).copy(alpha = 0.2f)) 
                 else CardDefaults.cardColors()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("#$rank", style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(40.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(userScore.name, style = MaterialTheme.typography.titleMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700))
                Spacer(modifier = Modifier.width(4.dp))
                Text("${userScore.score}", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
