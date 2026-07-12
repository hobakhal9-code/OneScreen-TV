package com.example.data.repository

import com.example.data.db.ChannelDao
import com.example.data.db.ProgramDao
import com.example.data.db.RecordingDao
import com.example.data.db.ReminderDao
import com.example.data.model.ChannelEntity
import com.example.data.model.ProgramEntity
import com.example.data.model.RecordingEntity
import com.example.data.model.ReminderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DishRepository(
    private val channelDao: ChannelDao,
    private val programDao: ProgramDao,
    private val recordingDao: RecordingDao,
    private val reminderDao: ReminderDao,
    private val externalScope: CoroutineScope
) {
    val allChannels: Flow<List<ChannelEntity>> = channelDao.getAllChannels()
    val allRecordings: Flow<List<RecordingEntity>> = recordingDao.getAllRecordings()
    val allReminders: Flow<List<ReminderEntity>> = reminderDao.getAllReminders()

    fun getProgramsForChannel(channelId: Int): Flow<List<ProgramEntity>> {
        return programDao.getProgramsForChannel(channelId)
    }

    fun getRecordingByProgramId(programId: Int): Flow<RecordingEntity?> {
        return recordingDao.getRecordingByProgramId(programId)
    }

    fun getReminderByProgramId(programId: Int): Flow<ReminderEntity?> {
        return reminderDao.getReminderByProgramId(programId)
    }

    suspend fun toggleFavorite(channelId: Int, isFavorite: Boolean) {
        withContext(Dispatchers.IO) {
            channelDao.updateFavorite(channelId, isFavorite)
        }
    }

    suspend fun setReminder(program: ProgramEntity, channel: ChannelEntity, minutesBefore: Int = 5) {
        withContext(Dispatchers.IO) {
            val reminder = ReminderEntity(
                id = program.id,
                channelId = channel.id,
                channelName = channel.name,
                programTitle = program.title,
                startTime = program.startTime,
                minutesBefore = minutesBefore,
                isSent = false
            )
            reminderDao.insertReminder(reminder)
        }
    }

    suspend fun updateReminderSent(id: Int, isSent: Boolean) {
        withContext(Dispatchers.IO) {
            reminderDao.updateReminderSent(id, isSent)
        }
    }

    suspend fun removeReminder(programId: Int) {
        withContext(Dispatchers.IO) {
            reminderDao.deleteReminder(programId)
        }
    }

    suspend fun scheduleRecording(program: ProgramEntity, channel: ChannelEntity, storageType: String = "LOCAL"): Long {
        return withContext(Dispatchers.IO) {
            val recording = RecordingEntity(
                programId = program.id,
                channelId = channel.id,
                channelName = channel.name,
                programTitle = program.title,
                startTime = program.startTime,
                endTime = program.endTime,
                status = "SCHEDULED",
                progress = 0f,
                fileSizeMb = 0.0,
                thumbnailGradientIndex = (program.id % 5),
                storageType = storageType
            )
            recordingDao.insertRecording(recording)
        }
    }

    suspend fun startRecordingNow(program: ProgramEntity, channel: ChannelEntity, storageType: String = "LOCAL"): Long {
        val recordingId = withContext(Dispatchers.IO) {
            val recording = RecordingEntity(
                programId = program.id,
                channelId = channel.id,
                channelName = channel.name,
                programTitle = program.title,
                startTime = System.currentTimeMillis() - 30_000, // started slightly in the past
                endTime = System.currentTimeMillis() + 60_000,  // finishes in the future
                status = "RECORDING",
                progress = 0.05f,
                fileSizeMb = 4.2,
                thumbnailGradientIndex = (program.id % 5),
                storageType = storageType
            )
            recordingDao.insertRecording(recording)
        }
        
        // Start background simulation to increment recording progress
        simulateRecordingProgress(recordingId.toInt())
        
        return recordingId
    }

    fun simulateRecordingProgress(recordingId: Int) {
        externalScope.launch(Dispatchers.IO) {
            var progress = 0.05f
            var sizeMb = 4.2
            // Simulate 10 steps of recording, taking 2 seconds per step for a total of ~20 seconds
            while (progress < 1.0f) {
                delay(2000)
                progress += 0.10f
                sizeMb += 15.4 + (Math.random() * 5)
                if (progress >= 1.0f) {
                    progress = 1.0f
                    recordingDao.updateRecordingStatus(recordingId, "COMPLETED", progress, sizeMb)
                    break
                } else {
                    recordingDao.updateRecordingStatus(recordingId, "RECORDING", progress, sizeMb)
                }
            }
        }
    }

    suspend fun forceStartScheduledRecording(recordingId: Int) {
        withContext(Dispatchers.IO) {
            recordingDao.updateRecordingStatus(recordingId, "RECORDING", 0.05f, 5.0)
            simulateRecordingProgress(recordingId)
        }
    }

    suspend fun deleteRecording(id: Int) {
        withContext(Dispatchers.IO) {
            recordingDao.deleteRecording(id)
        }
    }

    suspend fun deleteRecordingByProgramId(programId: Int) {
        withContext(Dispatchers.IO) {
            recordingDao.deleteRecordingByProgramId(programId)
        }
    }

    suspend fun seedDatabaseIfEmpty() {
        withContext(Dispatchers.IO) {
            val channels = channelDao.getAllChannels().first()
            if (channels.isEmpty()) {
                val seedChannels = listOf(
                    ChannelEntity(1, "Somoy TV (সময় টিভি)", "News", 101, logoEmoji = "📰", streamUrl = "https://cdn.dishlive.in/somoy/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(2, "Jamuna TV (যমুনা টিভি)", "News", 102, logoEmoji = "🎤", streamUrl = "https://cdn.dishlive.in/jamuna/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(3, "Independent TV", "News", 103, logoEmoji = "📡", streamUrl = "https://cdn.dishlive.in/independent/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(4, "BTV National", "Entertainment", 104, logoEmoji = "🇧🇩", streamUrl = "https://cdn.dishlive.in/btv/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(5, "Channel i", "Entertainment", 105, logoEmoji = "🌾", streamUrl = "https://cdn.dishlive.in/channeli/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(6, "Zee Bangla (জি বাংলা)", "Entertainment", 106, logoEmoji = "🎭", streamUrl = "https://cdn.dishlive.in/zeebangla/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(7, "Star Jalsha (স্টার জলসা)", "Entertainment", 107, logoEmoji = "✨", streamUrl = "https://cdn.dishlive.in/starjalsha/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(8, "HBO HD", "Movies", 108, logoEmoji = "🎬", streamUrl = "https://cdn.dishlive.in/hbo/playlist.m3u8?q=1080p&noise_free=true", quality = "4K Ultra HD", isNoiseFree = true),
                    ChannelEntity(9, "Sony PIX", "Movies", 109, logoEmoji = "🍿", streamUrl = "https://cdn.dishlive.in/sonypix/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(10, "Star Gold", "Movies", 110, logoEmoji = "🌟", streamUrl = "https://cdn.dishlive.in/stargold/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(11, "T Sports", "Sports", 111, logoEmoji = "🏆", streamUrl = "https://cdn.dishlive.in/tsports/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(12, "GTV Sports", "Sports", 112, logoEmoji = "🏏", streamUrl = "https://cdn.dishlive.in/gtvsports/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(13, "Star Sports 1", "Sports", 113, logoEmoji = "⚽", streamUrl = "https://cdn.dishlive.in/starsports1/playlist.m3u8?q=1080p&noise_free=true", quality = "4K Sports HD", isNoiseFree = true),
                    ChannelEntity(14, "Cartoon Network", "Kids", 114, logoEmoji = "🧸", streamUrl = "https://cdn.dishlive.in/cartoonnetwork/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(15, "Disney Channel", "Kids", 115, logoEmoji = "🏰", streamUrl = "https://cdn.dishlive.in/disney/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(16, "Colors Bangla (কালারস বাংলা)", "Entertainment", 116, logoEmoji = "🌸", streamUrl = "https://cdn.dishlive.in/colorsbangla/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(17, "Star Plus (স্টার প্লাস)", "Entertainment", 117, logoEmoji = "💫", streamUrl = "https://cdn.dishlive.in/starplus/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(18, "Zee TV (জি টিভি)", "Entertainment", 118, logoEmoji = "🔱", streamUrl = "https://cdn.dishlive.in/zeetv/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(19, "Sony AATH (সোনি আট)", "Entertainment", 119, logoEmoji = "🐆", streamUrl = "https://cdn.dishlive.in/sonyaath/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    
                    // Curated High-Quality Indian TV Channels
                    ChannelEntity(20, "Sony Entertainment TV", "Entertainment", 120, logoEmoji = "🎥", streamUrl = "https://cdn.dishlive.in/sonytv/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(21, "Colors TV HD", "Entertainment", 121, logoEmoji = "🎨", streamUrl = "https://cdn.dishlive.in/colorstv/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(22, "Sony SAB", "Entertainment", 122, logoEmoji = "😆", streamUrl = "https://cdn.dishlive.in/sonysab/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(23, "Aaj Tak Live", "News", 123, logoEmoji = "🔥", streamUrl = "https://cdn.dishlive.in/aajtak/playlist.m3u8?q=720p&noise_free=true", quality = "720p HD", isNoiseFree = true),
                    ChannelEntity(24, "NDTV India HD", "News", 124, logoEmoji = "🇮🇳", streamUrl = "https://cdn.dishlive.in/ndtv/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(25, "Sony MAX HD", "Movies", 125, logoEmoji = "🍿", streamUrl = "https://cdn.dishlive.in/sonymax/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(26, "Zee Cinema HD", "Movies", 126, logoEmoji = "🎞️", streamUrl = "https://cdn.dishlive.in/zeecinema/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true),
                    ChannelEntity(27, "Sony Sports Ten 1", "Sports", 127, logoEmoji = "🏏", streamUrl = "https://cdn.dishlive.in/sonysports/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(28, "Pogo India", "Kids", 128, logoEmoji = "🎪", streamUrl = "https://cdn.dishlive.in/pogo/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p HD", isNoiseFree = true),
                    ChannelEntity(29, "Nickelodeon HD", "Kids", 129, logoEmoji = "🍊", streamUrl = "https://cdn.dishlive.in/nickelodeon/playlist.m3u8?q=1080p&noise_free=true", quality = "1080p Ultra HD", isNoiseFree = true)
                )
                channelDao.insertChannels(seedChannels)

                // Seed programs dynamically around current system time
                val now = System.currentTimeMillis()
                val seedPrograms = mutableListOf<ProgramEntity>()
                
                var programId = 1
                seedChannels.forEach { channel ->
                    // 1. Live Program (Started 30m ago, finishes in 45m)
                    val liveTitle = when (channel.category) {
                        "News" -> when (channel.id) {
                            1 -> "Somoy Sangbad (সময় সংবাদ) - Live"
                            23 -> "Aaj Tak Special: Super Fast 100 Live"
                            24 -> "NDTV Prime: India Decides Live"
                            else -> "Desh Sangbad Live"
                        }
                        "Entertainment" -> when (channel.id) {
                            6 -> "Didi No. 1 (দিদি নং ১) Live"
                            17 -> "Star Plus Live: Anupamaa"
                            20 -> "Sony TV Live: The Kapil Sharma Show"
                            21 -> "Colors TV Live: Bigg Boss India"
                            22 -> "Sony SAB Live: Taarak Mehta Ka Ooltah Chashmah"
                            else -> "Shandhar Chhowa"
                        }
                        "Movies" -> when (channel.id) {
                            8 -> "Inception (HD Live Blockbuster)"
                            10 -> "Star Gold Prime: RRR (Blockbuster)"
                            25 -> "Sony MAX Live: KGF Chapter 2"
                            26 -> "Zee Cinema Special: Pathaan (HD)"
                            else -> "Action Hero Live"
                        }
                        "Sports" -> when (channel.id) {
                            11 -> "Live Cricket: BD vs IND (T20)"
                            13 -> "Star Sports Live: India vs Australia (Test)"
                            27 -> "Sony Sports Live: Wimbledon Finals"
                            else -> "Live Sports Hour"
                        }
                        "Kids" -> when (channel.id) {
                            28 -> "Pogo Live: Chhota Bheem"
                            29 -> "Motu Patlu Adventure Marathon"
                            else -> "Tom and Jerry Show - Classic Marathon"
                        }
                        else -> "Live Broadcast"
                    }
                    val liveDesc = "Enjoy high-definition, noise-free broadcast of your favorite program on ${channel.name}. Optimized streaming active!"
                    seedPrograms.add(
                        ProgramEntity(
                            id = programId++,
                            channelId = channel.id,
                            title = liveTitle,
                            description = liveDesc,
                            startTime = now - (30 * 60 * 1000), // 30 mins ago
                            endTime = now + (45 * 60 * 1000),  // 45 mins from now
                            isLive = true
                        )
                    )

                    // 2. Upcoming Program (Starts in 45m, finishes in 2h 15m)
                    val upTitle = when (channel.category) {
                        "News" -> "Editorial Table & Analysis"
                        "Entertainment" -> if (channel.id == 6) "Mithai (মিঠাই) - New Ep" else "Late Night Drama Series"
                        "Movies" -> if (channel.id == 8) "Interstellar (Classic Sci-Fi)" else "Weekend Movie Special"
                        "Sports" -> "T20 Highlights & Post-Match Show"
                        "Kids" -> "Ben 10 Ultimate Alien Marathon"
                        else -> "Upcoming Show"
                    }
                    val upDesc = "Up next: Exclusive program with exciting features. Set a recording or reminder so you don't miss it!"
                    seedPrograms.add(
                        ProgramEntity(
                            id = programId++,
                            channelId = channel.id,
                            title = upTitle,
                            description = upDesc,
                            startTime = now + (45 * 60 * 1000),
                            endTime = now + (135 * 60 * 1000),
                            isLive = false
                        )
                    )

                    // 3. Far Upcoming Program (Starts in 2h 15m, finishes in 4h)
                    val farTitle = when (channel.category) {
                        "News" -> "International News Digest"
                        "Entertainment" -> "Sangeet Mela (সঙ্গীত মেলা)"
                        "Movies" -> "Spiderman: Across the Spider-verse"
                        "Sports" -> "Football Today Live"
                        "Kids" -> "Doraemon Magic Special"
                        else -> "Late Night Show"
                    }
                    val farDesc = "Night schedule program broadcasting premium entertainment blocks for our local viewers."
                    seedPrograms.add(
                        ProgramEntity(
                            id = programId++,
                            channelId = channel.id,
                            title = farTitle,
                            description = farDesc,
                            startTime = now + (135 * 60 * 1000),
                            endTime = now + (240 * 60 * 1000),
                            isLive = false
                        )
                    )
                }
                programDao.insertPrograms(seedPrograms)
            }
        }
    }

    suspend fun importM3uPlaylist(url: String, clearExisting: Boolean): Result<Int> {
        return withContext(Dispatchers.IO) {
            try {
                val client = okhttp3.OkHttpClient.Builder()
                    .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val request = okhttp3.Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(Exception("HTTP error: ${response.code}"))
                    }
                    val bodyString = response.body?.string() ?: return@withContext Result.failure(Exception("Empty response body"))
                    val parsedChannels = parseM3uContent(bodyString)
                    if (parsedChannels.isEmpty()) {
                        return@withContext Result.failure(Exception("No valid channels found in M3U playlist"))
                    }
                    
                    if (clearExisting) {
                        channelDao.clearImportedChannels()
                        programDao.clearImportedPrograms()
                    }
                    
                    channelDao.insertChannels(parsedChannels)
                    
                    // Seed automatically simulated EPGs for custom M3U streams so they appear under EPG correctly
                    val seedPrograms = mutableListOf<ProgramEntity>()
                    var programId = (System.currentTimeMillis() / 1000).toInt() + 100000
                    val now = System.currentTimeMillis()
                    parsedChannels.forEach { channel ->
                        val liveTitle = "Live Stream: ${channel.name}"
                        val liveDesc = "Real-time noise-free IPTV broadcast active via Media3 player. Optimized stream latency!"
                        seedPrograms.add(
                            ProgramEntity(
                                id = programId++,
                                channelId = channel.id,
                                title = liveTitle,
                                description = liveDesc,
                                startTime = now - (30 * 60 * 1000), // 30m ago
                                endTime = now + (45 * 60 * 1000),  // finishes in 45m
                                isLive = true
                            )
                        )
                        seedPrograms.add(
                            ProgramEntity(
                                id = programId++,
                                channelId = channel.id,
                                title = "Upcoming Show on ${channel.name}",
                                description = "Up next: Exclusive program with high quality H.265 stream optimizations.",
                                startTime = now + (45 * 60 * 1000),
                                endTime = now + (180 * 60 * 1000),
                                isLive = false
                            )
                        )
                    }
                    programDao.insertPrograms(seedPrograms)
                    
                    Result.success(parsedChannels.size)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun parseM3uContent(m3uContent: String): List<ChannelEntity> {
        val channels = mutableListOf<ChannelEntity>()
        val lines = m3uContent.lineSequence().map { it.trim() }.toList()
        var currentMetadata: String? = null
        var nextChannelNumber = 301
        
        for (line in lines) {
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTM3U")) continue
            if (line.startsWith("#EXTINF:")) {
                currentMetadata = line
            } else if (!line.startsWith("#")) {
                if (currentMetadata != null) {
                    val name = parseAttribute(currentMetadata, "tvg-name") 
                        ?: parseAttribute(currentMetadata, "name")
                        ?: currentMetadata.substringAfterLast(",").trim()
                    
                    val category = parseAttribute(currentMetadata, "group-title") ?: "IPTV M3U"
                    val logoUrl = parseAttribute(currentMetadata, "tvg-logo") ?: "📺"
                    
                    channels.add(
                        ChannelEntity(
                            id = nextChannelNumber,
                            name = if (name.isBlank()) "Channel $nextChannelNumber" else name,
                            category = if (category.isBlank()) "Imported" else category,
                            channelNumber = nextChannelNumber,
                            isFavorite = false,
                            logoEmoji = if (logoUrl.startsWith("http")) logoUrl else "📺",
                            streamUrl = line,
                            quality = "1080p IPTV Live",
                            isNoiseFree = true
                        )
                    )
                    nextChannelNumber++
                    currentMetadata = null
                }
            }
        }
        return channels
    }

    private fun parseAttribute(line: String, attr: String): String? {
        val pattern = "$attr=\"([^\"]+)\"".toRegex()
        return pattern.find(line)?.groupValues?.get(1)
    }
}
