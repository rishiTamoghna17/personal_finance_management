package com.tamoghna.myfinance

import android.os.Bundle
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.os.Build
import android.os.CancellationSignal
import android.hardware.biometrics.BiometricPrompt
import androidx.compose.material3.OutlinedButton
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.glass.GlassStyle

import kotlinx.coroutines.launch
import org.json.JSONObject
import java.math.BigDecimal
import java.net.SocketTimeoutException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import java.time.ZoneId
import java.util.UUID
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

private val LedgerGreen = Color(0xFF176B4D)
private val LedgerGreenDark = Color(0xFF104B38)
private val AccentOrange = Color(0xFFE87722)

private enum class AppTab(val title: String, val glyph: String) {
    Home("Home", "⌂"), Transactions("Activity", "↕"), Goals("Plans", "◎"), Chat("Ask", "✦"), Review("Review", "☷")
}

private enum class ActivityView { Transactions, Insights }

class MainActivity : ComponentActivity() {
    private var unlocked by mutableStateOf(false)
    private var biometricMessage by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val credentials = BridgeCredentials(this)
        setContent {
            val darkMode = isSystemInDarkTheme()
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !darkMode
                controller.isAppearanceLightNavigationBars = !darkMode
                window.statusBarColor = if (darkMode) Color(0xFF090E1B).toArgb() else Color(0xFFEDF3FF).toArgb()
                window.navigationBarColor = if (darkMode) Color(0xFF090E1B).toArgb() else Color(0xFFEDF3FF).toArgb()
            }
            MaterialTheme(
                colorScheme = if (darkMode) darkColorScheme(
                    primary = Color(0xFFB5C3FF),
                    onPrimary = Color(0xFF101B3B),
                    secondary = Color(0xFF72E4D2),
                    onSecondary = Color(0xFF062B28),
                    tertiary = Color(0xFFD0A0FF),
                    background = Color(0xFF090E1B),
                    surface = Color(0xFF151E32),
                    onSurface = Color(0xFFF4F6FF),
                    surfaceVariant = Color(0xFF202C45),
                    onSurfaceVariant = Color(0xFFB5C0D8),
                    primaryContainer = Color(0xFF293B70),
                    onPrimaryContainer = Color(0xFFE2E8FF),
                    secondaryContainer = Color(0xFF153A3B),
                    onSecondaryContainer = Color(0xFFB5FFF2),
                    error = Color(0xFFFF91AB),
                    errorContainer = Color(0xFF512332),
                    onErrorContainer = Color(0xFFFFD8E1),
                    tertiaryContainer = Color(0xFF3A2855),
                    onTertiaryContainer = Color(0xFFF0DFFF),
                ) else lightColorScheme(
                    primary = Color(0xFF456BDA),
                    onPrimary = Color.White,
                    secondary = Color(0xFF168E88),
                    tertiary = Color(0xFF9367DF),
                    background = Color(0xFFEDF3FF),
                    surface = Color(0xFFF8FAFF),
                    onSurface = Color(0xFF15233B),
                    surfaceVariant = Color(0xE8E6EDFF),
                    onSurfaceVariant = Color(0xFF5F6F8D),
                    primaryContainer = Color(0xFFDCE7FF),
                    onPrimaryContainer = Color(0xFF244AA8),
                    secondaryContainer = Color(0xFFD7F5EF),
                    onSecondaryContainer = Color(0xFF075B56),
                    error = Color(0xFFBB345F),
                    errorContainer = Color(0xFFFFE1EA),
                    onErrorContainer = Color(0xFF8E2349),
                    tertiaryContainer = Color(0xFFECE1FF),
                    onTertiaryContainer = Color(0xFF5C329D),
                ),
            ) {
                if (unlocked) FinanceApp(credentials) else UnlockScreen(message = biometricMessage, onUnlock = ::requestBiometricUnlock)
            }
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations && unlocked) unlocked = false
        super.onStop()
    }

    private fun requestBiometricUnlock() {
        biometricMessage = ""
        try {
            val prompt = BiometricPrompt.Builder(this)
                .setTitle("Unlock My Finance")
                .setSubtitle("Authenticate to view your private finance data")
                .setNegativeButton("Cancel", mainExecutor, DialogInterface.OnClickListener { _, _ -> })
                .build()
            prompt.authenticate(CancellationSignal(), mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlocked = true
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    biometricMessage = "Unlock was not completed. Check that a fingerprint or face is set up, then try again."
                }
            })
        } catch (_: Exception) {
            biometricMessage = "Biometric unlock is unavailable. Set up a fingerprint or face in Android Settings."
        }
    }

    companion object {
        const val EXTRA_NOTIFICATION_ROUTE = "notification_route"
        const val EXTRA_NOTIFICATION_REVIEW_ID = "review_id"
    }
}

