package com.voidwalls.app.data.model

enum class StationType {
    STREAM,
    PROCEDURAL,
}

data class RadioStation(
    val id: String,
    val number: String,
    val name: String,
    val tagline: String,
    val sublabel: String,
    val type: StationType,
    val streamUrl: String? = null,
    val mount: String? = null,
)

object RadioStations {
    val all: List<RadioStation> = listOf(
        RadioStation(
            id = "nightride",
            number = "01",
            name = "NIGHTRIDE // SYNTHWAVE",
            tagline = "24/7 RETROWAVE & 80S OUTRUN",
            sublabel = "Live Synthwave · Chiptune · Neon Electro",
            type = StationType.STREAM,
            streamUrl = "https://stream.rekt.network/nightride.mp3",
            mount = "nightride.mp3",
        ),
        RadioStation(
            id = "chillsynth",
            number = "02",
            name = "NEO_TOKYO // CHILLSYNTH",
            tagline = "24/7 LOFI AMBIENT & DOWNTEMPO",
            sublabel = "Chillwave · Relaxing Beats · Tape Drift",
            type = StationType.STREAM,
            streamUrl = "https://stream.rekt.network/chillsynth.mp3",
            mount = "chillsynth.mp3",
        ),
        RadioStation(
            id = "darksynth",
            number = "03",
            name = "THE_GRID // DARKSYNTH",
            tagline = "24/7 AGGRESSIVE CYBERPUNK",
            sublabel = "Heavy Darksynth · Industrial Cyber Bass",
            type = StationType.STREAM,
            streamUrl = "https://stream.rekt.network/darksynth.mp3",
            mount = "darksynth.mp3",
        ),
        RadioStation(
            id = "datawave",
            number = "04",
            name = "DATAWAVE // CYBER_ELECTRO",
            tagline = "24/7 DYSTOPIAN ELECTRONIC",
            sublabel = "Cyber Electro · Darkwave · Future Beats",
            type = StationType.STREAM,
            streamUrl = "https://stream.rekt.network/datawave.mp3",
            mount = "datawave.mp3",
        ),
        RadioStation(
            id = "rekt_dnb",
            number = "05",
            name = "OVERDRIVE // CYBER_DNB",
            tagline = "24/7 DRUM & BASS NEUROFUNK",
            sublabel = "High-BPM Drum & Bass · Heavy Basslines",
            type = StationType.STREAM,
            streamUrl = "https://stream.rekt.network/rekt.mp3",
            mount = "rekt.mp3",
        ),
        RadioStation(
            id = "cyber_drone",
            number = "06",
            name = "SECTOR_07 // CYBER_DRONE",
            tagline = "BLADE RUNNER AMBIENT",
            sublabel = "D-Minor Detuned Pads · Breathing Filter Sweep",
            type = StationType.PROCEDURAL,
        ),
        RadioStation(
            id = "lofi_tape",
            number = "07",
            name = "RAINY_ROOF // LOFI_TAPE",
            tagline = "WARM RAINY CHILL",
            sublabel = "Fmaj7/Em7 Electric Piano · Vinyl Flutter",
            type = StationType.PROCEDURAL,
        ),
        RadioStation(
            id = "anime_dream",
            number = "08",
            name = "CELESTIAL // ANIME_DREAM",
            tagline = "SHINKAI GLASS CHIMES",
            sublabel = "Major Shimmer · Crystalline Star Bells",
            type = StationType.PROCEDURAL,
        ),
        RadioStation(
            id = "dark_industrial",
            number = "09",
            name = "THE_ABYSS // DARK_INDUSTRIAL",
            tagline = "SUB-BASS DYSTOPIA",
            sublabel = "55Hz Analog Drone · Dissonant Tension",
            type = StationType.PROCEDURAL,
        ),
        RadioStation(
            id = "synthwave_outrun",
            number = "10",
            name = "OUTRUN_84 // SYNTHWAVE",
            tagline = "NEON HIGHWAY CHASE",
            sublabel = "Analog Arp Bass · 80s Cyber Chords",
            type = StationType.PROCEDURAL,
        ),
    )

    fun byId(id: String): RadioStation = all.firstOrNull { it.id == id } ?: all.first()
}
