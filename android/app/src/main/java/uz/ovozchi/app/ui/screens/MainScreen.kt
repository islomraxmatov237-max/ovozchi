package uz.ovozchi.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uz.ovozchi.app.data.AudioUtils
import uz.ovozchi.app.data.HistoryItem
import uz.ovozchi.app.data.PreferencesManager
import uz.ovozchi.app.data.TtsRepository
import uz.ovozchi.app.data.UzbekVoices
import uz.ovozchi.app.data.VoiceOption
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val MAX_TEXT_LENGTH = 5000

private val SampleTexts = listOf(
    "Salom!" to "Assalomu alaykum! Ovozchi ilovasiga xush kelibsiz. Men matningizni tabiiy o'zbek ovozida o'qib beraman.",
    "Maqol" to "Bilagi zo'r birni yiqar, bilimi zo'r mingni yiqar.",
    "Yangilik" to "Bugun O'zbekistonda quyoshli va iliq ob-havo kutilmoqda. Harorat yigirma besh daraja atrofida bo'ladi.",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OvozchiApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { PreferencesManager(context) }
    val repo = remember { TtsRepository(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var serverUrl by remember { mutableStateOf(prefs.getServerUrl()) }
    var showSettings by remember { mutableStateOf(false) }

    var inputText by remember { mutableStateOf("") }
    var selectedVoice by remember { mutableStateOf(UzbekVoices.first()) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var currentAudioFile by remember { mutableStateOf<File?>(null) }
    var currentAudioVoice by remember { mutableStateOf("") }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }

    var history by remember { mutableStateOf(prefs.getHistory()) }

    fun stopAndReleasePlayer() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        isPlaying = false
        positionMs = 0
        durationMs = 0
    }

    fun playAudioFile(file: File, autoStart: Boolean = true) {
        stopAndReleasePlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    isPlaying = false
                    positionMs = 0
                    seekTo(0)
                }
            }
            mediaPlayer = mp
            durationMs = mp.duration
            positionMs = 0
            if (autoStart) {
                mp.start()
                isPlaying = true
            }
        }.onFailure {
            errorMessage = "Audioni ijro etib bo'lmadi: ${it.localizedMessage}"
        }
    }

    fun generateSpeech(
        textToRead: String = inputText,
        voice: VoiceOption = selectedVoice,
        rate: Float = speechRate,
    ) {
        val trimmed = textToRead.trim()
        if (trimmed.isEmpty()) {
            errorMessage = "Iltimos, avval o'qiladigan matn kiriting."
            return
        }
        errorMessage = null
        isLoading = true
        scope.launch {
            val result = repo.synthesize(
                serverUrl = serverUrl,
                text = trimmed,
                voiceId = voice.id,
                rate = rate,
            )
            isLoading = false
            result.onSuccess { file ->
                currentAudioFile = file
                currentAudioVoice = voice.name
                playAudioFile(file, autoStart = true)

                val newItem = HistoryItem(
                    id = UUID.randomUUID().toString(),
                    text = trimmed,
                    voiceId = voice.id,
                    voiceName = voice.name,
                    rate = rate,
                    timestamp = System.currentTimeMillis(),
                )
                val updated = listOf(newItem) + history.filterNot {
                    it.text == trimmed && it.voiceId == voice.id
                }
                history = updated
                prefs.saveHistory(updated)
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Xatolik yuz berdi."
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopAndReleasePlayer()
        }
    }

    LaunchedEffect(isPlaying, mediaPlayer) {
        while (isPlaying && mediaPlayer != null) {
            positionMs = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)
            delay(200)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Ovozchi",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "O'zbekcha neyron TTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Sozlamalar",
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null) },
                    label = { Text("Ovozga aylantirish") },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                    label = { Text("Tarix (${history.size})") },
                )
            }
        },
    ) { innerPadding ->
        if (selectedTab == 0) {
            SynthesizeTab(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                inputText = inputText,
                onInputChange = {
                    if (it.length <= MAX_TEXT_LENGTH) {
                        inputText = it
                        if (errorMessage != null) errorMessage = null
                    }
                },
                onPasteClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                    if (!clip.isNullOrBlank()) {
                        inputText = clip.take(MAX_TEXT_LENGTH)
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("Buferda matn topilmadi")
                        }
                    }
                },
                selectedVoice = selectedVoice,
                onVoiceSelect = { selectedVoice = it },
                speechRate = speechRate,
                onRateChange = { speechRate = it },
                isLoading = isLoading,
                errorMessage = errorMessage,
                onGenerateClick = { generateSpeech() },
                currentAudioFile = currentAudioFile,
                currentAudioVoice = currentAudioVoice,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                onPlayPause = {
                    val mp = mediaPlayer
                    if (mp != null) {
                        if (mp.isPlaying) {
                            mp.pause()
                            isPlaying = false
                        } else {
                            mp.start()
                            isPlaying = true
                        }
                    } else {
                        currentAudioFile?.let { playAudioFile(it, true) }
                    }
                },
                onSeek = { newPos ->
                    mediaPlayer?.seekTo(newPos)
                    positionMs = newPos
                },
                onSaveMp3 = {
                    val file = currentAudioFile ?: return@SynthesizeTab
                    val name = "ovozchi_${currentAudioVoice.lowercase(Locale.ROOT)}_${System.currentTimeMillis()}.mp3"
                    val res = AudioUtils.saveMp3ToDownloads(context, file, name)
                    scope.launch {
                        res.onSuccess { path ->
                            snackbarHostState.showSnackbar("Saqlandi: $path")
                        }.onFailure { err ->
                            snackbarHostState.showSnackbar("Xatolik: ${err.localizedMessage}")
                        }
                    }
                },
                onShareMp3 = {
                    val file = currentAudioFile ?: return@SynthesizeTab
                    AudioUtils.shareMp3(context, file)
                },
            )
        } else {
            HistoryTab(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                items = history,
                onReplay = { item ->
                    inputText = item.text
                    val voice = UzbekVoices.find { it.id == item.voiceId } ?: UzbekVoices.first()
                    selectedVoice = voice
                    speechRate = item.rate
                    selectedTab = 0
                    generateSpeech(item.text, voice, item.rate)
                },
                onDelete = { item ->
                    val updated = history.filterNot { it.id == item.id }
                    history = updated
                    prefs.saveHistory(updated)
                },
                onClearAll = {
                    history = emptyList()
                    prefs.saveHistory(emptyList())
                },
            )
        }
    }

    if (showSettings) {
        SettingsDialog(
            initialUrl = serverUrl,
            onDismiss = { showSettings = false },
            onSave = { newUrl ->
                serverUrl = newUrl.trim().trimEnd('/')
                prefs.setServerUrl(serverUrl)
                showSettings = false
                scope.launch {
                    snackbarHostState.showSnackbar("Server manzili saqlandi")
                }
            },
            onTestConnection = { testUrl ->
                repo.checkHealth(testUrl)
            },
        )
    }
}

