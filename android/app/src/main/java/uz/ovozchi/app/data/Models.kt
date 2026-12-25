package uz.ovozchi.app.data

data class VoiceOption(
    val id: String,
    val name: String,
    val gender: String,
    val description: String,
)

val UzbekVoices = listOf(
    VoiceOption(
        id = "uz-UZ-MadinaNeural",
        name = "Madina",
        gender = "Ayol",
        description = "Yumshoq va aniq ovoz",
    ),
    VoiceOption(
        id = "uz-UZ-SardorNeural",
        name = "Sardor",
        gender = "Erkak",
        description = "Ravon va jiddiy ovoz",
    ),
)

data class HistoryItem(
    val id: String,
    val text: String,
    val voiceId: String,
    val voiceName: String,
    val rate: Float,
    val timestamp: Long,
)
