package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.data.model.ChannelEntity
import com.example.data.model.ProgramEntity
import com.example.data.model.RecordingEntity
import com.example.data.model.ReminderEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishAppScreen(
    viewModel: DishViewModel,
    modifier: Modifier = Modifier
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedChannelId by viewModel.selectedChannelId.collectAsStateWithLifecycle()
    
    val channels by viewModel.filteredChannels.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val recordings by viewModel.allRecordings.collectAsStateWithLifecycle()
    val programs by viewModel.selectedChannelPrograms.collectAsStateWithLifecycle()
    val activeVideoPlaying by viewModel.activeVideoPlaying.collectAsStateWithLifecycle()
    val playbackProgress by viewModel.playbackProgress.collectAsStateWithLifecycle()
    val playbackTimeLabel by viewModel.playbackTimeLabel.collectAsStateWithLifecycle()

    val easyIdentifyMode by viewModel.easyIdentifyMode.collectAsStateWithLifecycle()
    val selectedStorage by viewModel.selectedStorage.collectAsStateWithLifecycle()
    val reminders by viewModel.allReminders.collectAsStateWithLifecycle()
    val activeNotification by viewModel.activeNotification.collectAsStateWithLifecycle()

    val walletBalance by viewModel.walletBalance.collectAsStateWithLifecycle()
    val subscriptionExpiry by viewModel.subscriptionExpiry.collectAsStateWithLifecycle()
    val isSubscribed by viewModel.isSubscribed.collectAsStateWithLifecycle()

    val firstTabFocusRequester = remember { FocusRequester() }
    var numericBuffer by remember { mutableStateOf("") }
    var tuningMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = activeVideoPlaying != null) {
        viewModel.stopPlayback()
    }

    fun switchChannelRelative(offset: Int) {
        if (allChannels.isEmpty()) return
        val currentId = selectedChannelId ?: allChannels.first().id
        val currentIndex = allChannels.indexOfFirst { it.id == currentId }
        if (currentIndex != -1) {
            val nextIndex = (currentIndex + offset).let {
                if (it < 0) allChannels.size - 1
                else if (it >= allChannels.size) 0
                else it
            }
            val nextChannel = allChannels[nextIndex]
            viewModel.selectChannel(nextChannel.id)
            
            // If playing a video, instantly start playing the live stream of the new channel
            if (activeVideoPlaying != null) {
                val fakeProgram = ProgramEntity(
                    id = nextChannel.id * 1000,
                    channelId = nextChannel.id,
                    title = "Live Stream",
                    description = "Live TV Channel Stream",
                    startTime = System.currentTimeMillis(),
                    endTime = System.currentTimeMillis() + 3600000,
                    isLive = true
                )
                viewModel.playLiveProgram(fakeProgram, nextChannel)
            }
        }
    }

    fun seekPlaybackRelative(offsetPercent: Float) {
        val newProgress = (playbackProgress + offsetPercent).coerceIn(0f, 1f)
        viewModel.seekPlayback(newProgress)
    }

    LaunchedEffect(numericBuffer) {
        if (numericBuffer.isNotEmpty()) {
            tuningMessage = "Tuning to CH $numericBuffer..."
            delay(1200) // Wait for 1.2 seconds of no key presses
            val num = numericBuffer.toIntOrNull()
            if (num != null) {
                val targetChannel = allChannels.find { it.channelNumber == num }
                if (targetChannel != null) {
                    viewModel.selectChannel(targetChannel.id)
                    // If video was playing, switch to playing the new channel
                    if (activeVideoPlaying != null) {
                        val currentLiveProgram = programs.find { it.isLive }
                        if (currentLiveProgram != null) {
                            viewModel.playLiveProgram(currentLiveProgram, targetChannel)
                        } else {
                            val fakeProgram = ProgramEntity(
                                id = num * 1000,
                                channelId = targetChannel.id,
                                title = "Live Stream",
                                description = "Live TV Channel Stream",
                                startTime = System.currentTimeMillis(),
                                endTime = System.currentTimeMillis() + 3600000,
                                isLive = true
                            )
                            viewModel.playLiveProgram(fakeProgram, targetChannel)
                        }
                    }
                    tuningMessage = "Tuned to ${targetChannel.name}!"
                } else {
                    tuningMessage = "Channel $num not found"
                }
            }
            delay(1500)
            numericBuffer = ""
            tuningMessage = null
        }
    }

    LaunchedEffect(Unit) {
        try {
            delay(300)
            firstTabFocusRequester.requestFocus()
        } catch (e: Exception) {
            // ignore
        }
    }

    // Screen tab selection (0: Channel Guide, 1: Recharge & Payment, 2: Settings)
    var currentTab by remember { mutableStateOf(0) }

    // Translations Dictionary
    val translations = remember {
        mapOf(
            "BN" to mapOf(
                "app_title" to "OneScreen TV",
                "app_subtitle" to "স্মার্ট টিভি এবং ফোন লাইভ ডিস লাইন অ্যাপস",
                "search_placeholder" to "চ্যানেল বা শো খুঁজুন...",
                "all" to "সব",
                "news" to "সংবাদ",
                "ent" to "বিনোদন",
                "movies" to "সিনেমা",
                "sports" to "খেলা",
                "kids" to "কার্টুন",
                "tab_channels" to "লাইভ চ্যানেলসমূহ",
                "tab_recordings" to "রিচার্জ ও পেমেন্ট",
                "tab_settings" to "সেটিংস ও রিমাইন্ডার",
                "live" to "লাইভ সম্প্রচার",
                "upcoming" to "পরবর্তী অনুষ্ঠান",
                "play" to "প্লে করুন",
                "cancel" to "বাতিল করুন",
                "channel_no" to "চ্যানেল নং",
                "playing" to "প্লে হচ্ছে",
                "close_player" to "বন্ধ করুন",
                "favorites" to "পছন্দসমূহ",
                "no_channels" to "কোনো চ্যানেল পাওয়া যায়নি",
                "easy_identify" to "সহজ ভিউ গ্রিড মোড",
                "easy_identify_desc" to "সহজে চ্যানেল সিলেক্ট করার জন্য বড় লোগো এবং নামের গ্রিড দেখান",
                "set_reminder" to "রিমাইন্ডার দিন",
                "reminder_set" to "রিমাইন্ডার সেট করা আছে 🔔",
                "active_reminders" to "আমার সক্রিয় রিমাইন্ডারসমূহ",
                "no_reminders" to "কোনো সক্রিয় রিমাইন্ডার সেট করা নেই",
                "test_notification" to "রিমাইন্ডার টেস্ট",
                "test_noti_desc" to "একটি টেস্ট রিমাইন্ডার নোটিফিকেশন অ্যালার্ট সিমুলেট করুন",
                "reminder_alert_title" to "OneScreen TV রিমাইন্ডার ⏰",
                "reminder_alert_msg" to "আপনার বুকমার্ক করা পছন্দের অনুষ্ঠান এখন শুরু হতে যাচ্ছে!",
                "btn_ok" to "ঠিক আছে",
                "premium_badge" to "🔒 প্রিমিয়াম",
                "free_badge" to "🟢 ফ্রি চ্যানেল",
                "wallet_bal" to "ওয়ালেট ব্যালেন্স",
                "recharge_title" to "মোবাইল ব্যাংকিং রিচার্জ",
                "recharge_bdt" to "টাকা রিচার্জ করুন",
                "subscribe_title" to "মাসিক ৫০ টাকা ডিশ লাইন প্যাকেজ",
                "subscribe_btn" to "প্যাকেজ চালু করুন (৫০ টাকা)",
                "subscribed_msg" to "আপনার ডিশ লাইন সক্রিয় আছে! সারা মাস নিরবচ্ছিন্নভাবে সব চ্যানেল দেখুন।",
                "unsubscribed_msg" to "আপনার কোনো সক্রিয় সাবস্ক্রিপশন নেই। ভারতীয় এবং প্রিমিয়াম চ্যানেলগুলো দেখতে ৫০ টাকা রিচার্জ করে প্যাকেজটি চালু করুন।",
                "active_until" to "মেয়াদ শেষ হবে",
                "premium_alert_title" to "🔒 ভারতীয় প্রিমিয়াম চ্যানেল!",
                "premium_alert_msg" to "এই ভারতীয় চ্যানেলটি দেখার জন্য আপনার ডিশ লাইনের মাসিক ৫০ টাকা সাবস্ক্রিপশন প্রয়োজন। অনুগ্রহ করে ব্যালেন্স রিচার্জ করে প্যাকেজটি চালু করুন।",
                "insufficient_bal" to "দুঃখিত! আপনার ওয়ালেটে পর্যাপ্ত ব্যালেন্স নেই। অনুগ্রহ করে রিচার্জ করুন।",
                "recharge_success" to "রিচার্জ সফল হয়েছে!",
                "subscribe_success" to "ডিশ লাইন সাবস্ক্রিপশন সফলভাবে চালু হয়েছে!",
                "demo_expiry" to "টেস্ট এক্সপায়ারি (সিমুলেশন)"
            ),
            "EN" to mapOf(
                "app_title" to "OneScreen TV",
                "app_subtitle" to "Smart TV & Phone Live Dish Line App",
                "search_placeholder" to "Search channel or show...",
                "all" to "All",
                "news" to "News",
                "ent" to "Entertainment",
                "movies" to "Movies",
                "sports" to "Sports",
                "kids" to "Kids",
                "tab_channels" to "Live Channels",
                "tab_recordings" to "Recharge & Payment",
                "tab_settings" to "Settings & Reminders",
                "live" to "Live Broadcast",
                "upcoming" to "Upcoming Program",
                "play" to "Play Stream",
                "cancel" to "Cancel",
                "channel_no" to "CH No",
                "playing" to "Playing",
                "close_player" to "Close",
                "favorites" to "Favorites",
                "no_channels" to "No channels match your filters",
                "easy_identify" to "Easy Grid View Mode",
                "easy_identify_desc" to "Enable larger channel logos and names for rapid spotting",
                "set_reminder" to "Set Reminder",
                "reminder_set" to "Reminder Set 🔔",
                "active_reminders" to "My Active Reminders",
                "no_reminders" to "No active show reminders set",
                "test_notification" to "Simulate Notification",
                "test_noti_desc" to "Manually trigger a simulated reminder notification alert",
                "reminder_alert_title" to "OneScreen TV Reminder ⏰",
                "reminder_alert_msg" to "Your favored show is about to start soon!",
                "btn_ok" to "OK",
                "premium_badge" to "🔒 Premium",
                "free_badge" to "🟢 Free Channel",
                "wallet_bal" to "Wallet Balance",
                "recharge_title" to "Mobile Banking Recharge",
                "recharge_bdt" to "Recharge Money",
                "subscribe_title" to "Monthly BDT 50 Dish Package",
                "subscribe_btn" to "Activate Package (BDT 50)",
                "subscribed_msg" to "Your dish line is active! Enjoy uninterrupted access to all channels for the entire month.",
                "unsubscribed_msg" to "You have no active subscription. Recharge and activate the BDT 50 monthly package to watch Indian & Premium channels.",
                "active_until" to "Expires on",
                "premium_alert_title" to "🔒 Indian Premium Channel!",
                "premium_alert_msg" to "This Indian channel requires an active BDT 50 monthly subscription. Please recharge your balance to activate.",
                "insufficient_bal" to "Sorry! Insufficient wallet balance. Please recharge your account.",
                "recharge_success" to "Recharge Successful!",
                "subscribe_success" to "Monthly subscription activated successfully!",
                "demo_expiry" to "Force Expire (Simulation)"
            )
        )
    }

    val t = translations[language] ?: translations["EN"]!!

    // Dynamic background colors (Theme.kt already defines MaterialTheme but let's give custom high-end navy/black backdrop)
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0C0C0F), // Pitch dark Charcoal
            Color(0xFF16151A)  // Elegant dark charcoal
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val keyCode = keyEvent.nativeKeyEvent.keyCode
                    when (keyCode) {
                        android.view.KeyEvent.KEYCODE_CHANNEL_UP, android.view.KeyEvent.KEYCODE_PAGE_UP -> {
                            switchChannelRelative(1)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_CHANNEL_DOWN, android.view.KeyEvent.KEYCODE_PAGE_DOWN -> {
                            switchChannelRelative(-1)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_0, android.view.KeyEvent.KEYCODE_NUMPAD_0 -> { numericBuffer += "0"; true }
                        android.view.KeyEvent.KEYCODE_1, android.view.KeyEvent.KEYCODE_NUMPAD_1 -> { numericBuffer += "1"; true }
                        android.view.KeyEvent.KEYCODE_2, android.view.KeyEvent.KEYCODE_NUMPAD_2 -> { numericBuffer += "2"; true }
                        android.view.KeyEvent.KEYCODE_3, android.view.KeyEvent.KEYCODE_NUMPAD_3 -> { numericBuffer += "3"; true }
                        android.view.KeyEvent.KEYCODE_4, android.view.KeyEvent.KEYCODE_NUMPAD_4 -> { numericBuffer += "4"; true }
                        android.view.KeyEvent.KEYCODE_5, android.view.KeyEvent.KEYCODE_NUMPAD_5 -> { numericBuffer += "5"; true }
                        android.view.KeyEvent.KEYCODE_6, android.view.KeyEvent.KEYCODE_NUMPAD_6 -> { numericBuffer += "6"; true }
                        android.view.KeyEvent.KEYCODE_7, android.view.KeyEvent.KEYCODE_NUMPAD_7 -> { numericBuffer += "7"; true }
                        android.view.KeyEvent.KEYCODE_8, android.view.KeyEvent.KEYCODE_NUMPAD_8 -> { numericBuffer += "8"; true }
                        android.view.KeyEvent.KEYCODE_9, android.view.KeyEvent.KEYCODE_NUMPAD_9 -> { numericBuffer += "9"; true }
                        
                        android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                            if (activeVideoPlaying != null) {
                                switchChannelRelative(-1)
                                true
                            } else {
                                false
                            }
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (activeVideoPlaying != null) {
                                switchChannelRelative(1)
                                true
                            } else {
                                false
                            }
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (activeVideoPlaying != null) {
                                seekPlaybackRelative(-0.05f)
                                true
                            } else {
                                false
                            }
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (activeVideoPlaying != null) {
                                seekPlaybackRelative(0.05f)
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // Header Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t["app_title"] ?: "",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE6E1E5)
                    )
                    Text(
                        text = t["app_subtitle"] ?: "",
                        fontSize = 12.sp,
                        color = Color(0xFF938F99)
                    )
                }

                // Language Toggle Button
                IconButton(
                    onClick = { viewModel.toggleLanguage() },
                    modifier = Modifier
                        .testTag("lang_toggle")
                        .background(Color(0xFF1C1B1F), CircleShape)
                        .border(BorderStroke(1.dp, Color(0xFF49454F)), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = "Change Language",
                        tint = Color(0xFFD0BCFF)
                    )
                }
            }

            // Tabs (Channels Guide vs Recharge & Payment vs Settings)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1C1B1F))
                    .border(BorderStroke(1.dp, Color(0xFF49454F)), RoundedCornerShape(12.dp)),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                var tab0Focused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(firstTabFocusRequester)
                        .onFocusChanged { tab0Focused = it.isFocused }
                        .focusable()
                        .clickable { currentTab = 0 }
                        .background(if (currentTab == 0) Color(0xFF381E72) else Color.Transparent)
                        .border(
                            width = if (tab0Focused) 2.dp else 0.dp,
                            color = if (tab0Focused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(vertical = 12.dp)
                        .testTag("tab_all_channels"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t["tab_channels"] ?: "",
                        color = if (currentTab == 0) Color(0xFFD0BCFF) else Color(0xFF938F99),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                var tab1Focused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { tab1Focused = it.isFocused }
                        .focusable()
                        .clickable { currentTab = 1 }
                        .background(if (currentTab == 1) Color(0xFF381E72) else Color.Transparent)
                        .border(
                            width = if (tab1Focused) 2.dp else 0.dp,
                            color = if (tab1Focused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(vertical = 12.dp)
                        .testTag("tab_recordings_library"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t["tab_recordings"] ?: "",
                        color = if (currentTab == 1) Color(0xFFD0BCFF) else Color(0xFF938F99),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                var tab2Focused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { tab2Focused = it.isFocused }
                        .focusable()
                        .clickable { currentTab = 2 }
                        .background(if (currentTab == 2) Color(0xFF381E72) else Color.Transparent)
                        .border(
                            width = if (tab2Focused) 2.dp else 0.dp,
                            color = if (tab2Focused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(vertical = 12.dp)
                        .testTag("tab_settings"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t["tab_settings"] ?: "",
                        color = if (currentTab == 2) Color(0xFFD0BCFF) else Color(0xFF938F99),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            // Tab contents
            when (currentTab) {
                0 -> {
                    // Channel Guide Screen
                    ChannelGuideSection(
                        viewModel = viewModel,
                        channels = channels,
                        selectedChannelId = selectedChannelId,
                        selectedCategory = selectedCategory,
                        searchQuery = searchQuery,
                        programs = programs,
                        recordings = recordings,
                        t = t,
                        language = language,
                        easyIdentifyMode = easyIdentifyMode,
                        reminders = reminders
                    )
                }
                1 -> {
                    // Payment Section
                    PaymentSection(
                        viewModel = viewModel,
                        t = t,
                        language = language
                    )
                }
                2 -> {
                    // Settings Screen
                    SettingsSection(
                        viewModel = viewModel,
                        easyIdentifyMode = easyIdentifyMode,
                        selectedStorage = selectedStorage,
                        reminders = reminders,
                        t = t
                    )
                }
            }
        }

        // Alarm / Reminder Notification Pop-up
        activeNotification?.let { noti ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissNotification() },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = "Alert", tint = Color(0xFFD0BCFF))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(t["reminder_alert_title"] ?: "Reminder", color = Color(0xFFE6E1E5), fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column {
                        Text(
                            text = "${t["reminder_alert_msg"] ?: ""}\n",
                            color = Color(0xFF938F99),
                            fontSize = 13.sp
                        )
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2A31)),
                            border = BorderStroke(1.dp, Color(0xFF49454F)),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(noti.programTitle, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(noti.channelName, color = Color(0xFFD0BCFF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.dismissNotification() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF381E72), contentColor = Color(0xFFD0BCFF))
                    ) {
                        Text(t["btn_ok"] ?: "OK")
                    }
                },
                containerColor = Color(0xFF1C1B1F),
                textContentColor = Color(0xFFE6E1E5)
            )
        }

        // Overlay simulated Video Player sheet
        AnimatedVisibility(
            visible = activeVideoPlaying != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            activeVideoPlaying?.let { video ->
                val playingChannel = allChannels.find { it.id == video.channelId }
                SimulatedVideoPlayer(
                    recording = video,
                    channel = playingChannel,
                    progress = playbackProgress,
                    timeLabel = playbackTimeLabel,
                    t = t,
                    language = language,
                    onSeek = { viewModel.seekPlayback(it) },
                    onClose = { viewModel.stopPlayback() }
                )
            }
        }

        // Tuning Overlay Indicator
        tuningMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1B1F)),
                    border = BorderStroke(2.dp, Color(0xFFD0BCFF)),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 320.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFFD0BCFF),
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp
                        )
                        Text(
                            text = msg,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelGuideSection(
    viewModel: DishViewModel,
    channels: List<ChannelEntity>,
    selectedChannelId: Int?,
    selectedCategory: String,
    searchQuery: String,
    programs: List<ProgramEntity>,
    recordings: List<RecordingEntity>,
    t: Map<String, String>,
    language: String,
    easyIdentifyMode: Boolean,
    reminders: List<ReminderEntity>
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Search Bar
        var isSearchFocused by remember { mutableStateOf(false) }
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            placeholder = { Text(t["search_placeholder"] ?: "", color = Color(0xFF938F99)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF938F99)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFD0BCFF),
                unfocusedBorderColor = Color(0xFF49454F),
                focusedContainerColor = Color(0xFF1C1B1F),
                unfocusedContainerColor = Color(0xFF1C1B1F),
                focusedTextColor = Color(0xFFE6E1E5),
                unfocusedTextColor = Color(0xFFE6E1E5)
            ),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .onFocusChanged { isSearchFocused = it.isFocused }
                .border(
                    width = if (isSearchFocused) 2.dp else 0.dp,
                    color = if (isSearchFocused) Color.White else Color.Transparent,
                    shape = RoundedCornerShape(4.dp)
                )
                .testTag("search_input")
        )

        // Categories list
        val categories = if (language == "BN") {
            listOf("সব", "সংবাদ", "বিনোদন", "সিনেমা", "খেলা", "কার্টুন")
        } else {
            listOf("All", "News", "Entertainment", "Movies", "Sports", "Kids")
        }
        
        // Map category inputs safely to DB tags
        val categoryMap = mapOf(
            "সব" to "All", "সংবাদ" to "News", "বিনোদন" to "Entertainment",
            "সিনেমা" to "Movies", "খেলা" to "Sports", "কার্টুন" to "Kids",
            "All" to "All", "News" to "News", "Entertainment" to "Entertainment",
            "Movies" to "Movies", "Sports" to "Sports", "Kids" to "Kids"
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                val normalizedCat = categoryMap[cat] ?: "All"
                val isSelected = selectedCategory == normalizedCat
                var isChipFocused by remember { mutableStateOf(false) }
                
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectCategory(normalizedCat) },
                    label = { Text(cat, fontWeight = FontWeight.SemiBold) },
                    border = BorderStroke(
                        width = if (isChipFocused) 2.dp else 1.dp,
                        color = if (isChipFocused) Color.White else (if (isSelected) Color(0xFFD0BCFF) else Color(0xFF49454F))
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFD0BCFF),
                        selectedLabelColor = Color(0xFF381E72),
                        containerColor = Color(0xFF1C1B1F),
                        labelColor = Color(0xFFE6E1E5)
                    ),
                    modifier = Modifier
                        .onFocusChanged { isChipFocused = it.isFocused }
                        .testTag("category_chip_${normalizedCat}")
                )
            }
        }

        // Two-Pane Responsive Layout: Left list of Channels, Right details & programs
        Row(modifier = Modifier.fillMaxSize()) {
            // Left: Channels List (take 42% width)
            Box(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
            ) {
                if (easyIdentifyMode) {
                    // Grid Layout of Channels for Easy Identification
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(channels) { channel ->
                            val isSelected = channel.id == selectedChannelId
                            var cardFocused by remember { mutableStateOf(false) }
                            val cardBg = if (isSelected) Color(0xFF381E72) else Color(0xFF1C1B1F)
                            val cardBorder = if (cardFocused) {
                                BorderStroke(2.5.dp, Color.White)
                            } else if (isSelected) {
                                BorderStroke(1.2.dp, Color(0xFFD0BCFF))
                            } else {
                                BorderStroke(1.dp, Color(0xFF49454F))
                            }
                            val isPremium = viewModel.isPremiumChannel(channel.id)

                            Box(modifier = Modifier.fillMaxWidth()) {
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = cardBg),
                                    border = cardBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { cardFocused = it.isFocused }
                                        .focusable()
                                        .clickable { viewModel.selectChannel(channel.id) }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        // Large Channel Logo badge
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color(0xFFD0BCFF) else Color(0xFF0C0C0F)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(channel.logoEmoji, fontSize = 24.sp)
                                        }
                                        
                                        Spacer(modifier = Modifier.height(6.dp))
                                        
                                        Text(
                                            text = channel.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color(0xFFD0BCFF) else Color(0xFFE6E1E5),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${t["channel_no"]}: ${channel.channelNumber}",
                                            fontSize = 9.sp,
                                            color = if (isSelected) Color(0xFFE6E1E5).copy(alpha = 0.8f) else Color(0xFF938F99)
                                        )
                                    }
                                }

                                if (isPremium) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .background(Color(0xFFEF4444).copy(alpha = 0.95f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(t["premium_badge"] ?: "🔒 IND", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Classic List Layout of Channels
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(channels) { channel ->
                            val isSelected = channel.id == selectedChannelId
                            var cardFocused by remember { mutableStateOf(false) }
                            val cardBg = if (isSelected) Color(0xFF381E72) else Color(0xFF1C1B1F)
                            val cardBorder = if (cardFocused) {
                                BorderStroke(2.5.dp, Color.White)
                            } else if (isSelected) {
                                BorderStroke(1.2.dp, Color(0xFFD0BCFF))
                            } else {
                                BorderStroke(1.dp, Color(0xFF49454F))
                            }
                            val isPremium = viewModel.isPremiumChannel(channel.id)
                            
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = cardBg),
                                border = cardBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { cardFocused = it.isFocused }
                                    .focusable()
                                    .clickable { viewModel.selectChannel(channel.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Channel Logo badge
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color(0xFFD0BCFF) else Color(0xFF0C0C0F)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(channel.logoEmoji, fontSize = 20.sp)
                                    }
                                    
                                    Spacer(modifier = Modifier.width(8.dp))
                                    
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = channel.name,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color(0xFFD0BCFF) else Color(0xFFE6E1E5),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isPremium) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color(0xFFEF4444).copy(alpha = 0.9f), RoundedCornerShape(3.dp))
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Text(t["premium_badge"] ?: "🔒 IND", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${t["channel_no"]}: ${channel.channelNumber}",
                                            fontSize = 10.sp,
                                            color = if (isSelected) Color(0xFFE6E1E5).copy(alpha = 0.8f) else Color(0xFF938F99)
                                        )
                                    }
                                    
                                    IconButton(
                                        onClick = { viewModel.toggleFavorite(channel.id, !channel.isFavorite) },
                                        modifier = Modifier
                                            .size(24.dp)
                                            .testTag("fav_button_${channel.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (channel.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = if (channel.isFavorite) Color(0xFFEF4444) else Color(0xFF938F99),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Right: Programs/Schedules details
            val currentChannel = channels.find { it.id == selectedChannelId }
            Box(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1C1B1F))
                    .border(BorderStroke(1.dp, Color(0xFF49454F)), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                if (currentChannel == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Select a channel", color = Color(0xFF938F99), fontSize = 14.sp)
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Title of Selected Channel
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Text(currentChannel.logoEmoji, fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = currentChannel.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE6E1E5)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${t["channel_no"]} ${currentChannel.channelNumber} | ${currentChannel.category}",
                                        fontSize = 11.sp,
                                        color = Color(0xFF938F99)
                                    )
                                    // High Quality Badge
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFF381E72), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = currentChannel.quality,
                                            color = Color(0xFFD0BCFF),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    // Noise-Free Badge
                                    if (currentChannel.isNoiseFree) {
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFF0F3E2E), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = if (language == "BN") "কোলাহল-মুক্ত" else "Noise-Free",
                                                color = Color(0xFF4ADE80),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Programs List
                        val isSubscribed by viewModel.isSubscribed.collectAsStateWithLifecycle()
                        var showPremiumAlertForChannel by remember { mutableStateOf<ChannelEntity?>(null) }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(programs) { program ->
                                val hasReminder = reminders.any { it.id == program.id }
                                ProgramCard(
                                    program = program,
                                    channel = currentChannel,
                                    isReminderSet = hasReminder,
                                    isSubscribed = isSubscribed,
                                    viewModel = viewModel,
                                    t = t,
                                    language = language,
                                    onPlayLive = { viewModel.playLiveProgram(program, currentChannel) },
                                    onToggleReminder = {
                                        if (hasReminder) {
                                            viewModel.removeReminder(program.id)
                                        } else {
                                            viewModel.addReminder(program, currentChannel)
                                        }
                                    },
                                    onShowPremiumAlert = { showPremiumAlertForChannel = currentChannel }
                                )
                            }
                        }

                        // Premium Block Alert Dialog
                        showPremiumAlertForChannel?.let { ch ->
                            AlertDialog(
                                onDismissRequest = { showPremiumAlertForChannel = null },
                                title = {
                                    Text(
                                        text = t["premium_alert_title"] ?: "Premium Channel",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                text = {
                                    Text(
                                        text = t["premium_alert_msg"] ?: "Requires subscription",
                                        color = Color(0xFF938F99),
                                        fontSize = 13.sp
                                    )
                                },
                                confirmButton = {
                                    var btnFocused by remember { mutableStateOf(false) }
                                    Button(
                                        onClick = { showPremiumAlertForChannel = null },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF381E72)),
                                        modifier = Modifier
                                            .onFocusChanged { btnFocused = it.isFocused }
                                            .border(
                                                width = if (btnFocused) 2.dp else 0.dp,
                                                color = if (btnFocused) Color.White else Color.Transparent,
                                                shape = RoundedCornerShape(100)
                                            )
                                    ) {
                                        Text(text = t["btn_ok"] ?: "OK", color = Color.White)
                                    }
                                },
                                containerColor = Color(0xFF1C1B1F)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProgramCard(
    program: ProgramEntity,
    channel: ChannelEntity,
    isReminderSet: Boolean,
    isSubscribed: Boolean,
    viewModel: DishViewModel,
    t: Map<String, String>,
    language: String,
    onPlayLive: () -> Unit,
    onToggleReminder: () -> Unit,
    onShowPremiumAlert: () -> Unit
) {
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val startTimeStr = timeFormat.format(Date(program.startTime))
    val endTimeStr = timeFormat.format(Date(program.endTime))

    val isPremium = viewModel.isPremiumChannel(channel.id)
    val cardBorderColor = if (program.isLive) Color(0xFFEF4444) else Color(0xFF49454F)
    val cardBg = Color(0xFF1C1B1F)

    var cardFocused by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(
            width = if (cardFocused) 2.5.dp else 1.dp,
            color = if (cardFocused) Color.White else cardBorderColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { cardFocused = it.isFocused }
            .focusable()
            .clickable {
                if (program.isLive) {
                    if (!isPremium || isSubscribed) {
                        onPlayLive()
                    } else {
                        onShowPremiumAlert()
                    }
                } else {
                    onToggleReminder()
                }
            }
            .drawBehind {
                if (program.isLive) {
                    drawRoundRect(
                        color = Color(0xFFEF4444).copy(alpha = 0.08f),
                        size = size,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
                    )
                }
            }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Live/Upcoming badge + Time
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (program.isLive) Color(0xFFEF4444) else Color(0xFF938F99))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (program.isLive) (t["live"] ?: "") else (t["upcoming"] ?: ""),
                        color = if (program.isLive) Color(0xFFD0BCFF) else Color(0xFF938F99),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Text(
                    text = "$startTimeStr - $endTimeStr",
                    fontSize = 10.sp,
                    color = Color(0xFF938F99)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = program.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = program.description,
                color = Color(0xFF938F99),
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Action Button
            if (program.isLive) {
                var btnFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        if (!isPremium || isSubscribed) {
                            onPlayLive()
                        } else {
                            onShowPremiumAlert()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPremium && !isSubscribed) Color(0xFF3B1219) else Color(0xFF0F3E2E),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .onFocusChanged { btnFocused = it.isFocused }
                        .border(
                            width = if (btnFocused) 2.dp else 0.dp,
                            color = if (btnFocused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(100)
                        )
                        .testTag("watch_live_button_${program.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isPremium && !isSubscribed) "🔒 IND - ${t["premium_badge"]}" else "▶️ " + (if (language == "BN") "সরাসরি দেখুন" else "Watch Live Stream"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            } else {
                var btnFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onToggleReminder,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isReminderSet) Color(0xFF0F3E2E) else Color(0xFF1E1B24),
                        contentColor = if (isReminderSet) Color(0xFF4ADE80) else Color(0xFFD0BCFF)
                    ),
                    border = BorderStroke(1.dp, if (isReminderSet) Color(0xFF065F46) else Color(0xFF49454F)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .onFocusChanged { btnFocused = it.isFocused }
                        .border(
                            width = if (btnFocused) 2.dp else 0.dp,
                            color = if (btnFocused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(100)
                        )
                        .testTag("reminder_button_${program.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isReminderSet) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                            contentDescription = "Reminder icon",
                            tint = if (isReminderSet) Color(0xFF4ADE80) else Color(0xFFD0BCFF),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isReminderSet) (if (language == "BN") "রিমাইন্ডার সেট করা আছে" else "Reminder Active 🔔") else (t["set_reminder"] ?: "Set Reminder"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isReminderSet) Color(0xFF4ADE80) else Color(0xFFD0BCFF)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentSection(
    viewModel: DishViewModel,
    t: Map<String, String>,
    language: String
) {
    val walletBalance by viewModel.walletBalance.collectAsStateWithLifecycle()
    val isSubscribed by viewModel.isSubscribed.collectAsStateWithLifecycle()
    val subscriptionExpiry by viewModel.subscriptionExpiry.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    var showRechargeDialog by remember { mutableStateOf(false) }
    var selectedPaymentMethod by remember { mutableStateOf("") } // "bKash", "Nagad", "Rocket", "Card"
    var rechargeAmountInput by remember { mutableStateOf("100") }
    var processingPayment by remember { mutableStateOf(false) }

    var alertMessage by remember { mutableStateOf<String?>(null) }
    var alertTitle by remember { mutableStateOf("") }

    val expiryDateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val expiryStr = if (subscriptionExpiry > 0) expiryDateFormat.format(Date(subscriptionExpiry)) else ""

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Subscription Card
        item {
            var isFocused by remember { mutableStateOf(false) }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSubscribed) Color(0xFF0F3E2E) else Color(0xFF2C191D)
                ),
                border = BorderStroke(
                    width = if (isFocused) 3.dp else 1.dp,
                    color = if (isFocused) Color.White else (if (isSubscribed) Color(0xFF10B981) else Color(0xFFEF4444))
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
                    .focusable()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = t["subscribe_title"] ?: "Monthly Dish Package",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Box(
                            modifier = Modifier
                                .background(
                                    if (isSubscribed) Color(0xFF10B981) else Color(0xFFEF4444),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isSubscribed) (if (language == "BN") "সক্রিয়" else "ACTIVE") else (if (language == "BN") "মেয়াদোত্তীর্ণ" else "EXPIRED"),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isSubscribed) (t["subscribed_msg"] ?: "") else (t["unsubscribed_msg"] ?: ""),
                        color = Color(0xFFE6E1E5),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )

                    if (isSubscribed && subscriptionExpiry > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "📅 ${t["active_until"]}: $expiryStr",
                            color = Color(0xFF4ADE80),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 2. Account & Wallet Balance Card
        item {
            var isFocused by remember { mutableStateOf(false) }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B24)),
                border = BorderStroke(
                    width = if (isFocused) 3.dp else 1.dp,
                    color = if (isFocused) Color.White else Color(0xFF381E72)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
                    .focusable()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = t["wallet_bal"] ?: "Wallet Balance",
                            color = Color(0xFF938F99),
                            fontSize = 13.sp
                        )
                        Text(
                            text = "৳ $walletBalance",
                            color = Color(0xFFD0BCFF),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Recharge Trigger Button
                        var btnFocused by remember { mutableStateOf(false) }
                        Button(
                            onClick = { showRechargeDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF381E72)),
                            modifier = Modifier
                                .onFocusChanged { btnFocused = it.isFocused }
                                .border(
                                    width = if (btnFocused) 2.5.dp else 0.dp,
                                    color = if (btnFocused) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(100)
                                )
                                .testTag("payment_recharge_button")
                        ) {
                            Text(text = if (language == "BN") "রিচার্জ ৳" else "Recharge ৳", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Subscription Trigger Button (If not subscribed)
        if (!isSubscribed) {
            item {
                var isFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        if (walletBalance >= 50) {
                            viewModel.subscribeMonthly()
                            alertTitle = if (language == "BN") "সফল!" else "Success!"
                            alertMessage = t["subscribe_success"]
                        } else {
                            alertTitle = if (language == "BN") "ব্যালেন্স অপর্যাপ্ত!" else "Insufficient Balance!"
                            alertMessage = t["insufficient_bal"]
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .onFocusChanged { isFocused = it.isFocused }
                        .border(
                            width = if (isFocused) 3.dp else 0.dp,
                            color = if (isFocused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(100)
                        )
                        .testTag("subscribe_trigger_button")
                ) {
                    Text(
                        text = t["subscribe_btn"] ?: "Activate Package",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // 4. Demo simulation utilities
        item {
            var isFocused by remember { mutableStateOf(false) }
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141318)),
                border = BorderStroke(1.dp, Color(0xFF2C2A30)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (language == "BN") "পরীক্ষামূলক মোড (Testing Utilities)" else "Simulation & Testing Tools",
                        color = Color(0xFF938F99),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.simulateExpiry() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF322F37)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .border(
                                width = if (isFocused) 2.5.dp else 0.dp,
                                color = if (isFocused) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(100)
                            )
                            .testTag("simulate_expiry_button")
                    ) {
                        Text(text = t["demo_expiry"] ?: "Force Expire", color = Color(0xFFEF4444), fontSize = 12.sp)
                    }
                }
            }
        }
    }

    // Recharge Dialog (bKash/Nagad Simulated System)
    if (showRechargeDialog) {
        AlertDialog(
            onDismissRequest = { if (!processingPayment) showRechargeDialog = false },
            title = {
                Text(
                    text = t["recharge_title"] ?: "Recharge Wallet",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = t["recharge_bdt"] ?: "Select a payment method and recharge",
                        color = Color(0xFF938F99),
                        fontSize = 12.sp
                    )

                    // Payment Method Selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("bKash", "👛 bKash", Color(0xFFE2125B)),
                            Triple("Nagad", "🔥 Nagad", Color(0xFFF15A22)),
                            Triple("Rocket", "🚀 Rocket", Color(0xFF8C3494)),
                            Triple("Card", "💳 Card", Color(0xFF00579F))
                        ).forEach { (id, label, color) ->
                            var isMethodFocused by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedPaymentMethod == id) color else Color(0xFF2C2830))
                                    .border(
                                        width = if (isMethodFocused) 2.5.dp else (if (selectedPaymentMethod == id) 1.5.dp else 1.dp),
                                        color = if (isMethodFocused) Color.White else (if (selectedPaymentMethod == id) Color.White else Color(0xFF49454F)),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedPaymentMethod = id }
                                    .onFocusChanged { isMethodFocused = it.isFocused }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Predefined amounts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("50", "100", "200", "500").forEach { amount ->
                            var isAmtFocused by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (rechargeAmountInput == amount) Color(0xFF381E72) else Color(0xFF1C1B1F))
                                    .border(
                                        width = if (isAmtFocused) 2.5.dp else 1.dp,
                                        color = if (isAmtFocused) Color.White else (if (rechargeAmountInput == amount) Color(0xFFD0BCFF) else Color(0xFF49454F)),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { rechargeAmountInput = amount }
                                    .onFocusChanged { isAmtFocused = it.isFocused }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "৳$amount",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rechargeAmountInput == amount) Color(0xFFD0BCFF) else Color(0xFF938F99)
                                )
                            }
                        }
                    }

                    // Custom Input Field
                    var isInputFocused by remember { mutableStateOf(false) }
                    OutlinedTextField(
                        value = rechargeAmountInput,
                        onValueChange = { rechargeAmountInput = it.filter { char -> char.isDigit() } },
                        label = { Text(if (language == "BN") "কাস্টম পরিমাণ (৳)" else "Custom Amount (৳)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFD0BCFF),
                            unfocusedBorderColor = Color(0xFF49454F),
                            focusedLabelColor = Color(0xFFD0BCFF),
                            unfocusedLabelColor = Color(0xFF938F99)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isInputFocused = it.isFocused }
                            .border(
                                width = if (isInputFocused) 2.dp else 0.dp,
                                color = if (isInputFocused) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(4.dp)
                            )
                    )

                    if (processingPayment) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = Color(0xFFD0BCFF), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (language == "BN") "পেমেন্ট প্রসেসিং হচ্ছে..." else "Processing Payment...",
                                color = Color(0xFFD0BCFF),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                var confirmFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        if (selectedPaymentMethod.isEmpty()) {
                            // select a method first
                            selectedPaymentMethod = "bKash"
                        }
                        val rechargeAmt = rechargeAmountInput.toIntOrNull() ?: 100
                        processingPayment = true
                        coroutineScope.launch {
                            delay(2000) // beautiful simulated network delay
                            viewModel.rechargeWallet(rechargeAmt)
                            processingPayment = false
                            showRechargeDialog = false
                            alertTitle = if (language == "BN") "রিচার্জ সফল!" else "Recharge Successful!"
                            alertMessage = "${t["recharge_success"]} ৳$rechargeAmt added via $selectedPaymentMethod."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF381E72)),
                    enabled = !processingPayment,
                    modifier = Modifier
                        .onFocusChanged { confirmFocused = it.isFocused }
                        .border(
                            width = if (confirmFocused) 2.5.dp else 0.dp,
                            color = if (confirmFocused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(100)
                        )
                ) {
                    Text(text = if (language == "BN") "নিশ্চিত করুন" else "Confirm", color = Color.White)
                }
            },
            dismissButton = {
                var dismissFocused by remember { mutableStateOf(false) }
                TextButton(
                    onClick = { showRechargeDialog = false },
                    enabled = !processingPayment,
                    modifier = Modifier
                        .onFocusChanged { dismissFocused = it.isFocused }
                        .border(
                            width = if (dismissFocused) 2.5.dp else 0.dp,
                            color = if (dismissFocused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(100)
                        )
                ) {
                    Text(text = t["cancel"] ?: "Cancel", color = Color(0xFF938F99))
                }
            },
            containerColor = Color(0xFF1C1B1F),
            textContentColor = Color(0xFFE6E1E5)
        )
    }

    // Success / Informational Dialog
    alertMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { alertMessage = null },
            title = { Text(text = alertTitle, color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(text = msg, color = Color(0xFF938F99), fontSize = 13.sp) },
            confirmButton = {
                var okFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = { alertMessage = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF381E72)),
                    modifier = Modifier
                        .onFocusChanged { okFocused = it.isFocused }
                        .border(
                            width = if (okFocused) 2.5.dp else 0.dp,
                            color = if (okFocused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(100)
                        )
                ) {
                    Text(text = t["btn_ok"] ?: "OK", color = Color.White)
                }
            },
            containerColor = Color(0xFF1C1B1F)
        )
    }
}

@Composable
fun RecordingGridItem(
    rec: RecordingEntity,
    t: Map<String, String>,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    // Dynamic thumbnails gradient based on index
    val gradients = listOf(
        Brush.linearGradient(colors = listOf(Color(0xFFF43F5E), Color(0xFFFB7185))), // Rose
        Brush.linearGradient(colors = listOf(Color(0xFF3B82F6), Color(0xFF60A5FA))), // Blue
        Brush.linearGradient(colors = listOf(Color(0xFF10B981), Color(0xFF34D399))), // Emerald
        Brush.linearGradient(colors = listOf(Color(0xFF8B5CF6), Color(0xFFA78BFA))), // Violet
        Brush.linearGradient(colors = listOf(Color(0xFFF59E0B), Color(0xFFFBBF24)))  // Amber
    )
    val chosenBrush = gradients[rec.thumbnailGradientIndex % gradients.size]

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1B1F)),
        border = BorderStroke(1.dp, Color(0xFF49454F)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // Simulated Thumbnail Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(chosenBrush),
                contentAlignment = Alignment.Center
            ) {
                // Storage Type Badge (Cloud vs Local)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (rec.storageType == "CLOUD") "☁️ CLOUD" else "📱 LOCAL",
                        color = if (rec.storageType == "CLOUD") Color(0xFF818CF8) else Color(0xFF34D399),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Static television static effect or play icon
                if (rec.status == "RECORDING") {
                    Row(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pulseAlpha by rememberInfiniteTransition().animateFloat(
                            initialValue = 1.0f,
                            targetValue = 0.2f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000),
                                repeatMode = RepeatMode.Reverse
                            )
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444).copy(alpha = pulseAlpha))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("REC", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    IconButton(
                        onClick = onPlay,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .testTag("play_button_${rec.id}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                    }
                }
            }

            // Info details
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = rec.programTitle,
                    color = Color(0xFFE6E1E5),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Text(
                    text = rec.channelName,
                    color = Color(0xFF938F99),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Status or size progress
                if (rec.status == "RECORDING") {
                    Column {
                        LinearProgressIndicator(
                            progress = { rec.progress },
                            color = Color(0xFFEF4444),
                            trackColor = Color(0xFF49454F),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${(rec.progress * 100).toInt()}%", color = Color(0xFFEF4444), fontSize = 9.sp)
                            Text(String.format("%.1f MB", rec.fileSizeMb), color = Color(0xFF938F99), fontSize = 9.sp)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format("%.1f MB", rec.fileSizeMb),
                            color = Color(0xFF4ADE80),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFF938F99), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScheduledRecordListItem(
    sched: RecordingEntity,
    t: Map<String, String>,
    onStartTest: () -> Unit,
    onCancel: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1B1F)),
        border = BorderStroke(1.dp, Color(0xFF49454F)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Scheduled icon",
                        tint = Color(0xFFD0BCFF),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = sched.channelName,
                        color = Color(0xFFD0BCFF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = sched.programTitle,
                    color = Color(0xFFE6E1E5),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStartTest,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0F3E2E),
                        contentColor = Color(0xFF4ADE80)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF065F46)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(t["force_start"] ?: "Live Start", fontSize = 9.sp, color = Color(0xFF4ADE80))
                }

                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF381E72),
                        contentColor = Color(0xFFD0BCFF)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF49454F)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(t["cancel"] ?: "Cancel", fontSize = 9.sp, color = Color(0xFFD0BCFF))
                }
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun Media3VideoPlayer(
    streamUrl: String,
    modifier: Modifier = Modifier,
    onVideoError: (String) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    val exoPlayer = remember {
        androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }
    
    LaunchedEffect(streamUrl) {
        if (streamUrl.isNotEmpty()) {
            try {
                val mediaItem = androidx.media3.common.MediaItem.fromUri(streamUrl)
                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.prepare()
            } catch (e: Exception) {
                onVideoError(e.localizedMessage ?: "Preparation error")
            }
        }
    }
    
    DisposableEffect(exoPlayer) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                onVideoError(error.localizedMessage ?: "Playback error")
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }
    
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            androidx.media3.ui.PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
                resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                setBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        modifier = modifier
    )
}

