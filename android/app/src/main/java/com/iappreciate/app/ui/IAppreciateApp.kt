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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iappreciate.app.data.AuthResponse
import com.iappreciate.app.data.BlockDto
import com.iappreciate.app.data.ContactDto
import com.iappreciate.app.data.ContactSyncItem
import com.iappreciate.app.data.IAppreciateRepository
import com.iappreciate.app.data.TokenHistoryResponse
import kotlinx.coroutines.launch
import retrofit2.HttpException

private enum class Screen(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Contacts("Contacts", Icons.Rounded.Contacts),
    History("History", Icons.Rounded.History),
    Blocks("Blocks", Icons.Rounded.Block)
}

private enum class NoticeTone {
    Info,
    Success,
    Error,
    Loading
}

private data class AppNotice(
    val message: String,
    val tone: NoticeTone = NoticeTone.Info
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IAppreciateApp(contentResolver: ContentResolver) {
    val repository = remember { IAppreciateRepository() }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var auth by remember { mutableStateOf<AuthResponse?>(null) }
    var screen by remember { mutableStateOf(Screen.Home) }
    var notice by remember { mutableStateOf(AppNotice("Start by creating an account or signing in.")) }
    var isBusy by remember { mutableStateOf(false) }
    var contacts by remember { mutableStateOf<List<ContactDto>>(emptyList()) }
    var blocks by remember { mutableStateOf<List<BlockDto>>(emptyList()) }
    var history by remember { mutableStateOf(TokenHistoryResponse(emptyList(), emptyList())) }

    fun setNotice(message: String, tone: NoticeTone = NoticeTone.Info) {
        notice = AppNotice(message, tone)
    }

    fun runApi(progressMessage: String, action: suspend () -> Unit) {
        setNotice(progressMessage, NoticeTone.Loading)
        scope.launch {
            isBusy = true
            try {
                action()
            } catch (error: HttpException) {
                val message = readableHttpError(error)
                setNotice(message, NoticeTone.Error)
                snackbarHostState.showSnackbar(message)
            } catch (error: Exception) {
                val message = error.message ?: "Something went wrong"
                setNotice(message, NoticeTone.Error)
                snackbarHostState.showSnackbar(message)
            } finally {
                isBusy = false
            }
        }
    }

    if (auth == null) {
        AuthScreen(
            notice = notice,
            isBusy = isBusy,
            onRegister = { username, email, password, phone ->
                runApi("Creating account...") {
                    val result = repository.register(username, email, password, phone)
                    repository.registerDevDevice(result.devUserId)
                    auth = result
                    setNotice("Welcome, ${result.user.username}. You have one token today.", NoticeTone.Success)
                }
            },
            onLogin = { identifier, password ->
                runApi("Signing in...") {
                    val result = repository.login(identifier, password)
                    repository.registerDevDevice(result.devUserId)
                    auth = result
                    setNotice("Welcome back, ${result.user.username}.", NoticeTone.Success)
                }
            },
            onGoogleToken = { idToken, phone, username ->
                runApi("Checking Google token...") {
                    val result = repository.googleLogin(idToken, phone.ifBlank { null }, username.ifBlank { null })
                    auth = result
                    setNotice("Google sign-in completed for ${result.user.username}.", NoticeTone.Success)
                }
            },
            onMessage = { message, tone -> setNotice(message, tone) }
        )
        return
    }

    val currentAuth = auth ?: return

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (screen == Screen.Home) "iAppreciate" else screen.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Screen.entries.forEach { item ->
                    NavigationBarItem(
                        selected = screen == item,
                        onClick = { screen = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            when (screen) {
                Screen.Home -> HomeScreen(
                    auth = currentAuth,
                    notice = notice,
                    onLogout = {
                        auth = null
                        setNotice("Signed out.", NoticeTone.Info)
                    }
                )

                Screen.Contacts -> ContactsScreen(
                    contacts = contacts,
                    notice = notice,
                    contentResolver = contentResolver,
                    onSync = { phoneContacts ->
                        runApi("Syncing contacts...") {
                            contacts = repository.syncContacts(currentAuth.devUserId, phoneContacts)
                            setNotice("Synced ${contacts.size} contacts.", NoticeTone.Success)
                        }
                    },
                    onLoad = {
                        runApi("Loading contacts...") {
                            contacts = repository.contacts(currentAuth.devUserId)
                            setNotice("Loaded contacts.", NoticeTone.Success)
                        }
                    },
                    onSend = { contact, message ->
                        contact.matchedUser?.let { matchedUser ->
                            runApi("Sending today's token...") {
                                repository.sendToken(currentAuth.devUserId, matchedUser.id, message)
                                setNotice("Today's token was sent to ${contact.displayName}.", NoticeTone.Success)
                                history = repository.history(currentAuth.devUserId)
                            }
                        }
                    },
                    onInvite = { contact ->
                        setNotice("Invite ${contact.displayName} to iAppreciate before sending a token.")
                    },
                    onBlock = { contact ->
                        contact.matchedUser?.let { matchedUser ->
                            runApi("Blocking ${contact.displayName}...") {
                                repository.blockUser(currentAuth.devUserId, matchedUser.id)
                                setNotice("${contact.displayName} is blocked.", NoticeTone.Success)
                                blocks = repository.blocks(currentAuth.devUserId)
                            }
                        }
                    },
                    onMessage = { message, tone -> setNotice(message, tone) }
                )

                Screen.History -> HistoryScreen(
                    history = history,
                    isLoading = isBusy,
                    onRefresh = {
                        runApi("Refreshing history...") {
                            history = repository.history(currentAuth.devUserId)
                            setNotice("History refreshed.", NoticeTone.Success)
                        }
                    }
                )

                Screen.Blocks -> BlocksScreen(
                    blocks = blocks,
                    isLoading = isBusy,
                    onRefresh = {
                        runApi("Refreshing block list...") {
                            blocks = repository.blocks(currentAuth.devUserId)
                            setNotice("Block list refreshed.", NoticeTone.Success)
                        }
                    },
                    onUnblock = { userId ->
                        runApi("Unblocking user...") {
                            repository.unblockUser(currentAuth.devUserId, userId)
                            blocks = repository.blocks(currentAuth.devUserId)
                            setNotice("User unblocked.", NoticeTone.Success)
                        }
                    }
                )
            }

            if (isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun AuthScreen(
    notice: AppNotice,
    isBusy: Boolean,
    onRegister: (String, String, String, String) -> Unit,
    onLogin: (String, String) -> Unit,
    onGoogleToken: (String, String, String) -> Unit,
    onMessage: (String, NoticeTone) -> Unit
) {
    var registerMode by remember { mutableStateOf(true) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var googleToken by remember { mutableStateOf("") }
    val density = LocalDensity.current
    val isKeyboardVisible = WindowInsets.ime.getBottom(density) > 0

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!isKeyboardVisible) {
                AuthHero()
            }

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ModeToggle(
                        registerMode = registerMode,
                        onRegister = { registerMode = true },
                        onLogin = { registerMode = false }
                    )
                    if (!isKeyboardVisible || notice.tone != NoticeTone.Info) {
                        StatusBanner(notice)
                    }

                    if (registerMode) {
                        AppTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = "Username",
                            icon = Icons.Rounded.Person
                        )
                        AppTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = "Phone number",
                            icon = Icons.Rounded.Phone,
                            keyboardType = KeyboardType.Phone
                        )
                    }

                    AppTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = if (registerMode) "Email" else "Email, username, or phone",
                        icon = Icons.Rounded.Mail,
                        keyboardType = KeyboardType.Email
                    )
                    AppTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Password",
                        icon = Icons.Rounded.Lock,
                        isPassword = true,
                        keyboardType = KeyboardType.Password
                    )

                    Button(
                        enabled = !isBusy,
                        onClick = {
                            if (registerMode) {
                                when {
                                    username.isBlank() -> onMessage("Username is required.", NoticeTone.Error)
                                    phone.isBlank() -> onMessage("Phone number is required.", NoticeTone.Error)
                                    email.isBlank() -> onMessage("Email is required.", NoticeTone.Error)
                                    password.length < 8 -> onMessage("Password must be at least 8 characters.", NoticeTone.Error)
                                    else -> onRegister(username.trim(), email.trim(), password, phone.trim())
                                }
                            } else {
                                when {
                                    email.isBlank() -> onMessage("Email, username, or phone is required.", NoticeTone.Error)
                                    password.isBlank() -> onMessage("Password is required.", NoticeTone.Error)
                                    else -> onLogin(email.trim(), password)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Icon(
                            imageVector = if (registerMode) Icons.Rounded.PersonAdd else Icons.Rounded.CheckCircle,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (registerMode) "Create account" else "Sign in")
                    }

                    if (!isKeyboardVisible) {
                        HorizontalDivider()

                        Text(
                            text = "Google sign-in",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Paste a Google ID token after Firebase/Google client configuration is ready.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AppTextField(
                            value = googleToken,
                            onValueChange = { googleToken = it },
                            label = "Google ID token",
                            icon = Icons.Rounded.Person
                        )
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = { onGoogleToken(googleToken, phone, username) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Continue with Google")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(auth: AuthResponse, notice: AppNotice, onLogout: () -> Unit) {
    ScreenList {
        item {
            Text(
                text = "Hi, ${auth.user.username}",
                style = MaterialTheme.typography.displaySmall
            )
            Text(
                text = "Choose one person who should feel appreciated today.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        item { DailyTokenCard() }
        item { StatusBanner(notice) }
        item {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Make it count", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "You get one appreciation token per day. Send it only when someone truly matters in that moment.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AssistChip(
                        onClick = {},
                        label = { Text("Daily limit active") },
                        leadingIcon = { Icon(Icons.Rounded.Security, contentDescription = null) }
                    )
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign out")
            }
        }
    }
}

@Composable
private fun ContactsScreen(
    contacts: List<ContactDto>,
    notice: AppNotice,
    contentResolver: ContentResolver,
    onSync: (List<ContactSyncItem>) -> Unit,
    onLoad: () -> Unit,
    onSend: (ContactDto, String) -> Unit,
    onInvite: (ContactDto) -> Unit,
    onBlock: (ContactDto) -> Unit,
    onMessage: (String, NoticeTone) -> Unit
) {
    var selectedContact by remember { mutableStateOf<ContactDto?>(null) }
    var tokenMessage by remember { mutableStateOf("You made today better.") }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            onSync(readPhoneContacts(contentResolver))
        } else {
            onMessage("Contacts permission was not granted.", NoticeTone.Error)
        }
    }

    ScreenList {
        item { StatusBanner(notice) }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sync")
                }
                OutlinedButton(
                    onClick = onLoad,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Refresh")
                }
            }
        }
        if (contacts.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Contacts,
                    title = "No contacts yet",
                    body = "Sync your phone contacts to find friends who already use iAppreciate."
                )
            }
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
        AlertDialog(
            onDismissRequest = { selectedContact = null },
            icon = { Icon(Icons.Rounded.Favorite, contentDescription = null) },
            title = { Text("Send token to ${contact.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "This will use today's one appreciation token.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AppTextField(
                        value = tokenMessage,
                        onValueChange = { tokenMessage = it },
                        label = "Message",
                        icon = Icons.AutoMirrored.Rounded.Send
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSend(contact, tokenMessage)
                    selectedContact = null
                }) {
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedContact = null }) {
                    Text("Cancel")
                }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }
}

@Composable
private fun HistoryScreen(
    history: TokenHistoryResponse,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    LaunchedEffect(Unit) { onRefresh() }
    ScreenList {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Your appreciation trail", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onRefresh, enabled = !isLoading) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh history")
                }
            }
        }
        item { SectionTitle("Sent") }
        if (history.sent.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.AutoMirrored.Rounded.Send,
                    title = "No sent tokens",
                    body = "Your sent appreciation tokens will appear here."
                )
            }
        } else {
            items(history.sent, key = { "sent-${it.id}" }) { token ->
                TokenCard(person = token.receiver.username, message = token.message, date = token.tokenDate)
            }
        }
        item { SectionTitle("Received") }
        if (history.received.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Favorite,
                    title = "No received tokens",
                    body = "When someone appreciates you, their token will appear here."
                )
            }
        } else {
            items(history.received, key = { "received-${it.id}" }) { token ->
                TokenCard(person = token.sender.username, message = token.message, date = token.tokenDate)
            }
        }
    }
}

