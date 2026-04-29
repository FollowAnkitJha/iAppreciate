package com.iappreciate.app.ui

import android.Manifest
import android.content.ContentResolver
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iappreciate.app.data.AuthResponse
import com.iappreciate.app.data.BlockDto
import com.iappreciate.app.data.ContactDto
import com.iappreciate.app.data.ContactSyncItem
import com.iappreciate.app.data.IAppreciateRepository
import com.iappreciate.app.data.TokenHistoryResponse
import com.iappreciate.app.ui.theme.DeepPlum
import com.iappreciate.app.ui.theme.Ember
import com.iappreciate.app.ui.theme.Gold
import com.iappreciate.app.ui.theme.Ink
import com.iappreciate.app.ui.theme.Mist
import com.iappreciate.app.ui.theme.Paper
import com.iappreciate.app.ui.theme.Teal
import kotlinx.coroutines.launch
import retrofit2.HttpException

private enum class Screen(val label: String) {
    Home("Home"),
    Contacts("Contacts"),
    History("History"),
    Blocks("Blocks")
}

@Composable
fun IAppreciateApp(contentResolver: ContentResolver) {
    val repository = remember { IAppreciateRepository() }
    val scope = rememberCoroutineScope()

    var auth by remember { mutableStateOf<AuthResponse?>(null) }
    var screen by remember { mutableStateOf(Screen.Home) }
    var notice by remember { mutableStateOf("Start by creating an account or signing in.") }
    var contacts by remember { mutableStateOf<List<ContactDto>>(emptyList()) }
    var blocks by remember { mutableStateOf<List<BlockDto>>(emptyList()) }
    var history by remember { mutableStateOf(TokenHistoryResponse(emptyList(), emptyList())) }

    fun runApi(progressMessage: String, action: suspend () -> Unit) {
        notice = progressMessage
        scope.launch {
            try {
                action()
            } catch (error: HttpException) {
                notice = readableHttpError(error)
            } catch (error: Exception) {
                notice = error.message ?: "Something went wrong"
            }
        }
    }

    if (auth == null) {
        AuthScreen(
            notice = notice,
            onRegister = { username, email, password, phone ->
                runApi("Creating account...") {
                    val result = repository.register(username, email, password, phone)
                    repository.registerDevDevice(result.devUserId)
                    auth = result
                    notice = "Welcome, ${result.user.username}. You have one token today."
                }
            },
            onLogin = { identifier, password ->
                runApi("Signing in...") {
                    val result = repository.login(identifier, password)
                    repository.registerDevDevice(result.devUserId)
                    auth = result
                    notice = "Welcome back, ${result.user.username}."
                }
            },
            onGoogleToken = { idToken, phone, username ->
                runApi("Checking Google token...") {
                    val result = repository.googleLogin(idToken, phone.ifBlank { null }, username.ifBlank { null })
                    auth = result
                    notice = "Google sign-in completed for ${result.user.username}."
                }
            },
            onMessage = { notice = it }
        )
        return
    }

    val currentAuth = auth ?: return

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Paper) {
                Screen.values().forEach { item ->
                    NavigationBarItem(
                        selected = screen == item,
                        onClick = { screen = item },
                        label = { Text(item.label) },
                        icon = {
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(8.dp)
                                    .clip(CircleShape)
                                    .background(if (screen == item) Ember else Mist)
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Mist)
                .padding(innerPadding)
        ) {
            when (screen) {
                Screen.Home -> HomeScreen(
                    auth = currentAuth,
                    notice = notice,
                    onLogout = {
                        auth = null
                        notice = "Signed out."
                    }
                )
                Screen.Contacts -> ContactsScreen(
                    contacts = contacts,
                    notice = notice,
                    contentResolver = contentResolver,
                    onSync = { phoneContacts ->
                        runApi("Syncing contacts...") {
                            contacts = repository.syncContacts(currentAuth.devUserId, phoneContacts)
                            notice = "Synced ${contacts.size} contacts."
                        }
                    },
                    onLoad = {
                        runApi("Loading contacts...") {
                            contacts = repository.contacts(currentAuth.devUserId)
                            notice = "Loaded contacts."
                        }
                    },
                    onSend = { contact, message ->
                        contact.matchedUser?.let { matchedUser ->
                            runApi("Sending today's token...") {
                                repository.sendToken(currentAuth.devUserId, matchedUser.id, message)
                                notice = "Today's token was sent to ${contact.displayName}."
                                history = repository.history(currentAuth.devUserId)
                            }
                        }
                    },
                    onInvite = { contact ->
                        notice = "Invite ${contact.displayName} to iAppreciate before sending a token."
                    },
                    onBlock = { contact ->
                        contact.matchedUser?.let { matchedUser ->
                            runApi("Blocking ${contact.displayName}...") {
                                repository.blockUser(currentAuth.devUserId, matchedUser.id)
                                notice = "${contact.displayName} is blocked."
                                blocks = repository.blocks(currentAuth.devUserId)
                            }
                        }
                    }
                )
                Screen.History -> HistoryScreen(
                    history = history,
                    onRefresh = {
                        runApi("Refreshing history...") {
                            history = repository.history(currentAuth.devUserId)
                            notice = "History refreshed."
                        }
                    }
                )
                Screen.Blocks -> BlocksScreen(
                    blocks = blocks,
                    onRefresh = {
                        runApi("Refreshing block list...") {
                            blocks = repository.blocks(currentAuth.devUserId)
                            notice = "Block list refreshed."
                        }
                    },
                    onUnblock = { userId ->
                        runApi("Unblocking user...") {
                            repository.unblockUser(currentAuth.devUserId, userId)
                            blocks = repository.blocks(currentAuth.devUserId)
                            notice = "User unblocked."
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthScreen(
    notice: String,
    onRegister: (String, String, String, String) -> Unit,
    onLogin: (String, String) -> Unit,
    onGoogleToken: (String, String, String) -> Unit,
    onMessage: (String) -> Unit
) {
    var registerMode by remember { mutableStateOf(true) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var googleToken by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Paper, Mist)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column {
                Spacer(modifier = Modifier.height(34.dp))
                Text("iAppreciate", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = DeepPlum)
                Text(
                    "One daily token. One person who matters today.",
                    fontSize = 18.sp,
                    color = Ink,
                    modifier = Modifier.padding(top = 10.dp)
                )
                DailyTokenCard(modifier = Modifier.padding(top = 24.dp))
            }

            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(containerColor = Paper),
                shape = RoundedCornerShape(26.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterButton("Register", selected = registerMode) { registerMode = true }
                        FilterButton("Login", selected = !registerMode) { registerMode = false }
                    }
                    StatusBanner(notice)
                    if (registerMode) {
                        OutlinedTextField(username, { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(phone, { phone = it }, label = { Text("Phone number") }, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(email, { email = it }, label = { Text(if (registerMode) "Email" else "Email, username, or phone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        password,
                        { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (registerMode) {
                                when {
                                    username.isBlank() -> onMessage("Username is required.")
                                    phone.isBlank() -> onMessage("Phone number is required.")
                                    email.isBlank() -> onMessage("Email is required.")
                                    password.length < 8 -> onMessage("Password must be at least 8 characters.")
                                    else -> onRegister(username.trim(), email.trim(), password, phone.trim())
                                }
                            } else {
                                when {
                                    email.isBlank() -> onMessage("Email, username, or phone is required.")
                                    password.isBlank() -> onMessage("Password is required.")
                                    else -> onLogin(email.trim(), password)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Ember)
                    ) {
                        Text(if (registerMode) "Create account" else "Sign in")
                    }
                    HorizontalDivider(color = Mist)
                    OutlinedTextField(
                        googleToken,
                        { googleToken = it },
                        label = { Text("Google ID token") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onGoogleToken(googleToken, phone, username) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Continue with Google")
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(auth: AuthResponse, notice: String, onLogout: () -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Today", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = DeepPlum)
            Text("Signed in as ${auth.user.username}", color = Ink)
        }
        item { DailyTokenCard() }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Paper),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Make it count", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text("You can send one appreciation token today. Choose someone whose day deserves to feel seen.")
                    Text(notice, color = Teal)
                }
            }
        }
        item {
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                Text("Sign out")
            }
        }
    }
}

@Composable
private fun ContactsScreen(
    contacts: List<ContactDto>,
    notice: String,
    contentResolver: ContentResolver,
    onSync: (List<ContactSyncItem>) -> Unit,
    onLoad: () -> Unit,
    onSend: (ContactDto, String) -> Unit,
    onInvite: (ContactDto) -> Unit,
    onBlock: (ContactDto) -> Unit
) {
    var selectedContact by remember { mutableStateOf<ContactDto?>(null) }
    var tokenMessage by remember { mutableStateOf("You made today better.") }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            onSync(readPhoneContacts(contentResolver))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Contacts", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = DeepPlum)
            Text(notice, color = Teal, modifier = Modifier.padding(top = 6.dp))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) }) {
                    Text("Sync phone")
                }
                OutlinedButton(onClick = onLoad) {
                    Text("Refresh")
                }
            }
        }
        if (contacts.isEmpty()) {
            item { EmptyState("No synced contacts yet.") }
        } else {
            items(contacts, key = { it.id }) { contact ->
                ContactCard(
                    contact = contact,
                    onSend = { selectedContact = contact },
                    onInvite = { onInvite(contact) },
                    onBlock = { onBlock(contact) }
                )
            }
        }
    }

    selectedContact?.let { contact ->
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Ink.copy(alpha = 0.32f)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Send token to ${contact.displayName}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        OutlinedTextField(
                            tokenMessage,
                            { tokenMessage = it },
                            label = { Text("Message") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { selectedContact = null }) { Text("Cancel") }
                            Button(onClick = {
                                onSend(contact, tokenMessage)
                                selectedContact = null
                            }) { Text("Send") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(history: TokenHistoryResponse, onRefresh: () -> Unit) {
    LaunchedEffect(Unit) { onRefresh() }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("History", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = DeepPlum)
                OutlinedButton(onClick = onRefresh) { Text("Refresh") }
            }
        }
        item { Text("Sent", fontWeight = FontWeight.Bold, fontSize = 20.sp) }
        if (history.sent.isEmpty()) {
            item { EmptyState("No sent tokens yet.") }
        } else {
            items(history.sent, key = { "sent-${it.id}" }) { token ->
                TokenCard("${token.receiver.username}", token.message, token.tokenDate)
            }
        }
        item { Text("Received", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(top = 12.dp)) }
        if (history.received.isEmpty()) {
            item { EmptyState("No received tokens yet.") }
        } else {
            items(history.received, key = { "received-${it.id}" }) { token ->
                TokenCard("${token.sender.username}", token.message, token.tokenDate)
            }
        }
    }
}

@Composable
private fun BlocksScreen(blocks: List<BlockDto>, onRefresh: () -> Unit, onUnblock: (Int) -> Unit) {
    LaunchedEffect(Unit) { onRefresh() }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Blocks", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = DeepPlum)
                OutlinedButton(onClick = onRefresh) { Text("Refresh") }
            }
        }
        if (blocks.isEmpty()) {
            item { EmptyState("No blocked users.") }
        } else {
            items(blocks, key = { it.id }) { block ->
                Card(colors = CardDefaults.cardColors(containerColor = Paper), shape = RoundedCornerShape(20.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(block.blocked.username, fontWeight = FontWeight.Bold)
                            Text(block.blocked.phone, color = Teal, fontSize = 13.sp)
                        }
                        OutlinedButton(onClick = { onUnblock(block.blocked.id) }) {
                            Text("Unblock")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTokenCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DeepPlum),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Daily token", color = Paper, fontSize = 14.sp)
            Text("1 available", color = Gold, fontSize = 38.sp, fontWeight = FontWeight.Bold)
            Text("Resets tomorrow. Send it with intention.", color = Paper.copy(alpha = 0.86f))
        }
    }
}

@Composable
private fun ContactCard(contact: ContactDto, onSend: () -> Unit, onInvite: () -> Unit, onBlock: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Paper), shape = RoundedCornerShape(22.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .width(46.dp)
                        .clip(CircleShape)
                        .background(if (contact.canSendToken) Ember else Teal),
                    contentAlignment = Alignment.Center
                ) {
                    Text(contact.displayName.take(1).uppercase(), color = Paper, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(contact.displayName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(contact.matchedUser?.username ?: "Invite required", color = Teal, fontSize = 13.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (contact.canSendToken) {
                    Button(onClick = onSend) { Text("Send token") }
                    OutlinedButton(onClick = onBlock) { Text("Block") }
                } else {
                    OutlinedButton(onClick = onInvite, modifier = Modifier.fillMaxWidth()) {
                        Text("Invite")
                    }
                }
            }
        }
    }
}

@Composable
private fun TokenCard(person: String, message: String, date: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Paper), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(person, fontWeight = FontWeight.Bold)
            Text(message)
            Text(date, color = Teal, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FilterButton(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = DeepPlum)) {
            Text(label)
        }
    } else {
        OutlinedButton(onClick = onClick) {
            Text(label)
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Paper), shape = RoundedCornerShape(20.dp)) {
        Text(text, modifier = Modifier.padding(18.dp), color = Teal)
    }
}

@Composable
private fun StatusBanner(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Mist), shape = RoundedCornerShape(16.dp)) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            color = Teal,
            fontSize = 14.sp
        )
    }
}