@Composable
private fun UnlockScreen(message: String, onUnlock: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("MY FINANCE", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("Unlock to view your finance data", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(18.dp))
        Button(onClick = onUnlock) { Text("Unlock with biometrics") }
        if (message.isNotBlank()) Text(message, modifier = Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.error)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FinanceApp(credentials: BridgeCredentials) {
    val darkMode = isSystemInDarkTheme()
    val hazeState = rememberHazeState()
    val dockGlassStyle = remember(darkMode) {
        GlassStyle.regular.then {
            shape(RoundedCornerShape(30.dp))
            tint(if (darkMode) Color(0xFF26375C).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.22f))
            specularIntensity(0.62f)
            lightPosition(Alignment.TopStart)
        }
    }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val api = remember(credentials) { BridgeApi(credentials) }
    val scope = rememberCoroutineScope()
    val activity = context as? ComponentActivity
    var tab by remember {
        mutableStateOf(if (activity?.intent?.getStringExtra(MainActivity.EXTRA_NOTIFICATION_ROUTE) == "review" ||
            activity?.intent?.action == "com.tamoghna.myfinance.OPEN_REVIEW") AppTab.Review else AppTab.Home)
    }
    val notificationReviewId = remember {
        activity?.intent?.let { intent ->
            intent.getIntExtra(MainActivity.EXTRA_NOTIFICATION_REVIEW_ID,
                intent.getStringExtra("review_id")?.toIntOrNull() ?: -1).takeIf { it > 0 }
        }
    }
    var dashboard by remember { mutableStateOf<DashboardData?>(null) }
    var transactionPage by remember { mutableStateOf<TransactionsPage?>(null) }
    var insightsData by remember { mutableStateOf<InsightsData?>(null) }
    var activityView by remember { mutableStateOf(ActivityView.Transactions) }
    var insightsPeriodMonths by remember { mutableStateOf(6) }
    var goalsData by remember { mutableStateOf<GoalsData?>(null) }
    val reviews = remember { mutableStateListOf<ReviewMessage>() }
    val reviewCardAccounts = remember { mutableStateListOf<AccountBalance>() }
    val feedbackHistory = remember { mutableStateListOf<ReviewMessage>() }
    val categoryQuestions = remember { mutableStateListOf<CategoryQuestion>() }
    val chat = remember { mutableStateListOf<Pair<String, String>>() }
    var server by remember { mutableStateOf(credentials.serverUrl()) }
    var tokenInput by remember { mutableStateOf("") }
    var hmacInput by remember { mutableStateOf("") }
    var messageInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(!credentials.hasToken()) }
    var showNotifications by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var connectionMessage by remember { mutableStateOf("") }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted || Build.VERSION.SDK_INT < 33) {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                scope.launch { runCatching { api.registerPushToken(token) } }
            }
        }
    }
    val smsPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        connectionMessage = if (granted) "SMS permission enabled. New matching bank messages will be filtered on this phone before upload." else "SMS permission was not granted; the existing forwarder continues to work."
    }

    fun enableNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                scope.launch { runCatching { api.registerPushToken(token) } }
            }
        }
    }

    fun runRequest(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        errorMessage = ""
        scope.launch {
            try {
                action()
            } catch (error: Exception) {
                errorMessage = if (error is SocketTimeoutException) {
                    "The server timed out. Check that Tailscale is connected, then pull down to refresh."
                } else {
                    error.message ?: "The request failed. Check the server connection and try again."
                }
            } finally {
                busy = false
            }
        }
    }

    fun loadHome() = runRequest { dashboard = api.dashboard() }
    fun loadTransactions(page: Int = 1) = runRequest {
        transactionPage = api.transactions(LocalDate.now().minusDays(90), LocalDate.now(), page, 50)
    }
    fun loadInsights(months: Int = insightsPeriodMonths) = runRequest {
        insightsPeriodMonths = months
        val start = LocalDate.now().withDayOfMonth(1).minusMonths((months - 1).toLong())
        insightsData = api.insights(start, LocalDate.now())
    }
    fun loadGoals() = runRequest { goalsData = api.goals() }
    fun loadReviews() = runRequest {
        val fresh = api.reviews()
        val categories = api.categoryQuestions()
        val cards = runCatching { api.creditCardAccounts() }.getOrDefault(emptyList())
        reviews.clear()
        reviews.addAll(fresh)
        reviewCardAccounts.clear()
        reviewCardAccounts.addAll(cards)
        categoryQuestions.clear()
        categoryQuestions.addAll(categories)
    }

    fun refreshCurrentTab() {
        when (tab) {
            AppTab.Home -> loadHome()
            AppTab.Transactions -> if (activityView == ActivityView.Insights) loadInsights() else loadTransactions()
            AppTab.Goals -> loadGoals()
            AppTab.Review -> loadReviews()
            AppTab.Chat -> Unit // Chat history is local to this app session.
        }
    }

    fun select(next: AppTab) {
        tab = next
        when (next) {
            AppTab.Home -> if (dashboard == null && credentials.hasToken()) loadHome()
            AppTab.Transactions -> if (credentials.hasToken()) {
                if (activityView == ActivityView.Insights && insightsData == null) loadInsights()
                else if (activityView == ActivityView.Transactions && transactionPage == null) loadTransactions()
            }
            AppTab.Goals -> if (goalsData == null && credentials.hasToken()) loadGoals()
            AppTab.Review -> if (credentials.hasToken()) loadReviews()
            AppTab.Chat -> Unit
        }
    }

    LaunchedEffect(Unit) {
        if (credentials.hasToken()) {
            if (tab == AppTab.Review) loadReviews() else loadHome()
            if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                    scope.launch { runCatching { api.registerPushToken(token) } }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    .hazeGlass(input = HazeInput.Backdrop(hazeState), style = dockGlassStyle)
                    .clip(RoundedCornerShape(30.dp))
                    .border(glassBorder(), RoundedCornerShape(30.dp)),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (darkMode) 0.96f else 0.90f),
            ) {
                AppTab.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = tab == destination,
                        onClick = { select(destination) },
                        icon = { Text(destination.glyph, style = MaterialTheme.typography.titleLarge) },
                        label = { Text(destination.title) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.matchParentSize().background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.primary.copy(alpha = if (darkMode) 0.09f else 0.12f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = if (darkMode) 0.06f else 0.09f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = if (darkMode) 0.04f else 0.08f),
                            MaterialTheme.colorScheme.background,
                        )
                    )
                ).hazeSource(hazeState)
            )
            Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 15.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("MY FINANCE · v${BuildConfig.VERSION_NAME} · b${BuildConfig.VERSION_CODE}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                    Text(tab.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                if (tab == AppTab.Home) {
                    val hasNotifications = dashboard?.let { it.alerts.isNotEmpty() || it.reviewCount > 0 } == true
                    Box {
                        IconButton(onClick = { showNotifications = true }) {
                            Icon(painterResource(R.drawable.ic_bell), contentDescription = "Notifications", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (hasNotifications) {
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(top = 7.dp, end = 7.dp).size(9.dp)
                                    .background(MaterialTheme.colorScheme.error, CircleShape)
                            )
                        }
                    }
                }
                TextButton(onClick = { uriHandler.openUri("https://finance.tail1cee0a.ts.net:8444/") }) {
                    Text("Firefly")
                }
                TextButton(onClick = { showSettings = !showSettings }) { Text(if (showSettings) "Close" else "⚙ Setup") }
            }

            if (showNotifications) {
                ModalBottomSheet(onDismissRequest = { showNotifications = false }) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Notifications", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        val alerts = dashboard?.alerts.orEmpty()
                        val reviewCount = dashboard?.reviewCount ?: 0
                        if (alerts.isEmpty() && reviewCount == 0) {
                            EmptyCard("All caught up", "There are no active alerts or open review items.")
                        } else {
                            if (reviewCount > 0) {
                                Text("$reviewCount open review items", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            alerts.forEach { alert -> AlertCard(alert) { link -> uriHandler.openUri(link) } }
                        }
                        OutlinedButton(
                            onClick = { showNotifications = false; select(AppTab.Review) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Open review inbox") }
                    }
                }
            }

            if (showSettings) {
                ConnectionCard(
                    server = server,
                    token = tokenInput,
                    hmacSecret = hmacInput,
                    saved = credentials.hasToken(),
                    smsSecretSaved = credentials.hasSmsHmacSecret(),
                    smsPermissionGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED,
                    busy = busy,
                    onServer = { server = it },
                    onToken = { tokenInput = it },
                    onHmacSecret = { hmacInput = it },
                    onSave = {
                        val cleaned = server.trim().trimEnd('/')
                        when {
                            !cleaned.startsWith("https://") -> errorMessage = "Use the private HTTPS address beginning with https://"
                            tokenInput.isBlank() && !credentials.hasToken() -> errorMessage = "Paste the bridge API token first"
                            else -> {
                                credentials.setServerUrl(cleaned)
                                if (tokenInput.isNotBlank()) credentials.saveToken(tokenInput.trim())
                                if (hmacInput.isNotBlank()) credentials.saveSmsHmacSecret(hmacInput.trim())
                                if (runCatching { SmsOutbox(context).pendingCount() }.getOrDefault(0) > 0) SmsUploadScheduler.enqueue(context)
                                tokenInput = ""
                                hmacInput = ""
                                showSettings = false
                                connectionMessage = "Connection details saved securely on this phone."
                                loadHome()
                            }
                        }
                    },
                    onEnableNotifications = { enableNotifications() },
                    onEnableSms = {
                        if (!credentials.hasToken()) errorMessage = "Save the bridge API token first."
                        else if (!credentials.hasSmsHmacSecret()) errorMessage = "Enter the SMS HMAC secret from the old forwarder's signing setting, then save connection."
                        else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED) connectionMessage = "SMS monitoring is enabled on this phone."
                        else smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                    },
                )
            }

            if (connectionMessage.isNotBlank() && !showSettings) {
                Text(connectionMessage, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
            if (errorMessage.isNotBlank()) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(errorMessage, modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                }
            }

            Box(Modifier.weight(1f)) {
            if (tab == AppTab.Chat) {
                ChatScreen(chat, messageInput, busy, onInput = { messageInput = it }, onSend = {
                    val prompt = messageInput.trim()
                    if (prompt.isNotEmpty() && !busy) {
                        val history = chat.toList()
                        chat.add("user" to prompt)
                        messageInput = ""
                        runRequest {
                            val reply = api.chat(prompt, history)
                            chat.add("assistant" to reply)
                        }
                    }
                })
            } else {
            PullToRefreshBox(
                isRefreshing = busy,
                onRefresh = {
                    if (credentials.hasToken()) refreshCurrentTab() else showSettings = true
                },
                modifier = Modifier.fillMaxSize(),
            ) {
            when (tab) {
                AppTab.Home -> HomeScreen(
                    dashboard, busy,
                    onTransactions = { select(AppTab.Transactions) },
                )
                AppTab.Transactions -> ActivityScreen(
                    view = activityView,
                    transactionPage = transactionPage,
                    insightsData = insightsData,
                    insightsPeriodMonths = insightsPeriodMonths,
                    busy = busy,
                    onView = { next ->
                        activityView = next
                        if (credentials.hasToken()) {
                            if (next == ActivityView.Insights && insightsData == null) loadInsights()
                            if (next == ActivityView.Transactions && transactionPage == null) loadTransactions()
                        }
                    },
                    onPage = { loadTransactions(it) },
                    onPeriodChange = { months -> loadInsights(months) },
                )
                AppTab.Goals -> GoalsScreen(goalsData, busy)
                AppTab.Chat -> Unit
                AppTab.Review -> ReviewScreen(
                    reviews = reviews,
                    history = feedbackHistory,
                    cardAccounts = reviewCardAccounts,
                    categories = categoryQuestions,
                    selectedCategoryId = notificationReviewId,
                    selectedMessageId = notificationReviewId,
                    busy = busy,
                    onLoadHistory = { runRequest {
                        feedbackHistory.clear()
                        feedbackHistory.addAll(api.reviews("all").filter { it.feedback != null })
                    } },
                    onLabel = { item, label -> runRequest {
                        api.label(item.id, label.code)
                        val fresh = api.reviews()
                        val labeled = api.reviews("all").filter { it.feedback != null }
                        reviews.clear()
                        reviews.addAll(fresh)
                        feedbackHistory.clear()
                        feedbackHistory.addAll(labeled)
                        connectionMessage = "Saved ${label.title}. If local message fallback is used, a masked example may help with future messages from this sender; transaction details are not reused."
                    } },
                    onAccept = { item, correction -> runRequest {
                        api.acceptCorrection(item.id, correction.amount, correction.direction, correction.accountLast4,
                            correction.date, correction.counterparty, correction.reference)
                        val fresh = api.reviews()
                        val labeled = api.reviews("all").filter { it.feedback != null }
                        reviews.clear()
                        reviews.addAll(fresh)
                        feedbackHistory.clear()
                        feedbackHistory.addAll(labeled)
                        connectionMessage = "Accepted your corrected details. The message is going through normal duplicate and transfer checks."
                    } },
                    onResolveCard = { item, account -> runRequest {
                        val result = api.assignReviewCard(item.id, account.id)
                        val fresh = api.reviews()
                        reviews.clear()
                        reviews.addAll(fresh)
                        connectionMessage = result.optString("detail", "Card account selected and message reconciled.")
                    } },
                    onCategory = { question, category, always -> runRequest {
                        api.chooseCategory(question.id, category, always)
                        val updatedReviews = api.reviews()
                        val updatedCategories = api.categoryQuestions()
                        reviews.clear()
                        reviews.addAll(updatedReviews)
                        categoryQuestions.clear()
                        categoryQuestions.addAll(updatedCategories)
                        connectionMessage = if (always && question.transactionType == "deposit") {
                            "Category saved and future deposits from this payer will use it."
                        } else if (always) "Category saved and future payments to this payee will use it."
                        else "Category saved to this payment."
                    } },
                )
            }
            }
            }
            }
        }
            }
    }
}