@Composable
private fun SynthesizeTab(
    modifier: Modifier = Modifier,
    inputText: String,
    onInputChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    selectedVoice: VoiceOption,
    onVoiceSelect: (VoiceOption) -> Unit,
    speechRate: Float,
    onRateChange: (Float) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    onGenerateClick: () -> Unit,
    currentAudioFile: File?,
    currentAudioVoice: String,
    isPlaying: Boolean,
    positionMs: Int,
    durationMs: Int,
    onPlayPause: () -> Unit,
    onSeek: (Int) -> Unit,
    onSaveMp3: () -> Unit,
    onShareMp3: () -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Text input card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Matn kiriting",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row {
                        TextButton(
                            onClick = onPasteClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Qo'yish")
                        }
                        if (inputText.isNotEmpty()) {
                            IconButton(
                                onClick = { onInputChange("") },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Tozalash",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    placeholder = {
                        Text("O'zbek tilida (lotin yoki kirill) matn yozing...")
                    },
                    shape = RoundedCornerShape(14.dp),
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SampleTexts.forEach { (label, sample) ->
                            AssistChip(
                                onClick = { onInputChange(sample) },
                                label = { Text(label) },
                            )
                        }
                    }
                    Text(
                        text = "${inputText.length}/$MAX_TEXT_LENGTH",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Voice selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Ovozni tanlang",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UzbekVoices.forEach { voice ->
                    VoiceCard(
                        modifier = Modifier.weight(1f),
                        voice = voice,
                        selected = voice.id == selectedVoice.id,
                        onClick = { onVoiceSelect(voice) },
                    )
                }
            }
        }

        // Speed slider card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "O'qish tezligi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2fx", speechRate),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Slider(
                    value = speechRate,
                    onValueChange = { raw ->
                        val snapped = (raw * 20).toInt() / 20f
                        onRateChange(snapped.coerceIn(0.5f, 2.0f))
                    },
                    valueRange = 0.5f..2.0f,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Sekin (0.5x)", style = MaterialTheme.typography.labelSmall)
                    Text("Oddiy (1.0x)", style = MaterialTheme.typography.labelSmall)
                    Text("Tez (2.0x)", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Error message
        AnimatedVisibility(visible = errorMessage != null) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        // Generate button
        Button(
            onClick = onGenerateClick,
            enabled = !isLoading && inputText.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Ovoz yaratilmoqda...")
            } else {
                Icon(imageVector = Icons.Rounded.VolumeUp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ovozga aylantirish",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Audio player card
        AnimatedVisibility(visible = currentAudioFile != null) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalIconButton(
                            onClick = onPlayPause,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pauza" else "Tinglash",
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tayyor audio ($currentAudioVoice)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                    }

                    if (durationMs > 0) {
                        Slider(
                            value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                            onValueChange = { onSeek(it.toInt()) },
                            valueRange = 0f..durationMs.toFloat(),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onSaveMp3,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("MP3 saqlash")
                        }
                        OutlinedButton(
                            onClick = onShareMp3,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ulashish")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun VoiceCard(
    modifier: Modifier = Modifier,
    voice: VoiceOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (voice.gender == "Ayol") Icons.Rounded.Mic else Icons.Rounded.Person,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = voice.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${voice.gender} • ${voice.description}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HistoryTab(
    modifier: Modifier = Modifier,
    items: List<HistoryItem>,
    onReplay: (HistoryItem) -> Unit,
    onDelete: (HistoryItem) -> Unit,
    onClearAll: () -> Unit,
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    if (items.isEmpty()) {
        Box(
            modifier = modifier.padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Tarix hozircha bo'sh",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ovozga aylantirgan matnlaringiz shu yerda saqlanadi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "So'nggi matnlar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = onClearAll) {
                    Text("Hammasini tozalash")
                }
            }
        }

        items(items, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${item.voiceName} • ${String.format(Locale.US, "%.2fx", item.rate)} • ${dateFormat.format(Date(item.timestamp))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row {
                            IconButton(
                                onClick = { onReplay(item) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Qayta o'qish",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(
                                onClick = { onDelete(item) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "O'chirish",
                                    tint = MaterialTheme.colorScheme.error,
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
private fun SettingsDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onTestConnection: suspend (String) -> Result<String>,
) {
    var url by remember { mutableStateOf(initialUrl) }
    var testStatus by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Server sozlamalari") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Ovozchi TTS backend server manzilini kiriting (Render, Railway yoki lokal IP):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        testStatus = null
                    },
                    label = { Text("Server URL") },
                    placeholder = { Text("https://ovozchi-tts-api.onrender.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = {
                        isTesting = true
                        testStatus = null
                        scope.launch {
                            val res = onTestConnection(url)
                            isTesting = false
                            testStatus = res.fold(
                                onSuccess = { "✅ $it" },
                                onFailure = { "❌ Ulanib bo'lmadi: ${it.localizedMessage}" },
                            )
                        }
                    },
                    enabled = !isTesting && url.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tekshirilmoqda...")
                    } else {
                        Text("Ulanishni tekshirish")
                    }
                }
                if (testStatus != null) {
                    Text(
                        text = testStatus.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(url) },
                enabled = url.isNotBlank(),
            ) {
                Text("Saqlash")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Bekor qilish")
            }
        },
    )
}

private fun formatTime(ms: Int): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
