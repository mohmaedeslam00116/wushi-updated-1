package com.example.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates Baseline Profile rules for WuxiaLife startup and primary LifeScreen scrolling CUJ.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(
            packageName = "com.aistudio.wuxialife.kxmpzq",
            includeInStartupProfile = true
        ) {
            pressHome()
            startActivityAndWait()

            // Navigate past main menu if start journey or continue button appears
            val newLifeBtn = device.findObject(By.textContains("New Life"))
                ?: device.findObject(By.textContains("Start"))
            newLifeBtn?.click()
            device.waitForIdle()

            // Scroll main LifeScreen chronicle feed to compile LazyColumn + LifeFeedCard paths
            val feed = device.wait(Until.findObject(By.scrollable(true)), 3_000)
            feed?.apply {
                setGestureMargin(device.displayWidth / 5)
                fling(Direction.DOWN)
                fling(Direction.UP)
            }
        }
    }
}
