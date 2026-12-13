package com.baz.tournament

import android.os.Bundle
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore

val BgDark = Color(0xFF0B0E17)
val CardDark = Color(0xFF141A29)
val NeonCyan = Color(0xFF00E5FF)
val NeonRed = Color(0xFFFF3D57)
val GoldAccent = Color(0xFFFFC107)
val TextMuted = Color(0xFF8E9BB0)

const val ADMIN_EMAIL = "gorilagaming18@gmail.com"

data class MatchItem(
    val id: String = "",
    val title: String = "",
    val mode: String = "Classic",
    val map: String = "Erangel",
    val time: String = "",
    val prizePool: Int = 0,
    val perKill: Int = 0,
    val entryFee: Int = 0,
    val joined: Int = 0,
    val maxSlots: Int = 100,
    val status: String = "Upcoming",
    val roomId: String = "",
    val roomPass: String = ""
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
                RootApp()
            }
        }
    }
}

@Composable
fun RootApp() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        BazTournamentApp(
            uid = currentUser!!.uid,
            email = currentUser!!.email ?: "",
            onLogout = {
                auth.signOut()
                currentUser = null
            }
        )
    }
}

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val auth = remember { Firebase.auth }
    val db = remember { Firebase.firestore }
    val context = LocalContext.current

    var isLogin by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize().background(BgDark).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardDark)
                .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("BAZ TOURNAMENT", color = NeonCyan, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(if (isLogin) "Login to Play BGMI Scrims" else "Create Player Account", color = TextMuted, fontSize = 13.sp)

            if (!isLogin) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Player Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = email,
                onValueChange = { email = it.trim() },
                label = { Text("Email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (6+ chars)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (email.isBlank() || password.length < 6) {
                        Toast.makeText(context, "Valid email aur 6+ char password daalein", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    loading = true
                    if (isLogin) {
                        auth.signInWithEmailAndPassword(email, password)
                            .addOnSuccessListener { loading = false; onAuthSuccess() }
                            .addOnFailureListener { loading = false; Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                    } else {
                        auth.createUserWithEmailAndPassword(email, password)
                            .addOnSuccessListener { res ->
                                val uid = res.user!!.uid
                                val userData = hashMapOf(
                                    "name" to name.ifBlank { "Player" },
                                    "email" to email,
                                    "wallet" to 100,
                                    "joinedMatches" to listOf<String>()
                                )
                                db.collection("users").document(uid).set(userData)
                                    .addOnSuccessListener { loading = false; onAuthSuccess() }
                                    .addOnFailureListener { loading = false; Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                            }
                            .addOnFailureListener { loading = false; Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (loading) "Please wait..." else if (isLogin) "LOGIN" else "REGISTER", color = Color.White, fontWeight = FontWeight.Bold)
            }

            TextButton(onClick = { isLogin = !isLogin }) {
                Text(
                    if (isLogin) "New player? Register here" else "Already have an account? Login",
                    color = NeonCyan
                )
            }
        }
    }
}

@Composable
fun BazTournamentApp(uid: String, email: String, onLogout: () -> Unit) {
    val db = remember { Firebase.firestore }
    val context = LocalContext.current
    val isAdmin = email.equals(ADMIN_EMAIL, ignoreCase = true)

    var navIndex by remember { mutableIntStateOf(0) }
    var userName by remember { mutableStateOf("Player") }
    var walletBalance by remember { mutableIntStateOf(0) }
    var joinedMatches by remember { mutableStateOf<List<String>>(emptyList()) }
    var matches by remember { mutableStateOf<List<MatchItem>>(emptyList()) }

    var selectedJoinMatch by remember { mutableStateOf<MatchItem?>(null) }
    var selectedRoomMatch by remember { mutableStateOf<MatchItem?>(null) }
    var showCreateMatch by remember { mutableStateOf(false) }

    DisposableEffect(uid) {
        val userReg = db.collection("users").document(uid).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                userName = snap.getString("name") ?: "Player"
                walletBalance = (snap.getLong("wallet") ?: 0L).toInt()
                @Suppress("UNCHECKED_CAST")
                joinedMatches = (snap.get("joinedMatches") as? List<String>) ?: emptyList()
            }
        }
        val matchReg = db.collection("matches").addSnapshotListener { snaps, _ ->
            if (snaps != null) {
                matches = snaps.documents.map { doc ->
                    MatchItem(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        mode = doc.getString("mode") ?: "Classic",
                        map = doc.getString("map") ?: "Erangel",
                        time = doc.getString("time") ?: "",
                        prizePool = (doc.getLong("prizePool") ?: 0L).toInt(),
                        perKill = (doc.getLong("perKill") ?: 0L).toInt(),
                        entryFee = (doc.getLong("entryFee") ?: 0L).toInt(),
                        joined = (doc.getLong("joined") ?: 0L).toInt(),
                        maxSlots = (doc.getLong("maxSlots") ?: 100L).toInt(),
                        status = doc.getString("status") ?: "Upcoming",
                        roomId = doc.getString("roomId") ?: "",
                        roomPass = doc.getString("roomPass") ?: ""
                    )
                }
            }
        }
        onDispose {
            userReg.remove()
            matchReg.remove()
        }
    }

    Scaffold(
        containerColor = BgDark,
        floatingActionButton = {
            if (isAdmin && navIndex == 0) {
                FloatingActionButton(
                    onClick = { showCreateMatch = true },
                    containerColor = NeonCyan,
                    contentColor = BgDark
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Match")
                }
            }
        },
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
                    matches = matches,
                    joinedMatches = joinedMatches,
                    isAdmin = isAdmin,
                    onJoinClick = { selectedJoinMatch = it },
                    onEditRoomClick = { selectedRoomMatch = it }
                )
                1 -> WalletScreen(walletBalance)
                2 -> ProfileScreen(userName, email, isAdmin, joinedMatches.size, onLogout)
            }
        }
    }

    // Join Match Dialog
    selectedJoinMatch?.let { match ->
        var ign by remember { mutableStateOf("") }
        var bgmiUid by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { selectedJoinMatch = null },
            containerColor = CardDark,
            title = { Text("Join ${match.title}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Entry Fee: ₹${match.entryFee} • Wallet: ₹$walletBalance", color = NeonCyan, fontSize = 13.sp)
                    OutlinedTextField(value = ign, onValueChange = { ign = it }, label = { Text("BGMI In-Game Name (IGN)") }, singleLine = true)
                    OutlinedTextField(value = bgmiUid, onValueChange = { bgmiUid = it }, label = { Text("BGMI Character ID (UID)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (ign.isBlank() || bgmiUid.isBlank()) {
                            Toast.makeText(context, "IGN aur UID dono daalein", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (walletBalance < match.entryFee) {
                            Toast.makeText(context, "Insufficient Wallet Balance!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val batch = db.batch()
                        val userRef = db.collection("users").document(uid)
                        val matchRef = db.collection("matches").document(match.id)
                        val playerRef = matchRef.collection("players").document(uid)

                        batch.update(userRef, "wallet", FieldValue.increment(-match.entryFee.toLong()))
                        batch.update(userRef, "joinedMatches", FieldValue.arrayUnion(match.id))
                        batch.update(matchRef, "joined", FieldValue.increment(1))
                        batch.set(playerRef, mapOf("ign" to ign, "bgmiUid" to bgmiUid, "email" to email))

                        batch.commit().addOnSuccessListener {
                            Toast.makeText(context, "Match Joined Successfully!", Toast.LENGTH_SHORT).show()
                            selectedJoinMatch = null
                        }.addOnFailureListener {
                            Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRed)
                ) {
                    Text("Confirm Join", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { selectedJoinMatch = null }) { Text("Cancel", color = TextMuted) } }
        )
    }

    // Admin: Create Match Dialog
    if (showCreateMatch) {
        var title by remember { mutableStateOf("") }
        var mode by remember { mutableStateOf("Classic") }
        var map by remember { mutableStateOf("Erangel") }
        var time by remember { mutableStateOf("Today, 8:00 PM") }
        var prize by remember { mutableStateOf("1000") }
        var perKill by remember { mutableStateOf("10") }
        var fee by remember { mutableStateOf("20") }
        var slots by remember { mutableStateOf("100") }

        AlertDialog(
            onDismissRequest = { showCreateMatch = false },
            containerColor = CardDark,
            title = { Text("Create New Match", color = NeonCyan, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Match Title") }, singleLine = true) }
                    item { OutlinedTextField(value = mode, onValueChange = { mode = it }, label = { Text("Mode (Classic / TDM / WOW)") }, singleLine = true) }
                    item { OutlinedTextField(value = map, onValueChange = { map = it }, label = { Text("Map (Erangel / Livik)") }, singleLine = true) }
                    item { OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Match Time") }, singleLine = true) }
                    item { OutlinedTextField(value = prize, onValueChange = { prize = it }, label = { Text("Prize Pool (₹)") }, singleLine = true) }
                    item { OutlinedTextField(value = perKill, onValueChange = { perKill = it }, label = { Text("Per Kill (₹)") }, singleLine = true) }
                    item { OutlinedTextField(value = fee, onValueChange = { fee = it }, label = { Text("Entry Fee (₹)") }, singleLine = true) }
                    item { OutlinedTextField(value = slots, onValueChange = { slots = it }, label = { Text("Max Slots") }, singleLine = true) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank()) return@Button
                        val data = hashMapOf(
                            "title" to title,
                            "mode" to mode,
                            "map" to map,
                            "time" to time,
                            "prizePool" to (prize.toIntOrNull() ?: 0),
                            "perKill" to (perKill.toIntOrNull() ?: 0),
                            "entryFee" to (fee.toIntOrNull() ?: 0),
                            "joined" to 0,
                            "maxSlots" to (slots.toIntOrNull() ?: 100),
                            "status" to "Upcoming",
                            "roomId" to "",
                            "roomPass" to ""
                        )
                        db.collection("matches").add(data).addOnSuccessListener {
                            Toast.makeText(context, "Match Created!", Toast.LENGTH_SHORT).show()
                            showCreateMatch = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) { Text("Create", color = BgDark, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCreateMatch = false }) { Text("Cancel", color = TextMuted) } }
        )
    }

    // Admin: Set Room ID & Password + Status Dialog
    selectedRoomMatch?.let { match ->
        var rId by remember { mutableStateOf(match.roomId) }
        var rPass by remember { mutableStateOf(match.roomPass) }
        var status by remember { mutableStateOf(match.status) }

        AlertDialog(
            onDismissRequest = { selectedRoomMatch = null },
            containerColor = CardDark,
            title = { Text("Room & Status", color = GoldAccent, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = rId, onValueChange = { rId = it }, label = { Text("Room ID") }, singleLine = true)
                    OutlinedTextField(value = rPass, onValueChange = { rPass = it }, label = { Text("Room Password") }, singleLine = true)
                    OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Status (Upcoming/Ongoing/Completed)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        db.collection("matches").document(match.id)
                            .update(mapOf("roomId" to rId, "roomPass" to rPass, "status" to status))
                            .addOnSuccessListener {
                                Toast.makeText(context, "Room Updated!", Toast.LENGTH_SHORT).show()
                                selectedRoomMatch = null
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) { Text("Save", color = BgDark, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { selectedRoomMatch = null }) { Text("Cancel", color = TextMuted) } }
        )
    }
}

@Composable
fun HomeScreen(
    walletBalance: Int,
    matches: List<MatchItem>,
    joinedMatches: List<String>,
    isAdmin: Boolean,
    onJoinClick: (MatchItem) -> Unit,
    onEditRoomClick: (MatchItem) -> Unit
) {
    var selectedStatus by remember { mutableStateOf("Upcoming") }
    var selectedMode by remember { mutableStateOf("All") }

    val filtered = matches.filter {
        it.status.equals(selectedStatus, ignoreCase = true) && (selectedMode == "All" || it.mode.equals(selectedMode, ignoreCase = true))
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
                    Text(if (isAdmin) "ADMIN MODE ACTIVE" else "WELCOME BACK", color = if (isAdmin) GoldAccent else TextMuted, fontSize = 11.sp, letterSpacing = 1.sp)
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
                        "Room ID & Password match start hone se 15 min pehle joined players ko yahin dikhega.",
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
                        Text(status, color = if (active) Color.White else TextMuted, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Classic", "TDM", "WOW")) { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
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
                    Text(
                        if (isAdmin) "Koi match nahi hai. Niche '+' button se naya match banayein." else "Is category mein abhi koi match nahi hai.",
                        color = TextMuted
                    )
                }
            }
        } else {
            items(filtered) { match ->
                MatchCard(
                    match = match,
                    isJoined = joinedMatches.contains(match.id),
                    isAdmin = isAdmin,
                    onJoinClick = { onJoinClick(match) },
                    onEditRoomClick = { onEditRoomClick(match) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
fun MatchCard(
    match: MatchItem,
    isJoined: Boolean,
    isAdmin: Boolean,
    onJoinClick: () -> Unit,
    onEditRoomClick: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val progress = if (match.maxSlots > 0) (match.joined.toFloat() / match.maxSlots.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .border(1.dp, if (isJoined) NeonCyan.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${match.mode.uppercase()} • ${match.map.uppercase()}", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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

        // Protected Room ID & Password Box (Sirf Joined Players ya Admin ke liye)
        if (isJoined || isAdmin) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgDark)
                    .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ROOM ID & PASSWORD", color = GoldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (match.roomId.isNotBlank()) "ID: ${match.roomId}  |  Pass: ${match.roomPass}" else "Waiting for Admin to publish...",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (match.roomId.isNotBlank()) {
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString("Room ID: ${match.roomId}\nPass: ${match.roomPass}"))
                        Toast.makeText(context, "Room ID & Pass Copied!", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = NeonCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isAdmin) {
                    OutlinedButton(
                        onClick = onEditRoomClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.VpnKey, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Room", color = GoldAccent, fontSize = 12.sp)
                    }
                }
                Button(
                    onClick = onJoinClick,
                    enabled = !isJoined && match.status.equals("Upcoming", true) && match.joined < match.maxSlots,
                    colors = ButtonDefaults.buttonColors(containerColor = if (isJoined) Color(0xFF1B5E20) else NeonRed),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text(
                        when {
                            isJoined -> "JOINED"
                            match.joined >= match.maxSlots -> "FULL"
                            match.status.equals("Upcoming", true) -> "JOIN"
                            else -> match.status.uppercase()
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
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
fun ProfileScreen(name: String, email: String, isAdmin: Boolean, matchesCount: Int, onLogout: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("PLAYER PROFILE", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(email, color = TextMuted, fontSize = 13.sp)
                if (isAdmin) {
                    Text("ROLE: ADMIN", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 6.dp))
                Text("Total Matches Joined: $matchesCount", color = NeonCyan, fontWeight = FontWeight.SemiBold)
            }
        }
        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Logout, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Logout", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
