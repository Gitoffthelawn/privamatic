package com.techtrest.privamatic.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Review round 1 of v1.6 run 9, M1: the pager disposes the Dashboard page when the Details tab
 * is shown, so state the Dashboard collects itself restarts from an empty list on every return,
 * and the Biggest wins card and Actions tile briefly show the list without due reviews.
 * The manual review states are MainScreen's, handed down like ActionsScreen's. No Compose test
 * runs on the JVM here, so this pins the structure; the visible result is checked on a phone.
 */
class DashboardCheckStatesTest {

    private val dashboard = File("src/main/java/com/techtrest/privamatic/ui/screens/DashboardScreen.kt").readText()
    private val main = File("src/main/java/com/techtrest/privamatic/ui/screens/MainScreen.kt").readText()

    @Test
    fun `the Dashboard doesn't collect the review states itself`() {
        assertFalse(dashboard.contains("getCheckStates()"))
        assertFalse(dashboard.contains("MaintenanceManager("))
    }

    @Test
    fun `MainScreen hands its review states to the Dashboard`() {
        assertTrue(dashboard.contains("checkStates: List<ManualCheckState>"))
        val dashboardCall = main.substringAfter("0 -> DashboardScreen(").substringBefore("1 -> ActionsScreen(")
        assertTrue(dashboardCall.contains("checkStates = checkStates"))
    }
}
