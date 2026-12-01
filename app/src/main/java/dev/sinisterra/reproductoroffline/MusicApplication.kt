package dev.sinisterra.reproductoroffline

import android.app.Application
import androidx.room.Room
import dev.sinisterra.reproductoroffline.data.MusicRepository
import dev.sinisterra.reproductoroffline.data.local.MusicDatabase

class MusicApplication : Application() {
    val database by lazy {
        Room.databaseBuilder(this, MusicDatabase::class.java, "luma-library.db").build()
    }

    val musicRepository by lazy {
        MusicRepository(this, database.musicDao())
    }
}