@Composable
fun SimulatedVideoPlayer(
    recording: RecordingEntity,
    channel: ChannelEntity?,
    progress: Float,
    timeLabel: String,
    t: Map<String, String>,
    language: String,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit
) {
    var isFullScreen by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    
    val waveTransition = rememberInfiniteTransition()
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2000),
            repeatMode = RepeatMode.Restart
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f)),
        contentAlignment = Alignment.Center
    ) {
        val containerModifier = if (isFullScreen) {
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        } else {
            Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1C1B1F))
                .border(BorderStroke(1.dp, Color(0xFF49454F)), RoundedCornerShape(16.dp))
                .padding(16.dp)
        }

        Column(
            modifier = containerModifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Player Top Header
            if (!isFullScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${t["playing"] ?: "Playing"}: ${recording.programTitle}",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE6E1E5),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = recording.channelName,
                            color = Color(0xFF938F99),
                            fontSize = 11.sp
                        )
                    }
                    
                    var isCloseFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .onFocusChanged { isCloseFocused = it.isFocused }
                            .focusable()
                            .border(
                                width = if (isCloseFocused) 2.dp else 0.dp,
                                color = if (isCloseFocused) Color.White else Color.Transparent,
                                shape = CircleShape
                            )
                            .testTag("stop_player_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Player", tint = Color(0xFF938F99))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Video Stream Render Box
            val videoBoxModifier = if (isFullScreen) {
                Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(BorderStroke(1.dp, Color(0xFF49454F)), RoundedCornerShape(8.dp))
                    .background(Color.Black)
            }

            Box(
                modifier = videoBoxModifier,
                contentAlignment = Alignment.Center
            ) {
                val hasRealStream = channel != null && channel.streamUrl.isNotEmpty() && channel.streamUrl.startsWith("http")
                
                if (hasRealStream && playbackError == null) {
                    // Actual streaming Media3 ExoPlayer
                    Media3VideoPlayer(
                        streamUrl = channel!!.streamUrl,
                        modifier = Modifier.fillMaxSize(),
                        onVideoError = { error ->
                            playbackError = error
                        }
                    )
                } else {
                    // Fallback gorgeous wave Canvas
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height
                        val centerY = height / 2f
                        
                        val path = Path()
                        path.moveTo(0f, centerY)
                        for (x in 0..width.toInt() step 5) {
                            val radians = (x / width) * 4 * Math.PI.toFloat() + wavePhase
                            val y = centerY + Math.sin(radians.toDouble()).toFloat() * 40f
                            path.lineTo(x.toFloat(), y)
                        }
                        
                        drawPath(
                            path = path,
                            color = Color(0xFFD0BCFF),
                            style = Stroke(width = 4.dp.toPx())
                        )

                        val path2 = Path()
                        path2.moveTo(0f, centerY)
                        for (x in 0..width.toInt() step 5) {
                            val radians = (x / width) * 3 * Math.PI.toFloat() - wavePhase
                            val y = centerY + Math.cos(radians.toDouble()).toFloat() * 25f
                            path2.lineTo(x.toFloat(), y)
                        }
                        
                        drawPath(
                            path = path2,
                            color = Color(0xFF8B5CF6),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    // Diagnostic feedback overlays for falling back
                    if (playbackError != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("⚠️ Stream Playback Failure", color = Color(0xFFEF4444), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(playbackError!!, color = Color(0xFFE6E1E5), fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Falling back to local simulated stream", color = Color(0xFF938F99), fontSize = 8.sp)
                            }
                        }
                    }
                }

                // Top Start Badge: Stream Quality Info
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color(0xFF381E72), RoundedCornerShape(4.dp))
                        .border(BorderStroke(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.5f)), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (channel != null) "📺 ${channel.quality}" else "MOCK STREAM",
                        color = Color(0xFFD0BCFF),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Top End Badge: Noise-Free / Low Latency Secure Stream Indicator
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(Color(0xFF0F3E2E), RoundedCornerShape(4.dp))
                        .border(BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.5f)), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "🛡️ " + (if (language == "BN") "কোলাহল-মুক্ত লাইভ" else "Noise-Free Live"),
                        color = Color(0xFF4ADE80),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Bottom Overlay representing CDN Stream URL playing in real-time
                if (channel != null && channel.streamUrl.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(vertical = 4.dp, horizontal = 8.dp)
                    ) {
                        Text(
                            text = "URL: ${channel.streamUrl}",
                            color = Color(0xFF34D399),
                            fontSize = 7.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }

            if (!isFullScreen) {
                Spacer(modifier = Modifier.height(12.dp))

                // Player Stream Optimization Details Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2A31)),
                    border = BorderStroke(1.dp, Color(0xFF49454F)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (language == "BN") "⚡ স্ট্রিম অপ্টিমাইজেশন তথ্য" else "⚡ Stream Optimization Analytics",
                            color = Color(0xFFD0BCFF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = (if (language == "BN") "অবস্থা: অপ্টিমাইজড, ০% প্যাকেটের ক্ষতি" else "Status: Optimized, 0% Packet Loss"),
                                color = Color(0xFF4ADE80),
                                fontSize = 9.sp
                            )
                            Text(
                                text = (if (language == "BN") "লেটেন্সি: ~১.২ সেকেন্ড" else "Latency: ~1.2s"),
                                color = Color(0xFFE6E1E5),
                                fontSize = 9.sp
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = (if (language == "BN") "বিটরেট: ৬.৫ এমবিপিএস" else "Bitrate: 6.5 Mbps"),
                                color = Color(0xFFE6E1E5),
                                fontSize = 9.sp
                            )
                            Text(
                                text = (if (language == "BN") "কোডেক: H.265 / HEVC" else "Codec: H.265 / HEVC"),
                                color = Color(0xFFD0BCFF),
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Player Scrub Controls
            if (!isFullScreen) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = progress,
                        onValueChange = onSeek,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFD0BCFF),
                            activeTrackColor = Color(0xFFD0BCFF),
                            inactiveTrackColor = Color(0xFF49454F)
                        )
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(timeLabel, color = Color(0xFF938F99), fontSize = 11.sp)
                        Text("02:00", color = Color(0xFF938F99), fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Player Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                var isReplayFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = { onSeek(0f) },
                    modifier = Modifier
                        .background(Color(0xFF1E293B), CircleShape)
                        .size(36.dp)
                        .onFocusChanged { isReplayFocused = it.isFocused }
                        .focusable()
                        .border(
                            width = if (isReplayFocused) 2.dp else 0.dp,
                            color = if (isReplayFocused) Color.White else Color.Transparent,
                            shape = CircleShape
                        )
                ) {
                    Icon(Icons.Default.Replay, contentDescription = "Replay", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                
                Spacer(modifier = Modifier.width(16.dp))

                var isStopFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .background(Color.Red, CircleShape)
                        .size(48.dp)
                        .onFocusChanged { isStopFocused = it.isFocused }
                        .focusable()
                        .border(
                            width = if (isStopFocused) 2.dp else 0.dp,
                            color = if (isStopFocused) Color.White else Color.Transparent,
                            shape = CircleShape
                        )
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop", tint = Color.White, modifier = Modifier.size(24.dp))
                }

                Spacer(modifier = Modifier.width(16.dp))

                var isFsFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = { isFullScreen = !isFullScreen },
                    modifier = Modifier
                        .background(Color(0xFF381E72), CircleShape)
                        .size(36.dp)
                        .onFocusChanged { isFsFocused = it.isFocused }
                        .focusable()
                        .border(
                            width = if (isFsFocused) 2.dp else 0.dp,
                            color = if (isFsFocused) Color.White else Color.Transparent,
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = "Toggle Fullscreen",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    viewModel: DishViewModel,
    easyIdentifyMode: Boolean,
    selectedStorage: String,
    reminders: List<ReminderEntity>,
    t: Map<String, String>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Preference Header
        item {
            Text(
                text = t["preferences"] ?: "Preferences",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD0BCFF)
            )
        }

        // Easy Identify Mode Option
        item {
            var isCardFocused by remember { mutableStateOf(false) }
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1B1F)),
                border = BorderStroke(
                    width = if (isCardFocused) 2.dp else 1.dp,
                    color = if (isCardFocused) Color.White else Color(0xFF49454F)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isCardFocused = it.isFocused }
                    .focusable()
                    .clickable { viewModel.setEasyIdentifyMode(!easyIdentifyMode) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t["easy_mode_title"] ?: "Easy Identification Mode",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE6E1E5),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = t["easy_mode_desc"] ?: "Display larger channel grid with bold emblems",
                            color = Color(0xFF938F99),
                            fontSize = 11.sp
                        )
                    }

                    Switch(
                        checked = easyIdentifyMode,
                        onCheckedChange = { viewModel.setEasyIdentifyMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF381E72),
                            checkedTrackColor = Color(0xFFD0BCFF),
                            uncheckedThumbColor = Color(0xFF938F99),
                            uncheckedTrackColor = Color(0xFF1C1B1F)
                        ),
                        modifier = Modifier.testTag("easy_mode_switch")
                    )
                }
            }
        }

        // Storage Preference
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1B1F)),
                border = BorderStroke(1.dp, Color(0xFF49454F)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = t["storage_location_title"] ?: "Recording Storage Location",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE6E1E5),
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = t["storage_location_desc"] ?: "Choose where your DVR records save",
                        color = Color(0xFF938F99),
                        fontSize = 11.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Cloud Storage Button
                        val isCloud = selectedStorage == "CLOUD"
                        var isCloudFocused by remember { mutableStateOf(false) }
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCloud) Color(0xFF381E72) else Color(0xFF25242A)
                            ),
                            border = BorderStroke(
                                width = if (isCloudFocused) 2.dp else 1.dp,
                                color = if (isCloudFocused) Color.White else (if (isCloud) Color(0xFFD0BCFF) else Color(0xFF49454F))
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { isCloudFocused = it.isFocused }
                                .focusable()
                                .clickable { viewModel.setSelectedStorage("CLOUD") }
                                .testTag("storage_cloud_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("☁️", fontSize = 20.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = t["storage_cloud"] ?: "Cloud Storage",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isCloud) Color(0xFFD0BCFF) else Color(0xFFE6E1E5)
                                )
                            }
                        }

                        // Local Storage Button
                        val isLocal = selectedStorage == "LOCAL"
                        var isLocalFocused by remember { mutableStateOf(false) }
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isLocal) Color(0xFF381E72) else Color(0xFF25242A)
                            ),
                            border = BorderStroke(
                                width = if (isLocalFocused) 2.dp else 1.dp,
                                color = if (isLocalFocused) Color.White else (if (isLocal) Color(0xFFD0BCFF) else Color(0xFF49454F))
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { isLocalFocused = it.isFocused }
                                .focusable()
                                .clickable { viewModel.setSelectedStorage("LOCAL") }
                                .testTag("storage_local_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("📱", fontSize = 20.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = t["storage_local"] ?: "Local Device",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isLocal) Color(0xFFD0BCFF) else Color(0xFFE6E1E5)
                                )
                            }
                        }
                    }
                }
            }
        }

        // IPTV M3U Playlist Loader Card
        item {
            var m3uUrl by remember { mutableStateOf("") }
            var clearExisting by remember { mutableStateOf(false) }
            val importState by viewModel.m3uImportState.collectAsStateWithLifecycle()
            
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1B1F)),
                border = BorderStroke(1.dp, Color(0xFF49454F)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("📡", fontSize = 20.sp)
                        Column {
                            Text(
                                text = if (t["lang_BN"] == "বাংলা") "আইপিটিভি এম৩ইউ প্লেলিস্ট লোডার" else "IPTV M3U Playlist Loader",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE6E1E5),
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (t["lang_BN"] == "বাংলা") "অনলাইন থেকে লাইভ চ্যানেল প্লেলিস্ট লোড করুন" else "Load live channel streams from online M3U URLs",
                                color = Color(0xFF938F99),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Input Field with focused border highlights for D-Pad
                    var isInputFocused by remember { mutableStateOf(false) }
                    OutlinedTextField(
                        value = m3uUrl,
                        onValueChange = { m3uUrl = it },
                        label = { Text("M3U Playlist URL") },
                        placeholder = { Text("https://example.com/playlist.m3u") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color(0xFFE6E1E5),
                            unfocusedTextColor = Color(0xFFE6E1E5),
                            focusedContainerColor = Color(0xFF1C1B1F),
                            unfocusedContainerColor = Color(0xFF1C1B1F),
                            focusedIndicatorColor = Color(0xFFD0BCFF),
                            unfocusedIndicatorColor = Color(0xFF49454F)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isInputFocused = it.isFocused }
                            .border(
                                width = if (isInputFocused) 2.dp else 0.dp,
                                color = if (isInputFocused) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .testTag("m3u_url_input"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Preset URL section with remote-navigable items
                    Text(
                        text = if (t["lang_BN"] == "বাংলা") "দ্রুত লোড প্রিসেট:" else "Quick Load Presets:",
                        color = Color(0xFFD0BCFF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    val presets = listOf(
                        "📰 News" to "https://iptv-org.github.io/iptv/categories/news.m3u",
                        "⚽ Sports" to "https://iptv-org.github.io/iptv/categories/sports.m3u",
                        "🇧🇩 BD Live" to "https://iptv-org.github.io/iptv/countries/bd.m3u",
                        "🇮🇳 India" to "https://iptv-org.github.io/iptv/countries/in.m3u"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (label, url) ->
                            var presetFocused by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (presetFocused) Color.White else Color(0xFF25242A))
                                    .border(
                                        width = 1.dp,
                                        color = if (presetFocused) Color.White else Color(0xFF49454F),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .onFocusChanged { presetFocused = it.isFocused }
                                    .focusable()
                                    .clickable { m3uUrl = url }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    color = if (presetFocused) Color.Black else Color(0xFFE6E1E5),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Actions
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Clear Existing toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { clearExisting = !clearExisting }
                        ) {
                            Checkbox(
                                checked = clearExisting,
                                onCheckedChange = { clearExisting = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFFD0BCFF),
                                    uncheckedColor = Color(0xFF938F99),
                                    checkmarkColor = Color(0xFF381E72)
                                )
                            )
                            Text(
                                text = if (t["lang_BN"] == "বাংলা") "আগেরগুলো মুছুন" else "Clear previous",
                                color = Color(0xFFE6E1E5),
                                fontSize = 11.sp
                            )
                        }

                        // Load button with D-pad highlights
                        var btnLoadFocused by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                if (m3uUrl.isNotEmpty()) {
                                    viewModel.importPlaylist(m3uUrl, clearExisting)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF381E72),
                                contentColor = Color(0xFFD0BCFF)
                            ),
                            border = BorderStroke(
                                width = if (btnLoadFocused) 2.dp else 0.dp,
                                color = if (btnLoadFocused) Color.White else Color.Transparent
                            ),
                            modifier = Modifier
                                .onFocusChanged { btnLoadFocused = it.isFocused }
                                .focusable()
                                .testTag("m3u_load_button"),
                            enabled = m3uUrl.isNotEmpty() && importState !is M3uImportState.Loading
                        ) {
                            Text(if (t["lang_BN"] == "বাংলা") "প্লেলিস্ট লোড করুন" else "Import Playlist", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Display Import State Feedback
                    Spacer(modifier = Modifier.height(8.dp))
                    when (importState) {
                        is M3uImportState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = Color(0xFFD0BCFF), modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (t["lang_BN"] == "বাংলা") "প্লেলিস্ট বিশ্লেষণ করা হচ্ছে..." else "Parsing playlist...",
                                    color = Color(0xFFD0BCFF),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        is M3uImportState.Success -> {
                            val count = (importState as M3uImportState.Success).count
                            Text(
                                text = "✅ " + (if (t["lang_BN"] == "বাংলা") "সাফল্যের সাথে $count টি চ্যানেল লোড করা হয়েছে!" else "Successfully imported $count channels!"),
                                color = Color(0xFF4ADE80),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        is M3uImportState.Error -> {
                            val msg = (importState as M3uImportState.Error).message
                            Text(
                                text = "❌ " + (if (t["lang_BN"] == "বাংলা") "ত্রুটি: $msg" else "Error: $msg"),
                                color = Color(0xFFEF4444),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        else -> {
                            // Idle
                        }
                    }

                    // Clear Custom Imported Channels Action
                    Spacer(modifier = Modifier.height(8.dp))
                    Divider(color = Color(0xFF49454F).copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (t["lang_BN"] == "বাংলা") "কাস্টম চ্যানেল মুছুন:" else "Manage custom data:",
                            color = Color(0xFF938F99),
                            fontSize = 11.sp
                        )

                        var btnDeleteFocused by remember { mutableStateOf(false) }
                        TextButton(
                            onClick = { viewModel.deleteImportedChannels() },
                            border = BorderStroke(
                                width = if (btnDeleteFocused) 2.dp else 0.dp,
                                color = if (btnDeleteFocused) Color.White else Color.Transparent
                            ),
                            modifier = Modifier
                                .onFocusChanged { btnDeleteFocused = it.isFocused }
                                .focusable()
                                .testTag("m3u_delete_button")
                        ) {
                            Text(
                                text = if (t["lang_BN"] == "বাংলা") "সব আইপিটিভি মুছুন" else "Delete All IPTV Channels",
                                color = Color(0xFFEF4444),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Reminders Header
        item {
            Text(
                text = t["reminders"] ?: "Reminders",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD0BCFF),
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (reminders.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t["no_reminders"] ?: "No reminders active",
                        color = Color(0xFF938F99),
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(reminders) { reminder ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1B1F)),
                    border = BorderStroke(1.dp, Color(0xFF49454F)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reminder.programTitle,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE6E1E5),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = reminder.channelName,
                                color = Color(0xFFD0BCFF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Starts: ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(reminder.startTime))}",
                                color = Color(0xFF938F99),
                                fontSize = 10.sp
                            )
                        }

                        IconButton(
                            onClick = { viewModel.removeReminder(reminder.id) },
                            modifier = Modifier.testTag("delete_reminder_${reminder.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Cancel Reminder",
                                tint = Color(0xFFEF4444)
                            )
                        }
                    }
                }
            }
        }
    }
}
