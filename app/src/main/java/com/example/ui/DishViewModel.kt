package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.ChannelEntity
import com.example.data.model.ProgramEntity
import com.example.data.model.RecordingEntity
import com.example.data.model.ReminderEntity
import com.example.data.repository.DishRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DishViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = DishRepository(
        channelDao = database.channelDao(),
        programDao = database.programDao(),
        recordingDao = database.recordingDao(),
        reminderDao = database.reminderDao(),
        externalScope = viewModelScope
    )

    // UI Preferences
    private val _language = MutableStateFlow("BN") // "BN" for Bangla, "EN" for English
    val language: StateFlow<String> = _language.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedChannelId = MutableStateFlow<Int?>(null)
    val selectedChannelId: StateFlow<Int?> = _selectedChannelId.asStateFlow()

    // New preferences requested
    private val _easyIdentifyMode = MutableStateFlow(true)
    val easyIdentifyMode: StateFlow<Boolean> = _easyIdentifyMode.asStateFlow()

    private val _selectedStorage = MutableStateFlow("LOCAL") // "LOCAL" or "CLOUD"
    val selectedStorage: StateFlow<String> = _selectedStorage.asStateFlow()

    // Subscription & Wallet State (Persistent via SharedPreferences)
    private val sharedPrefs = application.getSharedPreferences("dish_tv_prefs", android.content.Context.MODE_PRIVATE)

    private val _walletBalance = MutableStateFlow(sharedPrefs.getInt("wallet_balance", 0))
    val walletBalance: StateFlow<Int> = _walletBalance.asStateFlow()

    private val _subscriptionExpiry = MutableStateFlow(sharedPrefs.getLong("subscription_expiry", 0L))
    val subscriptionExpiry: StateFlow<Long> = _subscriptionExpiry.asStateFlow()

    private val _isSubscribed = MutableStateFlow(sharedPrefs.getLong("subscription_expiry", 0L) > System.currentTimeMillis())
    val isSubscribed: StateFlow<Boolean> = _isSubscribed.asStateFlow()

    // Core Data Streams from Repository
    val allChannels: StateFlow<List<ChannelEntity>> = repository.allChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRecordings: StateFlow<List<RecordingEntity>> = repository.allRecordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReminders: StateFlow<List<ReminderEntity>> = repository.allReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active simulated Notification alert for reminders
    private val _activeNotification = MutableStateFlow<ReminderEntity?>(null)
    val activeNotification: StateFlow<ReminderEntity?> = _activeNotification.asStateFlow()

    // Filtered Channels
    val filteredChannels: StateFlow<List<ChannelEntity>> = combine(
        allChannels,
        _selectedCategory,
        _searchQuery
    ) { channels, category, query ->
        channels.filter { channel ->
            val matchesCategory = if (category == "All" || category == "সব") true else channel.category.equals(category, ignoreCase = true)
            val matchesQuery = if (query.isEmpty()) true else {
                channel.name.contains(query, ignoreCase = true) || 
                channel.category.contains(query, ignoreCase = true) ||
                channel.channelNumber.toString().contains(query)
            }
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected Channel Programs
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedChannelPrograms: StateFlow<List<ProgramEntity>> = _selectedChannelId
        .flatMapLatest { channelId ->
            if (channelId != null) {
                repository.getProgramsForChannel(channelId)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active media playback state
    private val _activeVideoPlaying = MutableStateFlow<RecordingEntity?>(null)
    val activeVideoPlaying: StateFlow<RecordingEntity?> = _activeVideoPlaying.asStateFlow()

    private val _playbackProgress = MutableStateFlow(0f)
    val playbackProgress: StateFlow<Float> = _playbackProgress.asStateFlow()

    private val _playbackTimeLabel = MutableStateFlow("00:00")
    val playbackTimeLabel: StateFlow<String> = _playbackTimeLabel.asStateFlow()

    private var playbackJob: Job? = null

    init {
        // Seed database if empty and select first channel as default
        viewModelScope.launch {
            repository.seedDatabaseIfEmpty()
            // Set first channel as default
            allChannels.collect { channels ->
                if (channels.isNotEmpty() && _selectedChannelId.value == null) {
                    _selectedChannelId.value = channels.first().id
                }
            }
        }

        // Automatic simulated alert for approaching reminders
        viewModelScope.launch {
            while (true) {
                delay(8000) // check every 8 seconds
                val remindersList = allReminders.value
                for (reminder in remindersList) {
                    if (!reminder.isSent) {
                        // Show in-app banner notification alert
                        _activeNotification.value = reminder
                        // Mark as sent in Database
                        repository.updateReminderSent(reminder.id, true)
                    }
                }
            }
        }
    }

    // Toggle Language
    fun toggleLanguage() {
        _language.value = if (_language.value == "BN") "EN" else "BN"
    }

    // New configuration helpers
    fun toggleEasyIdentifyMode() {
        _easyIdentifyMode.value = !_easyIdentifyMode.value
    }

    fun setEasyIdentifyMode(enabled: Boolean) {
        _easyIdentifyMode.value = enabled
    }

    fun setStorageLocation(storage: String) {
        _selectedStorage.value = storage
    }

    fun setSelectedStorage(storage: String) {
        _selectedStorage.value = storage
    }

    fun addReminder(program: ProgramEntity, channel: ChannelEntity, minutesBefore: Int = 5) {
        viewModelScope.launch {
            repository.setReminder(program, channel, minutesBefore)
        }
    }

    fun removeReminder(programId: Int) {
        viewModelScope.launch {
            repository.removeReminder(programId)
        }
    }

    fun dismissNotification() {
        _activeNotification.value = null
    }

    fun simulateReminderNotification(reminder: ReminderEntity) {
        _activeNotification.value = reminder
    }

    // Select category
    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    // Search query
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Select channel
    fun selectChannel(channelId: Int) {
        _selectedChannelId.value = channelId
    }

    // Favorite Channel Toggle
    fun toggleFavorite(channelId: Int, isFav: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(channelId, isFav)
        }
    }

    // Record live program now (takes preferred storage location into account)
    fun recordProgramNow(program: ProgramEntity, channel: ChannelEntity) {
        viewModelScope.launch {
            repository.startRecordingNow(program, channel, _selectedStorage.value)
        }
    }

    // Schedule upcoming program (takes preferred storage location into account)
    fun scheduleProgramRecording(program: ProgramEntity, channel: ChannelEntity) {
        viewModelScope.launch {
            repository.scheduleRecording(program, channel, _selectedStorage.value)
        }
    }

    // Delete recording (library or scheduled list)
    fun deleteRecording(id: Int) {
        viewModelScope.launch {
            repository.deleteRecording(id)
            if (_activeVideoPlaying.value?.id == id) {
                stopPlayback()
            }
        }
    }

    // Force start a scheduled recording for dynamic simulation testing
    fun forceStartRecording(recordingId: Int) {
        viewModelScope.launch {
            repository.forceStartScheduledRecording(recordingId)
        }
    }

    // Playback simulated controller
    fun playRecording(recording: RecordingEntity) {
        playbackJob?.cancel()
        _activeVideoPlaying.value = recording
        _playbackProgress.value = 0f
        
        // Simulate playing a video (progress increases over time until 100%)
        playbackJob = viewModelScope.launch {
            var currentSec = 0
            val totalSec = 120 // simulated 2 min video clip
            while (currentSec <= totalSec && _activeVideoPlaying.value != null) {
                _playbackProgress.value = currentSec.toFloat() / totalSec.toFloat()
                
                val minStr = (currentSec / 60).toString().padStart(2, '0')
                val secStr = (currentSec % 60).toString().padStart(2, '0')
                _playbackTimeLabel.value = "$minStr:$secStr"
                
                delay(1000)
                currentSec++
            }
            // completed loop, wrap around or stop
            if (_activeVideoPlaying.value != null) {
                _playbackProgress.value = 1.0f
                _playbackTimeLabel.value = "02:00"
            }
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        _activeVideoPlaying.value = null
        _playbackProgress.value = 0f
        _playbackTimeLabel.value = "00:00"
    }

    fun seekPlayback(value: Float) {
        // seek simulation
        _playbackProgress.value = value
        val totalSec = 120
        val currentSec = (value * totalSec).toInt()
        val minStr = (currentSec / 60).toString().padStart(2, '0')
        val secStr = (currentSec % 60).toString().padStart(2, '0')
        _playbackTimeLabel.value = "$minStr:$secStr"
    }

    // Wallet and Subscription Business Logic
    fun rechargeWallet(amount: Int) {
        val newBalance = _walletBalance.value + amount
        _walletBalance.value = newBalance
        sharedPrefs.edit().putInt("wallet_balance", newBalance).apply()
    }

    fun subscribeMonthly(): Boolean {
        if (_walletBalance.value >= 50) {
            val newBalance = _walletBalance.value - 50
            _walletBalance.value = newBalance
            sharedPrefs.edit().putInt("wallet_balance", newBalance).apply()

            // Set expiry to 30 days from now
            val expiry = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000)
            _subscriptionExpiry.value = expiry
            sharedPrefs.edit().putLong("subscription_expiry", expiry).apply()
            _isSubscribed.value = true
            return true
        }
        return false
    }

    fun simulateExpiry() {
        _subscriptionExpiry.value = 0L
        sharedPrefs.edit().putLong("subscription_expiry", 0L).apply()
        _isSubscribed.value = false
    }

    fun isPremiumChannel(channelId: Int): Boolean {
        // Premium Indian Channels: 6, 7, 9, 10, 13, 15, 16, 17, 18, 19, 20-29
        return channelId in listOf(6, 7, 9, 10, 13, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29)
    }

    fun playLiveProgram(program: ProgramEntity, channel: ChannelEntity) {
        // Construct a clean simulated live recording entity for direct instant play
        val liveRecording = RecordingEntity(
            id = program.id,
            programId = program.id,
            channelId = channel.id,
            channelName = channel.name,
            programTitle = program.title,
            startTime = System.currentTimeMillis(),
            endTime = System.currentTimeMillis() + 3600000,
            status = "COMPLETED",
            progress = 1.0f,
            fileSizeMb = 120.0
        )
        playRecording(liveRecording)
    }

    // M3U Playlist Import State & Actions
    private val _m3uImportState = MutableStateFlow<M3uImportState>(M3uImportState.Idle)
    val m3uImportState: StateFlow<M3uImportState> = _m3uImportState.asStateFlow()

    fun importPlaylist(url: String, clearExisting: Boolean) {
        viewModelScope.launch {
            _m3uImportState.value = M3uImportState.Loading
            val result = repository.importM3uPlaylist(url, clearExisting)
            result.onSuccess { count ->
                _m3uImportState.value = M3uImportState.Success(count)
            }.onFailure { exception ->
                _m3uImportState.value = M3uImportState.Error(exception.localizedMessage ?: "Unknown error")
            }
        }
    }

    fun clearImportState() {
        _m3uImportState.value = M3uImportState.Idle
    }

    fun deleteImportedChannels() {
        viewModelScope.launch {
            database.channelDao().clearImportedChannels()
            database.programDao().clearImportedPrograms()
        }
    }
}

sealed class M3uImportState {
    object Idle : M3uImportState()
    object Loading : M3uImportState()
    data class Success(val count: Int) : M3uImportState()
    data class Error(val message: String) : M3uImportState()
}