@Composable
private fun ConnectionCard(
    server: String,
    token: String,
    hmacSecret: String,
    saved: Boolean,
    smsSecretSaved: Boolean,
    smsPermissionGranted: Boolean,
    busy: Boolean,
    onServer: (String) -> Unit,
    onToken: (String) -> Unit,
    onHmacSecret: (String) -> Unit,
    onSave: () -> Unit,
    onEnableNotifications: () -> Unit,
    onEnableSms: () -> Unit,
) {
    val context = LocalContext.current
    val pendingSms = remember(context) { runCatching { SmsOutbox(context).pendingCount() }.getOrDefault(0) }
    val receivedSmsToday = remember(context) { SmsOutbox.receivedToday(context) }
    val allowlistedSmsToday = remember(context) { SmsOutbox.allowlistedToday(context) }
    val rejectedSmsToday = remember(context) { SmsOutbox.rejectedToday(context) }
    val emptySmsToday = remember(context) { SmsOutbox.emptyToday(context) }
    val queuedSmsToday = remember(context) { SmsOutbox.queuedToday(context) }
    val duplicateSmsToday = remember(context) { SmsOutbox.duplicatesToday(context) }
    val filteredToday = remember(context) { SmsOutbox.filteredToday(context) }
    val queueErrorsToday = remember(context) { SmsOutbox.queueErrorsToday(context) }
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).border(glassBorder(), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = glassCardColors(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Private server", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(40), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text("HTTPS", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedTextField(
                value = server,
                onValueChange = onServer,
                label = { Text("Tailscale server address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            OutlinedTextField(
                value = hmacSecret,
                onValueChange = onHmacSecret,
                label = { Text("SMS HMAC signing secret") },
                placeholder = { Text(if (smsSecretSaved) "Already saved securely on this phone" else "From the current SMS forwarder rule") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = token,
                onValueChange = onToken,
                label = { Text("Bridge API token") },
                placeholder = { Text(if (saved) "Already saved securely on this phone" else "Paste your token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(enabled = !busy, onClick = onSave, modifier = Modifier.fillMaxWidth()) {
                Text(if (saved) "Save connection" else "Connect securely")
            }
            TextButton(onClick = onEnableNotifications, modifier = Modifier.fillMaxWidth()) {
                Text("Enable private notifications")
            }
            OutlinedButton(onClick = onEnableSms, modifier = Modifier.fillMaxWidth()) {
                Text(if (smsPermissionGranted) "SMS monitoring enabled" else "Enable on-device SMS")
            }
            Text("Only recognized bank sender IDs are processed. Likely OTP/PIN messages are filtered before they are saved or uploaded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("SMS today: received $receivedSmsToday · allowed $allowlistedSmsToday · sender skipped $rejectedSmsToday · empty $emptySmsToday · filtered $filteredToday · queued $queuedSmsToday · duplicates $duplicateSmsToday · waiting $pendingSms${if (queueErrorsToday > 0) " · errors $queueErrorsToday" else ""}", style = MaterialTheme.typography.bodySmall, color = if (queueErrorsToday > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            Text("On Samsung, set My Finance battery use to Unrestricted so Android can receive new SMS in the background. RCS chats are not SMS and cannot be read by this app.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HomeScreen(
    data: DashboardData?, busy: Boolean, onTransactions: () -> Unit,
) {
    val context = LocalContext.current
    val walletStore = remember(context) { WalletCardStore(context) }
    val walletCards = remember(walletStore) { mutableStateListOf<WalletCard>().apply { addAll(walletStore.load()) } }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(top = 5.dp, bottom = 2.dp)) {
                Text("Your money, at a glance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (data == null) {
            item { EmptyCard("Connect to your finance server", "Save your private server address and bridge token using Setup above.") }
        } else {
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth().shadow(14.dp, RoundedCornerShape(26.dp))
                        .border(glassBorder(), RoundedCornerShape(26.dp)),
                ) {
                    Box(Modifier.fillMaxWidth().background(
                        Brush.linearGradient(listOf(
                            Color(0xFF55A8F7).copy(alpha = 0.96f),
                            Color(0xFF697DEB).copy(alpha = 0.93f),
                            Color(0xFFB26DE7).copy(alpha = 0.91f),
                        )),
                    )) {
                        Box(Modifier.matchParentSize().background(Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                        )))
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("NET WORTH", color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(formatInr(data.netWorthPaise), color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                            Text("Assets minus liabilities · ledger values", color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryCard("Assets", data.assetsPaise, Modifier.weight(1f))
                    SummaryCard("Liabilities", data.liabilitiesPaise, Modifier.weight(1f))
                }
            }
            item {
                ElevatedCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().border(glassBorder(), RoundedCornerShape(22.dp)), colors = glassCardColors()) {
                    Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Spent this month", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(formatInr(data.monthSpendPaise), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text("${data.monthStart} to ${data.monthEnd}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        data.topCategories.take(3).forEach { (name, amount) ->
                            Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatInr(amount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            val cards = data.accounts.filter { it.kind == "credit_card" }
            val otherAccounts = data.accounts.filterNot { it.kind == "credit_card" }
            item {
                SectionHeading("Cards", "${cards.size} in your wallet")
                if (cards.isEmpty()) EmptyCard("No credit cards yet", "Cards from Firefly will appear here.")
            }
            if (cards.isNotEmpty()) item { CreditCardStack(cards, walletCards) }
            item {
                SectionHeading("Bank accounts", "${otherAccounts.size} · balances from Firefly")
                if (otherAccounts.isEmpty()) EmptyCard("No bank accounts yet", "Bank and cash accounts will appear here.")
            }
            items(otherAccounts, key = { it.name }) { account ->
                ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().border(glassBorder(), RoundedCornerShape(18.dp)), colors = glassCardColors()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(account.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${account.kind.replace('_', ' ')} · ledger ${account.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (account.bankBalancePaise != null) Text(
                                "Bank-reported ${account.bankBalanceStatus ?: "unknown"}: ${formatInr(account.bankBalancePaise)} · ${account.bankBalanceObservedAt?.take(10) ?: "date unknown"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(formatInr(account.balancePaise), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item {
                SectionHeading("Recent activity", "Last 30 days")
                if (data.transactions.isEmpty()) EmptyCard("No transactions in this period", "The ledger has no recent INR transactions to show.")
            }
            items(data.transactions.take(5), key = { it.id }) { TransactionCard(it) }
            item {
                OutlinedButton(onClick = onTransactions, modifier = Modifier.fillMaxWidth()) { Text("See all activity") }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
        item { PrivateWalletSection(walletCards, data?.accounts?.filter { it.kind == "credit_card" }.orEmpty(), onAdd = { card -> walletCards.add(card); walletStore.save(walletCards) }, onDelete = { card -> walletCards.removeAll { it.id == card.id }; walletStore.save(walletCards) }) }
        if (busy && data == null) item { LoadingCard() }
    }
}

@Composable
private fun PrivateWalletSection(cards: List<WalletCard>, ledgerCards: List<AccountBalance>, onAdd: (WalletCard) -> Unit, onDelete: (WalletCard) -> Unit) {
    var editing by remember { mutableStateOf<WalletDraft?>(null) }
    SectionHeading("My saved cards", "Private to this phone")
    cards.forEach { card ->
        val linked = ledgerCards.firstOrNull { it.id == card.linkedAccountId }
        if (linked == null) WalletCardFace(card, null, onEdit = { editing = WalletDraft.from(card) }, onDelete = { onDelete(card) })
        else LinkedWalletCardRow(card, linked, onEdit = { editing = WalletDraft.from(card) }, onDelete = { onDelete(card) })
    }
    OutlinedButton(onClick = { editing = WalletDraft() }, modifier = Modifier.fillMaxWidth()) { Text("Scan or add a card") }
    Text("Unlinked manual balances stay on this phone and are not included in Firefly or net worth.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (editing != null) WalletCardEditor(
        initial = editing!!,
        ledgerCards = ledgerCards,
        onDismiss = { editing = null },
        onSave = { card -> onAdd(card); editing = null },
        onUpdate = { card -> onDelete(card); onAdd(card); editing = null },
    )
}

@Composable
private fun LinkedWalletCardRow(card: WalletCard, account: AccountBalance, onEdit: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    ElevatedCard(shape = RoundedCornerShape(17.dp), modifier = Modifier.fillMaxWidth().border(glassBorder(), RoundedCornerShape(17.dp)), colors = glassCardColors()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${card.nickname} · •••• ${card.lastFour.ifBlank { account.lastFour }}", fontWeight = FontWeight.SemiBold)
                Text(cardExpiryLabel(card.expiry), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Linked to ${account.name} · ${formatInr(account.balancePaise)} ledger", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onEdit) { Text("Edit") }
            TextButton(onClick = { confirmDelete = true }) { Text("Remove") }
        }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Remove saved card details?") }, text = { Text("This unlinks the display details from Firefly. The Firefly account and ledger stay untouched.") }, confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Remove") } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
}

private data class WalletDraft(
    val id: String = UUID.randomUUID().toString(),
    val nickname: String = "", val issuer: String = "", val color: Long = 0xFF263A63,
    val lastFour: String = "", val expiry: String = "", val balance: String = "",
    val isEditing: Boolean = false,
    val linkedAccountId: String = "",
) {
    fun toCard(): WalletCard {
        val paise = if (balance.isBlank()) 0L else BigDecimal(balance.trim()).setScale(2, java.math.RoundingMode.UNNECESSARY).movePointRight(2).longValueExact()
        return WalletCard(id, nickname.trim(), issuer.trim(), color, lastFour.filter(Char::isDigit).takeLast(4), expiry.trim(), paise, linkedAccountId.ifBlank { null })
    }
    companion object {
        fun from(card: WalletCard) = WalletDraft(card.id, card.nickname, card.issuer, card.color, card.lastFour, card.expiry, BigDecimal.valueOf(card.balancePaise, 2).toPlainString(), true, card.linkedAccountId.orEmpty())
    }
}

@Composable
private fun WalletCardFace(card: WalletCard, ledgerCard: AccountBalance?, onEdit: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    Surface(shape = RoundedCornerShape(22.dp), color = Color(card.color), modifier = Modifier.fillMaxWidth().height(168.dp)) {
        Box {
            Box(Modifier.size(145.dp).align(Alignment.TopEnd).offset(x = 40.dp, y = (-45).dp).background(Color.White.copy(alpha = .10f), CircleShape))
            Column(Modifier.fillMaxSize().padding(17.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(card.issuer.uppercase(), color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("•••• ${card.lastFour.ifBlank { "—" }}", color = Color.White.copy(alpha = .86f), style = MaterialTheme.typography.labelLarge)
                }
                Column {
                    Text(card.nickname, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${cardExpiryLabel(card.expiry)}  ·  ${if (card.linkedAccountId == null) "MANUAL DISPLAY BALANCE" else "LINKED TO FIREFLY${ledgerCard?.let { " · ${it.status.uppercase()}" }.orEmpty()}"}", color = Color.White.copy(alpha = .75f), style = MaterialTheme.typography.labelSmall)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val shownBalance = if (card.linkedAccountId != null && ledgerCard == null) "—" else formatInr(ledgerCard?.balancePaise ?: card.balancePaise)
                        Text(shownBalance, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = onEdit) { Text("Edit", color = Color.White) }
                        TextButton(onClick = { confirmDelete = true }) { Text("Remove", color = Color.White) }
                    }
                }
                if (ledgerCard?.bankBalancePaise != null) {
                    val statementDate = ledgerCard.bankBalanceObservedAt?.take(10) ?: "date unknown"
                    Text("Bank-reported ${ledgerCard.bankBalanceStatus ?: "unknown"}: ${formatInr(ledgerCard.bankBalancePaise)} · $statementDate", color = Color.White.copy(alpha = .86f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Remove saved card?") }, text = { Text("This removes its encrypted details from this phone only.") }, confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Remove") } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
}

@Composable
private fun WalletCardEditor(initial: WalletDraft, ledgerCards: List<AccountBalance>, onDismiss: () -> Unit, onSave: (WalletCard) -> Unit, onUpdate: (WalletCard) -> Unit) {
    var draft by remember(initial.id) { mutableStateOf(initial) }
    var error by remember { mutableStateOf("") }
    var scanning by remember { mutableStateOf(false) }
    var accountMenu by remember { mutableStateOf(false) }
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap == null) { scanning = false; return@rememberLauncherForActivityResult }
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { result ->
                // OCR text and the camera bitmap remain transient. Only selected, masked fields reach UI state.
                val parsed = parseCardText(result.text)
                draft = draft.copy(
                    issuer = parsed.issuer.ifBlank { draft.issuer },
                    nickname = parsed.name.ifBlank { draft.nickname },
                    lastFour = parsed.lastFour.ifBlank { draft.lastFour },
                    expiry = parsed.expiry.ifBlank { draft.expiry },
                )
                scanning = false
            }
            .addOnFailureListener { error = "Could not read the card. Enter the details manually."; scanning = false }
    }
    val colors = listOf(0xFF263A63, 0xFF104B38, 0xFF683B75, 0xFF8A3B32, 0xFF1B5260, 0xFF33343C)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.isEditing) "Edit saved card" else "Add a saved card") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (!initial.isEditing) OutlinedButton(enabled = !scanning, onClick = { error = ""; scanning = true; camera.launch(null) }, modifier = Modifier.fillMaxWidth()) { Text(if (scanning) "Reading card…" else "Scan card with camera") }
                Text("Scan the front only. The image and full number are not saved.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(draft.nickname, { draft = draft.copy(nickname = it) }, label = { Text("Nickname") }, singleLine = true)
                OutlinedTextField(draft.issuer, { draft = draft.copy(issuer = it) }, label = { Text("Issuer / bank") }, singleLine = true)
                OutlinedTextField(draft.lastFour, { v -> draft = draft.copy(lastFour = v.filter(Char::isDigit).takeLast(4)) }, label = { Text("Last four digits (optional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(draft.expiry, { draft = draft.copy(expiry = it.take(7)) }, label = { Text("Expiry MM/YY (optional)") }, singleLine = true)
                OutlinedButton(onClick = { accountMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(ledgerCards.firstOrNull { it.id == draft.linkedAccountId }?.let { "Use Firefly account: ${it.name}" } ?: "Keep as a private manual card") }
                DropdownMenu(expanded = accountMenu, onDismissRequest = { accountMenu = false }) {
                    DropdownMenuItem(text = { Text("Private manual card") }, onClick = { accountMenu = false; draft = draft.copy(linkedAccountId = "") })
                    if (draft.linkedAccountId.isNotBlank() && ledgerCards.none { it.id == draft.linkedAccountId }) DropdownMenuItem(text = { Text("Keep existing Firefly link") }, onClick = { accountMenu = false })
                    ledgerCards.forEach { account -> DropdownMenuItem(text = { Text("${account.name} · •••• ${account.lastFour}") }, onClick = { accountMenu = false; draft = draft.copy(linkedAccountId = account.id, lastFour = account.lastFour) }) }
                }
                if (draft.linkedAccountId.isBlank()) OutlinedTextField(draft.balance, { draft = draft.copy(balance = it) }, label = { Text("Manual balance in ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                else Text("This card will display its Firefly ledger balance. The manual amount is ignored.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Display color", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { colors.forEach { color -> Surface(onClick = { draft = draft.copy(color = color) }, shape = CircleShape, color = Color(color), modifier = Modifier.size(30.dp), border = androidx.compose.foundation.BorderStroke(if (draft.color == color) 3.dp else 0.dp, MaterialTheme.colorScheme.primary)) {} } }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = {
            try {
                require(draft.nickname.isNotBlank() && draft.issuer.isNotBlank()) { "Enter a nickname and issuer." }
                require(draft.lastFour.isEmpty() || draft.lastFour.matches(Regex("\\d{4}"))) { "Enter only the last four digits." }
                require(draft.linkedAccountId.isNotBlank() || draft.balance.isNotBlank()) { "Enter the balance in rupees (use 0 if unknown)." }
                val card = draft.toCard()
                if (initial.isEditing) onUpdate(card) else onSave(card)
            } catch (_: Exception) { error = "Check the fields. Balance must be a valid amount with at most two decimal places." }
        }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private data class ScannedCardFields(val issuer: String = "", val name: String = "", val lastFour: String = "", val expiry: String = "")

private fun parseCardText(text: String): ScannedCardFields {
    val upper = text.uppercase(Locale.ROOT)
    val issuer = listOf("HDFC BANK", "AXIS BANK", "ICICI BANK", "STATE BANK OF INDIA", "SBI", "HSBC", "KOTAK", "IDFC FIRST", "INDUSIND", "AMERICAN EXPRESS").firstOrNull { upper.contains(it) }.orEmpty()
    val pan = Regex("(?:\\d[ -]?){13,19}").findAll(text).map { it.value.filter(Char::isDigit) }.firstOrNull { it.length in 13..19 }.orEmpty()
    val expiry = Regex("(?<!\\d)(0[1-9]|1[0-2])\\s*[/\\-]\\s*(\\d{2}|\\d{4})(?!\\d)").find(text)?.let { "${it.groupValues[1]}/${it.groupValues[2].takeLast(2)}" }.orEmpty()
    val ignored = Regex("(BANK|VISA|MASTERCARD|MASTER CARD|RUPAY|DEBIT|CREDIT|CARD|VALID|THRU|EXPIRY|PLATINUM|SIGNATURE|WORLD|CONTACTLESS|\\d)")
    val name = text.lineSequence().map { it.trim().replace(Regex("[^A-Za-z .'-]"), "").trim() }
        .firstOrNull { it.length in 4..35 && it.any(Char::isLetter) && !ignored.containsMatchIn(it.uppercase(Locale.ROOT)) }.orEmpty()
    return ScannedCardFields(issuer = issuer, name = name, lastFour = pan.takeLast(4), expiry = expiry)
}

@Composable
private fun CreditCardStack(cards: List<AccountBalance>, savedCards: List<WalletCard>) {
    var activeIndex by remember(cards) { mutableStateOf(0) }
    val ordered = cards.indices.map { cards[(activeIndex + it) % cards.size] }
    val peek = 22
    val faceHeight = 174
    var horizontalDrag by remember { mutableStateOf(0f) }
    Box(Modifier.fillMaxWidth().height((faceHeight + peek * (cards.size - 1)).dp)) {
        ordered.indices.reversed().forEach { stackIndex ->
            val card = ordered[stackIndex]
            val savedCard = savedCards.firstOrNull { it.linkedAccountId == card.id }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(faceHeight.dp)
                    .offset(y = (peek * stackIndex).dp)
                    .zIndex((ordered.size - stackIndex).toFloat())
                    .shadow(if (stackIndex == 0) 12.dp else 3.dp, RoundedCornerShape(23.dp))
                    .clip(RoundedCornerShape(23.dp))
                    .background(savedCard?.let { Brush.linearGradient(listOf(Color(it.color), Color(it.color).copy(alpha = .78f))) } ?: cardBrush(card.name))
                    .then(if (stackIndex == 0 && cards.size > 1) Modifier.pointerInput(cards, activeIndex) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                horizontalDrag += dragAmount
                            },
                            onDragEnd = {
                                if (horizontalDrag < -48f) activeIndex = (activeIndex + 1) % cards.size
                                if (horizontalDrag > 48f) activeIndex = (activeIndex - 1 + cards.size) % cards.size
                                horizontalDrag = 0f
                            },
                            onDragCancel = { horizontalDrag = 0f },
                        )
                    } else Modifier)
            ) {
                if (stackIndex == 0) Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.size(170.dp).align(Alignment.TopEnd).offset(x = 50.dp, y = (-55).dp)
                            .background(Color.White.copy(alpha = 0.09f), CircleShape)
                    )
                    Box(
                        Modifier.size(120.dp).align(Alignment.BottomStart).offset(x = 45.dp, y = 45.dp)
                            .background(Color.Black.copy(alpha = 0.08f), CircleShape)
                    )
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(width = 34.dp, height = 25.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFD9C58C)))
                            Text(
                                "  ${(savedCard?.issuer ?: card.name.substringBefore(' ')).uppercase()}",
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.weight(1f))
                            Text("CREDIT", color = Color.White.copy(alpha = 0.76f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(savedCard?.nickname ?: card.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            val lastFour = savedCard?.lastFour?.takeIf { it.isNotBlank() } ?: card.lastFour
                            val expiry = savedCard?.expiry.orEmpty()
                            Text("•••• ${lastFour.ifBlank { "—" }}   ·   ${cardExpiryLabel(expiry)}", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelMedium)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                                Column(Modifier.weight(1f)) {
                                    Text("FIREFLY LEDGER · ${card.status.uppercase()}", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                                    Text(formatInr(card.balancePaise), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                }
                                if (stackIndex == 0 && cards.size > 1) Text("Swipe  ‹ ${activeIndex + 1}/${cards.size} ›", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun cardExpiryLabel(expiry: String): String = expiry.takeIf { it.isNotBlank() }?.let { "EXP $it" } ?: "EXP not set"

private fun cardBrush(name: String): Brush {
    val palette = when {
        name.contains("HDFC", ignoreCase = true) -> listOf(Color(0xFF163960), Color(0xFF2877AA))
        name.contains("Axis", ignoreCase = true) -> listOf(Color(0xFF111820), Color(0xFF394554))
        name.contains("ICICI", ignoreCase = true) -> listOf(Color(0xFF084576), Color(0xFF1682AD))
        name.contains("SBI", ignoreCase = true) -> listOf(Color(0xFF062C58), Color(0xFF0870A8))
        else -> listOf(LedgerGreenDark, LedgerGreen)
    }
    return Brush.linearGradient(palette)
}

@Composable
private fun ActivityScreen(
    view: ActivityView,
    transactionPage: TransactionsPage?,
    insightsData: InsightsData?,
    insightsPeriodMonths: Int,
    busy: Boolean,
    onView: (ActivityView) -> Unit,
    onPage: (Int) -> Unit,
    onPeriodChange: (Int) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = view == ActivityView.Transactions,
                onClick = { if (view != ActivityView.Transactions) onView(ActivityView.Transactions) },
                label = { Text("Transactions") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                selected = view == ActivityView.Insights,
                onClick = { if (view != ActivityView.Insights) onView(ActivityView.Insights) },
                label = { Text("Insights") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
        when (view) {
            ActivityView.Transactions -> TransactionsScreen(transactionPage, busy, onPage)
            ActivityView.Insights -> InsightsScreen(insightsData, busy, insightsPeriodMonths, onPeriodChange)
        }
    }
}

@Composable
private fun TransactionsScreen(page: TransactionsPage?, busy: Boolean, onPage: (Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("INR ledger activity from the last 90 days", modifier = Modifier.padding(top = 5.dp, bottom = 2.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (page == null) {
            item { EmptyCard("Load your activity", "Transactions are read from the Firefly ledger.") }
            if (busy) item { LoadingCard() }
        } else if (page.items.isEmpty()) {
            item { EmptyCard("No INR transactions found", "Try refreshing after new activity arrives in Firefly.") }
        } else {
            items(page.items, key = { it.id }) { TransactionCard(it, expanded = true) }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${page.totalItems} entries · page ${page.page} of ${page.totalPages}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        TextButton(enabled = !busy && page.page > 1, onClick = { onPage(page.page - 1) }) { Text("Previous") }
                        TextButton(enabled = !busy && page.page < page.totalPages, onClick = { onPage(page.page + 1) }) { Text("Next") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun GoalsScreen(data: GoalsData?, busy: Boolean) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { Text("Savings goals, investment values and upcoming dues", modifier = Modifier.padding(top = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (data == null) {
            item { EmptyCard("Load your plans", "Goals and holdings are read from your finance server.") }
            if (busy) item { LoadingCard() }
        } else {
            item { SectionHeading("Goals", "${data.goals.size} tracked") }
            if (data.goals.isEmpty()) item { EmptyCard("No goals yet", "Your Firefly savings goals will show here when configured.") }
            items(data.goals, key = { it.name }) { goal -> GoalCard(goal) }
            item { SectionHeading("Investments", data.holdingsDate?.let { "CAS values · $it" } ?: "No CAS imported") }
            item {
                ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(glassBorder(), RoundedCornerShape(20.dp)), colors = glassCardColors()) {
                    Column(Modifier.padding(17.dp)) {
                        Text(formatInr(data.holdingsTotalPaise), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("Value from the latest statement", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { SectionHeading("Upcoming", "Next 30 days") }
            if (data.upcoming.isEmpty()) item { EmptyCard("No upcoming dues", "No EMI or card bill is scheduled in this period.") }
            items(data.upcoming, key = { "${it.type}-${it.date}-${it.name}" }) { UpcomingCard(it) }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun ChatScreen(
    messages: List<Pair<String, String>>,
    input: String,
    busy: Boolean,
    onInput: (String) -> Unit,
    onSend: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("Ask about your ledger, goals or spending. Answers use the private advisor API.", modifier = Modifier.padding(top = 4.dp, bottom = 9.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (messages.isEmpty()) item { EmptyCard("Your finance assistant", "Try asking: ‘How much did I spend this month?’") }
            items(messages.size) { index ->
                val (role, content) = messages[index]
                ChatBubble(role, content)
            }
            if (busy) item { LoadingCard() }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = onInput,
                modifier = Modifier.weight(1f),
                label = { Text("Ask a question") },
                maxLines = 3,
            )
            Button(enabled = input.isNotBlank() && !busy, onClick = onSend) { Text("Send") }
        }
    }
}

@Composable
private fun ReviewScreen(
    reviews: List<ReviewMessage>,
    history: List<ReviewMessage>,
    cardAccounts: List<AccountBalance>,
    categories: List<CategoryQuestion>,
    selectedCategoryId: Int?,
    selectedMessageId: Int?,
    busy: Boolean,
    onLoadHistory: () -> Unit,
    onLabel: (ReviewMessage, FeedbackType) -> Unit,
    onAccept: (ReviewMessage, StructuredCorrection) -> Unit,
    onResolveCard: (ReviewMessage, AccountBalance) -> Unit,
    onCategory: (CategoryQuestion, String, Boolean) -> Unit,
) {
    var showHistory by remember { mutableStateOf(false) }
    val visibleReviews = if (showHistory) history else reviews
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val selectedCategoryIndex = categories.indexOfFirst { it.id == selectedCategoryId }
    val selectedMessageIndex = visibleReviews.indexOfFirst { it.id == selectedMessageId }
    LaunchedEffect(selectedCategoryId, selectedCategoryIndex, selectedMessageId, selectedMessageIndex, categories.size) {
        when {
            selectedCategoryIndex >= 0 -> listState.animateScrollToItem(3 + selectedCategoryIndex)
            selectedMessageIndex >= 0 -> {
                val sectionStart = 2 + if (categories.isNotEmpty()) 1 + categories.size else 0
                listState.animateScrollToItem(sectionStart + 1 + selectedMessageIndex)
            }
        }
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Categorize payments and correct unclear messages", modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { OutlinedButton(enabled = !busy, onClick = { showHistory = !showHistory; if (showHistory && history.isEmpty()) onLoadHistory() }, modifier = Modifier.fillMaxWidth()) { Text(if (showHistory) "Back to open reviews" else "View and correct saved labels") } }
        if (categories.isNotEmpty()) item { SectionHeading("Payment categories", "${categories.size} waiting") }
        items(categories, key = { "category-${it.id}" }) { question ->
            CategoryQuestionCard(question, busy, highlighted = question.id == selectedCategoryId) { name, always -> onCategory(question, name, always) }
        }
        if (visibleReviews.isNotEmpty()) item { SectionHeading(if (showHistory) "Saved message labels" else "Message review", if (showHistory) "Tap a label to correct it" else "Corrections guide future local classification") }
        if (visibleReviews.isEmpty() && categories.isEmpty()) {
            item { EmptyCard(if (showHistory) "No saved message labels" else "Nothing needs review", if (showHistory) "Owner corrections will appear here so they can be changed later." else "Unparsed messages and uncategorized payments will appear here.") }
            if (busy) item { LoadingCard() }
        } else {
            items(visibleReviews, key = { "message-${it.id}" }) { item ->
                ReviewCard(item, busy, cardAccounts, highlighted = item.id == selectedMessageId,
                    onLabel = { label -> onLabel(item, label) },
                    onAccept = { correction -> onAccept(item, correction) },
                    onResolveCard = { account -> onResolveCard(item, account) })
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun CategoryQuestionCard(question: CategoryQuestion, busy: Boolean, highlighted: Boolean = false, onApply: (String, Boolean) -> Unit) {
    var menuOpen by remember(question.id) { mutableStateOf(false) }
    var selected by remember(question.id) { mutableStateOf(question.suggested.firstOrNull().orEmpty()) }
    var always by remember(question.id) { mutableStateOf(false) }
    ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().then(
        if (highlighted) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)) else Modifier.border(glassBorder(), RoundedCornerShape(20.dp))
    ), colors = glassCardColors()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(question.payee.ifBlank { if (question.transactionType == "deposit") "Uncategorized deposit" else "Uncategorized payment" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("${formatInr(question.amountPaise)} · ${question.date} · ${question.account}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (question.suggested.isNotEmpty()) {
                Text("Suggested from your past choices: ${question.suggested.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            androidx.compose.foundation.layout.Box {
                OutlinedButton(enabled = question.choices.isNotEmpty(), onClick = { menuOpen = true }) {
                    Text(selected.ifBlank { "Choose a category" })
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    question.choices.forEach { choice ->
                        DropdownMenuItem(text = { Text(choice) }, onClick = { selected = choice; menuOpen = false })
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = always, onCheckedChange = { always = it })
                Text(if (question.transactionType == "deposit") "Use for future deposits from this payer" else "Use for future payments to this payee", style = MaterialTheme.typography.bodySmall)
            }
            Button(enabled = !busy && selected.isNotBlank(), onClick = { onApply(selected, always) }) {
                Text(if (always) "Save category and rule" else "Save category")
            }
            if (question.choices.isEmpty()) {
                Text("No Firefly categories are available right now. Check the server connection, then pull down to refresh.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SummaryCard(label: String, amountPaise: Long, modifier: Modifier = Modifier) {
    ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = modifier.border(glassBorder(), RoundedCornerShape(20.dp)), colors = glassCardColors()) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatInr(amountPaise), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun TransactionCard(item: FinanceTransaction, expanded: Boolean = false) {
    ElevatedCard(shape = RoundedCornerShape(19.dp), modifier = Modifier.fillMaxWidth().border(glassBorder(), RoundedCornerShape(19.dp)), colors = glassCardColors()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            val isDeposit = item.type == "deposit"
            val badgeContainer = if (isDeposit) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer
            val badgeInk = if (isDeposit) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
            Box(Modifier.size(36.dp).clip(CircleShape).background(badgeContainer), contentAlignment = Alignment.Center) {
                Text(if (isDeposit) "↙" else "↗", color = badgeInk, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.payee.ifBlank { item.description.ifBlank { "Ledger transaction" } }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val time = formatTransactionTime(item.occurredAt)
                val dateAndTime = listOfNotNull(item.date.takeIf { it.isNotBlank() }, time).joinToString(" · ")
                Text(listOf(dateAndTime, item.category.ifBlank { "Uncategorised" }).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (expanded && item.description.isNotBlank() && item.description != item.payee) {
                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${item.type.replace('_', ' ')} · ${item.source} → ${item.destination}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val amountPrefix = when (item.type) { "deposit" -> "+"; "withdrawal" -> "−"; else -> "" }
            Text("$amountPrefix${formatInr(item.amountPaise)}", color = if (isDeposit) MaterialTheme.colorScheme.secondary else if (item.type == "withdrawal") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatTransactionTime(value: String): String? {
    if (value.isBlank()) return null
    val formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    return runCatching {
        OffsetDateTime.parse(value).toInstant().atZone(ZoneId.systemDefault()).format(formatter)
    }.getOrElse {
        runCatching { LocalDateTime.parse(value.replace(' ', 'T')).format(formatter) }.getOrNull()
    }
}

@Composable
private fun GoalCard(goal: GoalProgress) {
    ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(glassBorder(), RoundedCornerShape(20.dp)), colors = glassCardColors()) {
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${goal.percent}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(progress = { (goal.percent.coerceIn(0, 100)) / 100f }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
            Text("${formatInr(goal.savedPaise)} of ${formatInr(goal.targetPaise)}", style = MaterialTheme.typography.bodySmall)
            goal.neededPerMonthPaise?.let { Text("${formatInr(it)} per month needed${goal.targetDate?.let { d -> " · by $d" }.orEmpty()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun UpcomingCard(item: UpcomingItem) {
    ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().border(glassBorder(), RoundedCornerShape(18.dp)), colors = glassCardColors()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name.ifBlank { item.type.replace('_', ' ').replaceFirstChar { it.uppercase() } }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(item.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatInr(item.amountPaise), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AlertCard(alert: FinanceAlert, onReconnect: (String) -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = if (alert.severity == "high") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("•", color = if (alert.severity == "high") MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleLarge)
            Column(Modifier.weight(1f)) {
                Text(alert.message, modifier = Modifier.padding(start = 9.dp), style = MaterialTheme.typography.bodySmall)
                if (alert.link != null) {
                    TextButton(onClick = { onReconnect(alert.link) }) {
                        Text(if (alert.type == "google_reconnect") "Reconnect Google" else "Open link")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(
    item: ReviewMessage,
    busy: Boolean,
    cardAccounts: List<AccountBalance>,
    highlighted: Boolean = false,
    onLabel: (FeedbackType) -> Unit,
    onAccept: (StructuredCorrection) -> Unit,
    onResolveCard: (AccountBalance) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var showOriginalMessage by remember(item.id) { mutableStateOf(false) }
    var showManualDetails by remember(item.id, item.suggestion?.status) { mutableStateOf(false) }
    val suggestion = item.suggestion
    val transactionLabels = setOf("transaction_alert", "card_bill_payment", "refund_reversal")
    val hasCheckedSuggestion = suggestion?.status == "ok"
    val transactionLike = hasCheckedSuggestion || item.feedback in transactionLabels ||
        (suggestion?.status != "not_transaction" && suggestion?.messageType?.let { it in transactionLabels } == true)
    var amount by remember(item.id, suggestion?.status, suggestion?.amountPaise) {
        mutableStateOf(suggestion?.amountPaise?.let(::paiseInput).orEmpty())
    }
    var direction by remember(item.id, suggestion?.status, suggestion?.direction) {
        mutableStateOf(suggestion?.direction ?: "debit")
    }
    var accountLast4 by remember(item.id, suggestion?.status, suggestion?.accountLast4) {
        mutableStateOf(suggestion?.accountLast4.orEmpty())
    }
    var date by remember(item.id, suggestion?.status, suggestion?.occurredAt) {
        mutableStateOf(suggestion?.occurredAt?.take(10).orEmpty())
    }
    var counterparty by remember(item.id, suggestion?.status, suggestion?.counterparty) {
        mutableStateOf(suggestion?.counterparty.orEmpty())
    }
    var reference by remember(item.id, suggestion?.status, suggestion?.reference) {
        mutableStateOf(suggestion?.reference.orEmpty())
    }
    var directionMenuOpen by remember { mutableStateOf(false) }
    var cardMenuOpen by remember(item.id) { mutableStateOf(false) }
    var selectedCard by remember(item.id) { mutableStateOf<AccountBalance?>(null) }
    ElevatedCard(shape = RoundedCornerShape(21.dp), modifier = Modifier.fillMaxWidth().then(
        if (highlighted) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(21.dp)) else Modifier.border(glassBorder(), RoundedCornerShape(21.dp))
    ), colors = glassCardColors()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.sender.ifBlank { "Bank message" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(40), color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text(item.reason.replace('_', ' '), modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                }
            }
            TextButton(onClick = { showOriginalMessage = !showOriginalMessage }) {
                Text(if (showOriginalMessage) "Hide original bank message" else "Show original bank message")
            }
            if (showOriginalMessage) {
                Text(item.text.ifBlank { "Message text is unavailable" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            suggestion?.messageType?.takeIf { it.isNotBlank() }?.let { predictedType ->
                val label = feedbackTypes.firstOrNull { it.code == predictedType }?.title ?: "Other"
                Text("AI message-type hint: $label. Review or correct it below; this hint does not dismiss or post anything.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(item.sentAt.take(16).replace('T', ' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (item.reason == "unparsed" || item.reason == "unknown_sender") {
                if (item.feedback != null) Text("Saved label: ${feedbackTypes.firstOrNull { it.code == item.feedback }?.title ?: item.feedback} · ${item.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                androidx.compose.foundation.layout.Box {
                    Button(enabled = !busy && (item.status == "open" || item.feedback != null), onClick = { expanded = true }) { Text("Correct message type") }
                    androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        feedbackTypes.forEach { choice ->
                            androidx.compose.material3.DropdownMenuItem(text = { Text(choice.title) }, onClick = { expanded = false; onLabel(choice) })
                        }
                    }
                }
                Text("Choose the right message label. This helps future classification; it does not save a transaction.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (item.status == "open") {
                    if (hasCheckedSuggestion || showManualDetails) {
                        Text(
                            if (hasCheckedSuggestion)
                                "Suggested details are filled in. Review them, change anything needed, then save. The amount and account digits are checked against the message."
                            else
                                "No checked details are available. Enter the missing details only if this is a real transaction; nothing is added until you review and save.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = amount, onValueChange = { amount = it }, label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    androidx.compose.foundation.layout.Box {
                        OutlinedButton(enabled = !busy, onClick = { directionMenuOpen = true }) {
                            Text(if (direction == "credit") "Money received · Credit" else "Money spent · Debit")
                        }
                        DropdownMenu(expanded = directionMenuOpen, onDismissRequest = { directionMenuOpen = false }) {
                            DropdownMenuItem(text = { Text("Money spent · Debit") }, onClick = { direction = "debit"; directionMenuOpen = false })
                            DropdownMenuItem(text = { Text("Money received · Credit") }, onClick = { direction = "credit"; directionMenuOpen = false })
                        }
                    }
                    OutlinedTextField(
                        value = accountLast4, onValueChange = { accountLast4 = it.filter(Char::isDigit).take(4) },
                        label = { Text("Bank/card last digits") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        maxLines = 1, modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = date, onValueChange = { date = it }, label = { Text("Transaction date (YYYY-MM-DD)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii), maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(value = counterparty, onValueChange = { counterparty = it }, label = { Text("Payee or sender") }, maxLines = 1, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("Reference (optional)") }, maxLines = 1, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = !busy && amount.isNotBlank() && accountLast4.isNotBlank() && date.isNotBlank(),
                        onClick = { onAccept(StructuredCorrection(amount, direction, accountLast4, date, counterparty, reference)) },
                    ) { Text("Review and save transaction") }
                    if (!hasCheckedSuggestion) {
                        TextButton(enabled = !busy, onClick = { showManualDetails = false }) { Text("Hide details") }
                    }
                    } else if (transactionLike) {
                        Text(
                            "This message is marked as a transaction, but no checked details are ready. Nothing has been added.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(enabled = !busy, onClick = { showManualDetails = true }) {
                            Text("Enter details manually")
                        }
                    } else {
                        Text(
                            if (suggestion?.status == "not_transaction")
                                "This looks like a ${feedbackTypes.firstOrNull { it.code == suggestion.messageType }?.title?.lowercase() ?: "non-transaction"}. No transaction details are needed unless you correct the message type."
                            else
                                "Choose or correct the message type first. Transaction details are only needed for a real payment.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (suggestion?.status == "ok" && item.status != "open") {
                    Text("This review is closed. Correct the saved message type above to reopen it before changing transaction details.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (suggestion != null && suggestion.status != "ok") {
                    Text("No checked transaction details to accept: ${suggestion.reason.ifBlank { suggestion.status }}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if (item.reason == "unknown_account" && item.canAssignCard) {
                Text("This card-payment message doesn’t identify the card. Select the card that received the payment. The app will match duplicate notices and look for the payment from your bank or wallet.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.layout.Box {
                    OutlinedButton(enabled = !busy, onClick = { cardMenuOpen = true }) {
                        Text(selectedCard?.let { "${it.name} ··${it.lastFour}" } ?: "Choose the receiving card")
                    }
                    DropdownMenu(expanded = cardMenuOpen, onDismissRequest = { cardMenuOpen = false }) {
                        cardAccounts.forEach { account ->
                            DropdownMenuItem(
                                text = { Text("${account.name} ··${account.lastFour}") },
                                onClick = { selectedCard = account; cardMenuOpen = false },
                            )
                        }
                    }
                }
                Button(enabled = !busy && selectedCard != null, onClick = { selectedCard?.let(onResolveCard) }) {
                    Text("Assign card and reconcile")
                }
            } else if (item.reason == "unknown_account") {
                Text(item.detail.ifBlank { "The account for this message could not be identified. It needs a different review action." },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("This item needs a different review action.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun paiseInput(paise: Long): String {
    val amount = kotlin.math.abs(paise)
    return "${amount / 100}.${(amount % 100).toString().padStart(2, '0')}"
}

@Composable
private fun ChatBubble(role: String, content: String) {
    val isUser = role == "user"
    Surface(
        shape = RoundedCornerShape(19.dp),
        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(if (isUser) 0.88f else 1f).padding(start = if (isUser) 36.dp else 0.dp, end = if (isUser) 0.dp else 36.dp),
    ) {
        Text(content, modifier = Modifier.padding(14.dp), color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyCard(title: String, message: String) {
    ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(glassBorder(), RoundedCornerShape(20.dp)), colors = glassCardColors()) {
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun glassBorder(): androidx.compose.foundation.BorderStroke = androidx.compose.foundation.BorderStroke(
    1.dp,
    Color.White.copy(alpha = if (isSystemInDarkTheme()) 0.14f else 0.74f),
)

@Composable
private fun glassCardColors() = CardDefaults.elevatedCardColors(
    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isSystemInDarkTheme()) 0.96f else 0.94f),
    contentColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
private fun LoadingCard() {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Text("Loading from your private server…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun formatInr(paise: Long): String {
    val formatter = java.text.NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        currency = Currency.getInstance("INR")
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return formatter.format(BigDecimal.valueOf(paise, 2))
}