@Composable
private fun BlocksScreen(
    blocks: List<BlockDto>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onUnblock: (Int) -> Unit
) {
    LaunchedEffect(Unit) { onRefresh() }
    ScreenList {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Blocked users", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onRefresh, enabled = !isLoading) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh blocks")
                }
            }
        }
        if (blocks.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Block,
                    title = "No blocked users",
                    body = "People you block will be listed here with a simple unblock action."
                )
            }
        } else {
            items(blocks, key = { it.id }) { block ->
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Avatar(name = block.blocked.username, containerColor = MaterialTheme.colorScheme.errorContainer)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(block.blocked.username, style = MaterialTheme.typography.titleMedium)
                            Text(
                                block.blocked.phone,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
private fun AuthHero() {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("iAppreciate", style = MaterialTheme.typography.displaySmall)
                Text(
                    "One daily token. One person who matters today.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            DailyTokenCard()
        }
    }
}

@Composable
private fun DailyTokenCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Daily token", style = MaterialTheme.typography.labelLarge)
                Text("1 available", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Resets tomorrow. Send it with intention.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ContactCard(
    contact: ContactDto,
    onSend: () -> Unit,
    onInvite: () -> Unit,
    onBlock: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Avatar(name = contact.displayName)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                ) {
                    Text(
                        contact.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        contact.matchedUser?.username ?: "Not on iAppreciate yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (contact.canSendToken) {
                    Column(
                        modifier = Modifier.width(124.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = onSend,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Send", maxLines = 1, softWrap = false)
                        }
                        TextButton(onClick = onBlock) {
                            Text("Block", maxLines = 1, softWrap = false)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onInvite,
                        modifier = Modifier
                            .width(124.dp)
                            .heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Invite", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun TokenCard(person: String, message: String, date: String) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(name = person, containerColor = MaterialTheme.colorScheme.secondaryContainer)
                Column(modifier = Modifier.weight(1f)) {
                    Text(person, style = MaterialTheme.typography.titleMedium)
                    Text(date, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(message, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ModeToggle(registerMode: Boolean, onRegister: () -> Unit, onLogin: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        FilterChip(
            selected = registerMode,
            onClick = onRegister,
            label = { Text("Register") },
            leadingIcon = if (registerMode) {
                { Icon(Icons.Rounded.PersonAdd, contentDescription = null) }
            } else {
                null
            },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
        )
        FilterChip(
            selected = !registerMode,
            onClick = onLogin,
            label = { Text("Login") },
            leadingIcon = if (!registerMode) {
                { Icon(Icons.Rounded.CheckCircle, contentDescription = null) }
            } else {
                null
            },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
        )
    }
}

@Composable
private fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        singleLine = !label.equals("Message", ignoreCase = true),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun StatusBanner(notice: AppNotice) {
    val colors = MaterialTheme.colorScheme
    val container: Color
    val content: Color
    val icon: ImageVector
    when (notice.tone) {
        NoticeTone.Success -> {
            container = colors.secondaryContainer
            content = colors.onSecondaryContainer
            icon = Icons.Rounded.CheckCircle
        }
        NoticeTone.Error -> {
            container = colors.errorContainer
            content = colors.onErrorContainer
            icon = Icons.Rounded.ErrorOutline
        }
        NoticeTone.Loading -> {
            container = colors.tertiaryContainer
            content = colors.onTertiaryContainer
            icon = Icons.Rounded.Sync
        }
        NoticeTone.Info -> {
            container = colors.surfaceVariant
            content = colors.onSurfaceVariant
            icon = Icons.Rounded.Info
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = container),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = content)
            Text(
                text = notice.message,
                color = content,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (notice.tone == NoticeTone.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = content
                )
            }
        }
    }
}

@Composable
private fun EmptyState(icon: ImageVector, title: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Avatar(
    name: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    Surface(
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        color = containerColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = name.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun ScreenList(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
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
