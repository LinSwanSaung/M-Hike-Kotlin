package com.comp1786.mhike

import android.app.Application
import com.comp1786.mhike.data.database.AppDatabase
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.Observation
import com.comp1786.mhike.data.repository.HikeRepository
import com.comp1786.mhike.data.repository.SpotRepository
import com.comp1786.mhike.utils.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import java.util.Calendar
import java.util.Date

class MHikeApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database by lazy {
        try {
            AppDatabase.getDatabase(applicationContext)
        } catch (e: Exception) {
            println("M-Hike: Database creation failed: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }

    val hikeRepository by lazy {
        try {
            HikeRepository(database.hikeDao(), database.observationDao())
        } catch (e: Exception) {
            println("M-Hike: Repository creation failed: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }

    val spotRepository by lazy {
        try {
            SpotRepository(database.spotDao())
        } catch (e: Exception) {
            println("M-Hike: SpotRepository creation failed: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }

    override fun onCreate() {
        super.onCreate()

        Configuration.getInstance().load(
            applicationContext,
            getSharedPreferences("osmdroid", MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = "M-Hike Android App"

        applicationScope.launch {
            try {
                populateSampleDataSafely()
                println("M-Hike: Application initialization completed successfully")
            } catch (e: Exception) {
                println("M-Hike: Application initialization failed: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    private suspend fun populateSampleDataSafely() {
        try {
            val hikeCount = database.hikeDao().getHikeCount()
            println("M-Hike: Current hike count: $hikeCount")

            if (hikeCount == 0) {
                println("M-Hike: Populating sample data...")
                populateSampleData()
            } else {
                println("M-Hike: Sample data already exists, updating completed hikes...")
                updateExistingSampleHikes()
            }
        } catch (e: Exception) {
            println("M-Hike: Error checking/populating sample data: ${e.message}")
            e.printStackTrace()
        }
    }
    
    private suspend fun updateExistingSampleHikes() {
        try {
            val allHikes = database.hikeDao().getAllHikes().first()
            
            val completedSampleHikeNames = setOf(
                "Sunset Ridge Trail",
                "Waterfall Creek Walk",
                "Three Sisters Lookout",
                "Grand Canyon Track",
                "Mount Challenge Summit",
                "Coastal Cliff Walk",
                "Mackenzie Falls Circuit",
                "Pinnacles Lookout",
                "Alpine Lakes Circuit",
                "Mount Kosciuszko Summit",
                "Lamington Plateau Circuit",
                "Natural Bridge Circuit",
                "Flinders Ranges Trek",
                "Valley of the Giants",
                "Cradle Mountain Summit"
            )
            
            fun getEndTimeIsoForDate(dateIso: String): String? {
                val hikeDate = com.comp1786.mhike.utils.DateUtils.parseIsoDate(dateIso) ?: return null
                val endTime = Calendar.getInstance().apply {
                    time = hikeDate
                    set(Calendar.HOUR_OF_DAY, 14)
                    set(Calendar.MINUTE, 30)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return com.comp1786.mhike.utils.DateUtils.formatDateTimeToIso(endTime.time)
            }
            
            // Collect all hikes that need updating
            val hikesToUpdate = mutableListOf<Hike>()
            allHikes.forEach { hike ->
                if (completedSampleHikeNames.contains(hike.name) && 
                    hike.endTimeIso.isNullOrBlank() && 
                    hike.startTimeIso.isNullOrBlank()) {
                    val endTimeIso = getEndTimeIsoForDate(hike.dateIso)
                    if (endTimeIso != null) {
                        hikesToUpdate.add(hike.copy(endTimeIso = endTimeIso))
                    }
                }
            }
            
            // Update all hikes sequentially (already on IO dispatcher, so won't block main thread)
            if (hikesToUpdate.isNotEmpty()) {
                hikesToUpdate.forEach { updatedHike ->
                    database.hikeDao().updateHike(updatedHike)
                }
                println("M-Hike: Updated ${hikesToUpdate.size} sample hikes with endTimeIso")
            }
        } catch (e: Exception) {
            println("M-Hike: Error updating existing sample hikes: ${e.message}")
            e.printStackTrace()
        }
    }

    private suspend fun populateSampleData() {
        val hikeCount = database.hikeDao().getHikeCount()

        if (hikeCount == 0) {
            fun getEndTimeIsoForDate(dateIso: String, shouldBeCompleted: Boolean): String? {
                if (!shouldBeCompleted) return null
                
                val hikeDate = com.comp1786.mhike.utils.DateUtils.parseIsoDate(dateIso) ?: return null
                val endTime = Calendar.getInstance().apply {
                    time = hikeDate
                    set(Calendar.HOUR_OF_DAY, 14)
                    set(Calendar.MINUTE, 30)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return com.comp1786.mhike.utils.DateUtils.formatDateTimeToIso(endTime.time)
            }
            
            val sampleHikes = listOf(
                Hike(
                    name = "Sunset Ridge Trail",
                    location = "Blue Mountains, NSW",
                    dateIso = "2024-10-01",
                    parking = 1,
                    lengthKm = 8.5,
                    difficulty = "Medium",
                    description = "A beautiful trail offering stunning sunset views from the ridge. The path winds through eucalyptus forests before opening up to panoramic vistas.",
                    terrainType = "Rocky and bushland",
                    estimatedDuration = "3-4 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-10-01", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Waterfall Creek Walk",
                    location = "Royal National Park, NSW",
                    dateIso = "2024-09-22",
                    parking = 1,
                    lengthKm = 4.2,
                    difficulty = "Easy",
                    description = "A gentle walk following the creek to a spectacular waterfall. Perfect for families and beginners.",
                    terrainType = "Creek side path",
                    estimatedDuration = "2 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-09-22", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Three Sisters Lookout",
                    location = "Katoomba, NSW",
                    dateIso = "2024-10-08",
                    parking = 1,
                    lengthKm = 2.1,
                    difficulty = "Easy",
                    description = "Iconic Blue Mountains walk to the famous Three Sisters rock formation. Wheelchair accessible sections available.",
                    terrainType = "Paved walkway",
                    estimatedDuration = "1 hour",
                    endTimeIso = getEndTimeIsoForDate("2024-10-08", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Grand Canyon Track",
                    location = "Blackheath, NSW",
                    dateIso = "2024-09-30",
                    parking = 1,
                    lengthKm = 6.3,
                    difficulty = "Medium",
                    description = "Spectacular canyon walk through temperate rainforest with creek crossings and dramatic cliff views.",
                    terrainType = "Rocky creek crossings",
                    estimatedDuration = "3 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-09-30", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Mount Challenge Summit",
                    location = "Grampians, VIC",
                    dateIso = "2024-08-10",
                    parking = 0,
                    lengthKm = 12.3,
                    difficulty = "Hard",
                    description = "A challenging ascent to the highest peak in the region. Requires good fitness and hiking experience.",
                    terrainType = "Steep rocky terrain",
                    estimatedDuration = "6-8 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-08-10", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Coastal Cliff Walk",
                    location = "Great Ocean Road, VIC",
                    dateIso = "2024-10-05",
                    parking = 1,
                    lengthKm = 6.7,
                    difficulty = "Easy",
                    description = "Spectacular coastal views along dramatic cliffs. Watch for whales during migration season!",
                    terrainType = "Coastal pathway",
                    estimatedDuration = "2.5 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-10-05", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Mackenzie Falls Circuit",
                    location = "Grampians, VIC",
                    dateIso = "2024-09-18",
                    parking = 1,
                    lengthKm = 3.8,
                    difficulty = "Medium",
                    description = "Loop walk to the spectacular Mackenzie Falls, one of Victoria's largest waterfalls.",
                    terrainType = "Rocky steps and boardwalks",
                    estimatedDuration = "2 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-09-18", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Pinnacles Lookout",
                    location = "Grampians, VIC",
                    dateIso = "2024-10-03",
                    parking = 1,
                    lengthKm = 4.4,
                    difficulty = "Hard",
                    description = "Steep climb to dramatic rock formations with 360-degree views of the Grampians ranges.",
                    terrainType = "Steep rocky ascent",
                    estimatedDuration = "3 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-10-03", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Alpine Lakes Circuit",
                    location = "Kosciuszko National Park, NSW",
                    dateIso = "2024-09-15",
                    parking = 1,
                    lengthKm = 15.2,
                    difficulty = "Hard",
                    description = "A challenging circuit through pristine alpine lakes. Best done in warmer months.",
                    terrainType = "Alpine terrain",
                    estimatedDuration = "7-9 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-09-15", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Mount Kosciuszko Summit",
                    location = "Kosciuszko National Park, NSW",
                    dateIso = "2024-08-25",
                    parking = 1,
                    lengthKm = 13.0,
                    difficulty = "Medium",
                    description = "Walk to Australia's highest peak. Well-maintained path with stunning alpine scenery.",
                    terrainType = "Alpine pathway",
                    estimatedDuration = "5-6 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-08-25", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Lamington Plateau Circuit",
                    location = "Lamington National Park, QLD",
                    dateIso = "2024-09-12",
                    parking = 1,
                    lengthKm = 17.1,
                    difficulty = "Hard",
                    description = "Full day hike through ancient Gondwana rainforest with spectacular tree-top canopy walks.",
                    terrainType = "Rainforest tracks",
                    estimatedDuration = "8-10 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-09-12", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Natural Bridge Circuit",
                    location = "Springbrook National Park, QLD",
                    dateIso = "2024-10-02",
                    parking = 1,
                    lengthKm = 1.0,
                    difficulty = "Easy",
                    description = "Short walk to a natural rock arch and waterfall. Famous for glow-worm cave at night.",
                    terrainType = "Boardwalk and steps",
                    estimatedDuration = "30 minutes",
                    endTimeIso = getEndTimeIsoForDate("2024-10-02", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Flinders Ranges Trek",
                    location = "Wilpena Pound, SA",
                    dateIso = "2024-08-20",
                    parking = 1,
                    lengthKm = 19.2,
                    difficulty = "Hard",
                    description = "Epic trek through the ancient Flinders Ranges with Aboriginal cultural sites and stunning desert landscapes.",
                    terrainType = "Desert mountain terrain",
                    estimatedDuration = "10-12 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-08-20", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Valley of the Giants",
                    location = "Walpole, WA",
                    dateIso = "2024-09-08",
                    parking = 1,
                    lengthKm = 2.4,
                    difficulty = "Easy",
                    description = "Walk among massive tingle trees on elevated walkways 40 meters above the forest floor.",
                    terrainType = "Elevated walkways",
                    estimatedDuration = "1.5 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-09-08", shouldBeCompleted = true)
                ),
                Hike(
                    name = "Cradle Mountain Summit",
                    location = "Cradle Mountain-Lake St Clair, TAS",
                    dateIso = "2024-08-15",
                    parking = 1,
                    lengthKm = 12.9,
                    difficulty = "Hard",
                    description = "Challenging climb to Tasmania's iconic Cradle Mountain peak with breathtaking wilderness views.",
                    terrainType = "Alpine rocky terrain",
                    estimatedDuration = "8 hours",
                    endTimeIso = getEndTimeIsoForDate("2024-08-15", shouldBeCompleted = true)
                )
            )

            sampleHikes.forEach { hike ->
                database.hikeDao().insertHike(hike)
            }

            val sampleObservations = listOf(
                // Sunset Ridge Trail observations
                Observation(
                    hikeId = sampleHikes[0].id,
                    text = "Beautiful wildflowers in bloom along the trail",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Perfect weather for photography - saw wattle and grevillea flowering"
                ),
                Observation(
                    hikeId = sampleHikes[0].id,
                    text = "Spotted a lyrebird displaying near the creek crossing",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Amazing bird behavior - stayed still for 5 minutes"
                ),

                // Waterfall Creek Walk observations
                Observation(
                    hikeId = sampleHikes[1].id,
                    text = "Water level quite high after recent rain",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Waterfall was spectacular - much higher flow than usual"
                ),
                Observation(
                    hikeId = sampleHikes[1].id,
                    text = "Saw fresh wombat droppings near the picnic area",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Evidence of nocturnal wildlife activity"
                ),

                // Mount Challenge Summit observations
                Observation(
                    hikeId = sampleHikes[4].id,
                    text = "Spotted several native birds near summit",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Clear visibility across the valley - saw wedge-tailed eagles soaring"
                ),
                Observation(
                    hikeId = sampleHikes[4].id,
                    text = "Rock cairns marking the route were very helpful",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Navigation was easier than expected thanks to clear markers"
                ),

                // Coastal Cliff Walk observations
                Observation(
                    hikeId = sampleHikes[5].id,
                    text = "Saw a pod of whales migrating south",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Amazing wildlife spotting opportunity - humpback whales with calves"
                ),
                Observation(
                    hikeId = sampleHikes[5].id,
                    text = "Strong coastal winds - bring windproof jacket",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Weather changed quickly from calm to very windy"
                ),

                // Alpine Lakes Circuit observations
                Observation(
                    hikeId = sampleHikes[8].id,
                    text = "Snow patches still visible in sheltered areas",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Bring warm layers even in late spring - temperature dropped significantly"
                ),
                Observation(
                    hikeId = sampleHikes[8].id,
                    text = "Crystal clear alpine lake reflections",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Perfect mirror reflections of surrounding peaks - stunning photography"
                ),

                // Lamington Plateau Circuit observations
                Observation(
                    hikeId = sampleHikes[10].id,
                    text = "Incredible diversity of bird species in rainforest",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Heard at least 15 different bird calls - paradise for birdwatchers"
                ),

                // Cradle Mountain Summit observations
                Observation(
                    hikeId = sampleHikes[14].id,
                    text = "Weather changed rapidly - visibility dropped to 20m",
                    timestampIso = DateUtils.getCurrentDateTimeIso(),
                    comments = "Typical Tasmanian mountain weather - be prepared for anything"
                )
            )

            // Insert sample observations
            sampleObservations.forEach { observation ->
                database.observationDao().insertObservation(observation)
            }
        }
    }
}
