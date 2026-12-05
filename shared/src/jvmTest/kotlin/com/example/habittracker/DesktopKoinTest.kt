package com.example.habittracker

import com.example.habittracker.data.HabitRepository
import com.example.habittracker.di.startDesktopKoin
import java.nio.file.Files
import kotlin.test.Test
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatform

class DesktopKoinTest {
    @Test
    fun realGraphResolves() {
        val home = System.getProperty("user.home")
        System.setProperty("user.home", Files.createTempDirectory("habits").toString())
        try {
            startDesktopKoin()
            KoinPlatform.getKoin().get<HabitRepository>()
        } finally {
            stopKoin()
            System.setProperty("user.home", home)
        }
    }
}