private fun readableHttpError(error: HttpException): String {
    val body = error.response()?.errorBody()?.string().orEmpty()
    return when {
        body.contains("User already exists", ignoreCase = true) -> "This username, email, or phone is already registered."
        body.contains("Invalid credentials", ignoreCase = true) -> "Invalid login details."
        body.contains("Password should have at least 8 characters", ignoreCase = true) -> "Password must be at least 8 characters."
        body.contains("value is not a valid email address", ignoreCase = true) -> "Enter a valid email address."
        error.code() == 422 -> "Please check all fields and try again."
        body.isNotBlank() -> "Request failed: $body"
        else -> "Request failed: ${error.code()}"
    }
}

private fun readPhoneContacts(contentResolver: ContentResolver): List<ContactSyncItem> {
    val contacts = mutableListOf<ContactSyncItem>()
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER
    )

    contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        projection,
        null,
        null,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY
    )?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
        val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
        while (cursor.moveToNext() && contacts.size < 1000) {
            val name = cursor.getString(nameIndex).orEmpty().ifBlank { "Unknown" }
            val phone = cursor.getString(numberIndex).orEmpty()
            if (phone.isNotBlank()) {
                contacts.add(ContactSyncItem(displayName = name, phone = phone))
            }
        }
    }
    return contacts
}
