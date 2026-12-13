package com.baz.tournament

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val BgDark = Color(0xFF0B0E17)
val CardDark = Color(0xFF141A29)
val NeonCyan = Color(0xFF00E5FF)
val NeonRed = Color(0xFFFF3D57)
val GoldAccent = Color(0xFFFFC107)
val TextMuted = Color(0xFF8E9BB0)

data class MatchItem(
    val id: String,
    val title: String,
    val mode: String,
    val map: String,
    val time: String,
    val prizePool: Int,
    val perKill: Int,
    val entryFee: Int,
    val joined: Int,
    val maxSlots: Int,
    val status: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BgDark,
                    surface = CardDark,
                    primary = NeonCyan,
                    secondary = NeonRed
                )
            ) {
                BazTournamentApp()
            }
        }
    }
}

@Composable
fun BazTournamentApp() {
    var navIndex by remember { mutableIntStateOf(0) }
    var walletBalance by remember { mutableIntStateOf(100) }
    var selectedMatch by remember { mutableStateOf<MatchItem?>(null) }

    val sampleMatches = remember {
        mutableStateListOf(
            MatchItem("1", "ERANGEL SOLO SHOWDOWN", "Classic", "Erangel", "Today, 8:00 PM", 1500, 15, 25, 64, 100, "Upcoming"),
            MatchItem("2", "LIVIK SQUAD RUSH", "Classic", "Livik", "Today, 9:30 PM", 2000, 20, 40, 44, 52, "Upcoming"),
            MatchItem("3", "TDM 4v4 CLUTCH CUP", "TDM", "Warehouse", "Live Now", 500, 0, 20, 8, 8, "Ongoing"),
            MatchItem("4", "WOW PARKOUR CHALLENGE", "WOW", "Arabic Map", "Tomorrow, 6:00 PM", 800, 0, 15, 18, 32, "Upcoming"),
            MatchItem("5", "NIGHT SCRIMS #12", "Classic", "Miramar", "Yesterday", 3000, 25, 50, 100, 100, "Completed")
        )
    }

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(containerColor = CardDark, contentColor = Color.White) {
                NavigationBarItem(
                    selected = navIndex == 0,
                    onClick = { navIndex = 0 },
                    icon = { Icon(Icons.Default.SportsEsports, contentDescription = "Play") },
                    label = { Text("Play") }
                )
                NavigationBarItem(
                    selected = navIndex == 1,
                    onClick = { navIndex = 1 },
                    icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Wallet") },
                    label = { Text("Wallet") }
                )
                NavigationBarItem(
                    selected = navIndex == 2,
                    onClick = { navIndex = 2 },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (navIndex) {
                0 -> HomeScreen(
                    walletBalance = walletBalance,
                    matches = sampleMatches,
                    onJoinClick = { selectedMatch = it }
                )
                1 -> WalletScreen(walletBalance)
                2 -> ProfileScreen()
            }
        }
    }

    selectedMatch?.let { match ->
        var ign by remember { mutableStateOf("") }
        var uid by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { selectedMatch = null },
            containerColor = CardDark,
            title = { Text("Join ${match.title}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Entry Fee: ₹${match.entryFee} • Map: ${match.map}", color = NeonCyan, fontSize = 13.sp)
                    OutlinedTextField(
                        value = ign,
                        onValueChange = { ign = it },
                        label = { Text("BGMI In-Game Name (IGN)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = uid,
                        onValueChange = { uid = it },
                        label = { Text("BGMI Character ID (UID)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (ign.isNotBlank() && uid.isNotBlank() && walletBalance >= match.entryFee) {
                            walletBalance -= match.entryFee
                            val idx = sampleMatches.indexOfFirst { it.id == match.id }
                            if (idx != -1 && sampleMatches[idx].joined < sampleMatches[idx].maxSlots) {
                                sampleMatches[idx] = sampleMatches[idx].copy(joined = sampleMatches[idx].joined + 1)
                            }
                            selectedMatch = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRed)
                ) {
                    Text("Confirm Join", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedMatch = null }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}

@Composable
fun HomeScreen(walletBalance: Int, matches: List<MatchItem>, onJoinClick: (MatchItem) -> Unit) {
    var selectedStatus by remember { mutableStateOf("Upcoming") }
    var selectedMode by remember { mutableStateOf("All") }

    val filtered = matches.filter {
        it.status == selectedStatus && (selectedMode == "All" || it.mode == selectedMode)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("WELCOME BACK", color = TextMuted, fontSize = 11.sp, letterSpacing = 1.sp)
                    Text("BAZ TOURNAMENT", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CardDark)
                        .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("₹$walletBalance", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF1A237E), Color(0xFF006064))))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = GoldAccent)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Room ID & Password match start hone se 15 min pehle milega.",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Ongoing", "Upcoming", "Completed").forEach { status ->
                    val active = selectedStatus == status
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) NeonRed else CardDark)
                            .clickable { selectedStatus = status }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            status,
                            color = if (active) Color.White else TextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Classic", "TDM", "WOW")) { mode ->
                    val active = selectedMode == mode
                    FilterChip(
                        selected = active,
                        onClick = { selectedMode = mode },
                        label = { Text(mode, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan,
                            containerColor = CardDark,
                            labelColor = TextMuted
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Text("Is category mein abhi koi match nahi hai.", color = TextMuted)
                }
            }
        } else {
            items(filtered) { match ->
                MatchCard(match = match, onJoinClick = { onJoinClick(match) })
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun MatchCard(match: MatchItem, onJoinClick: () -> Unit) {
    val progress = (match.joined.toFloat() / match.maxSlots.toFloat()).coerceIn(0f, 1f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${match.mode.uppercase()} • ${match.map.uppercase()}",
                color = NeonCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(match.time, color = TextMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(match.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StatBox("PRIZE POOL", "₹${match.prizePool}", GoldAccent)
            StatBox("PER KILL", "₹${match.perKill}", Color.White)
            StatBox("ENTRY FEE", "₹${match.entryFee}", NeonRed)
        }

        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            color = NeonCyan,
            trackColor = BgDark
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${match.joined}/${match.maxSlots} Players Joined", color = TextMuted, fontSize = 12.sp)
            Button(
                onClick = onJoinClick,
                enabled = match.status == "Upcoming" && match.joined < match.maxSlots,
                colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Text(
                    if (match.joined >= match.maxSlots) "FULL" else if (match.status == "Upcoming") "JOIN" else match.status.uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun StatBox(label: String, value: String, color: Color) {
    Column {
        Text(label, color = TextMuted, fontSize = 10.sp)
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun WalletScreen(balance: Int) {
    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("MY WALLET", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Column {
                Text("Available Balance", color = TextMuted, fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                Text("₹$balance.00", color = GoldAccent, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = {}, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)) {
                        Text("Add Money", color = BgDark, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) {
                        Text("Withdraw", color = Color.White)
                    }
                }
            }
        }
        Text("Phase 3 mein yahan UPI QR + UTR deposit aur withdrawal request connect hoga.", color = TextMuted, fontSize = 13.sp)
    }
}

@Composable
fun ProfileScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("PLAYER PROFILE", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BAZ OP", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Phase 2 mein Google Sign-In, Firebase Auth aur Admin Panel unlock add hoga.", color = TextMuted, fontSize = 13.sp)
            }
        }
    }
}
