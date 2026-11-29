package com.techtrest.privamatic.ui.utils

import android.content.ActivityNotFoundException
import android.provider.Settings
import com.techtrest.privamatic.data.model.ActionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

/** Spec section 5: each settings button tries its chain and falls through on any refusal. */
class IntentHelperTest {

    @Test
    fun `the chain falls through on SecurityException`() {
        val tried = mutableListOf<String>()
        val opened = IntentHelper.launchFirst(listOf("specific", "fallback")) {
            tried += it
            if (it == "specific") throw SecurityException("needs a system permission")
        }
        assertEquals(1, opened)
        assertEquals(listOf("specific", "fallback"), tried)
    }

    @Test
    fun `the chain falls through on ActivityNotFoundException`() {
        val opened = IntentHelper.launchFirst(listOf("a", "b", "c")) {
            if (it == "a") throw mock(ActivityNotFoundException::class.java)
            if (it == "b") throw SecurityException()
        }
        assertEquals(2, opened)
    }

    @Test
    fun `nothing opens when every step refuses`() {
        assertNull(IntentHelper.launchFirst(listOf("a", "b")) { throw SecurityException() })
    }

    @Test
    fun `the first page that opens wins`() {
        assertEquals(0, IntentHelper.launchFirst(listOf("a", "b")) { })
    }

    @Test
    fun `screen lock opens the set-lock page, then security, then Settings`() {
        assertEquals(
            listOf("android.app.action.SET_NEW_PASSWORD", Settings.ACTION_SECURITY_SETTINGS, Settings.ACTION_SETTINGS),
            IntentHelper.chainFor(ActionType.SCREEN_LOCK_SETTINGS, null, 28).map { it.action }
        )
    }

    @Test
    fun `biometrics enrol depends on the Android version`() {
        fun chain(sdk: Int) = IntentHelper.chainFor(ActionType.BIOMETRIC_ENROLL, null, sdk).map { it.action }
        assertEquals(Settings.ACTION_BIOMETRIC_ENROLL, chain(30).first())
        @Suppress("DEPRECATION")
        assertEquals(Settings.ACTION_FINGERPRINT_ENROLL, chain(29).first())
        assertEquals(Settings.ACTION_SECURITY_SETTINGS, chain(27).first())
    }

    @Test
    fun `VPN opens VPN settings, then network settings`() {
        assertEquals(
            listOf(Settings.ACTION_VPN_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS),
            IntentHelper.chainFor(ActionType.VPN_SETTINGS, null, 35).map { it.action }
        )
    }

    @Test
    fun `system update is tried only through a real system handler`() {
        val first = IntentHelper.chainFor(ActionType.SYSTEM_UPDATE, null, 35).first()
        assertEquals("android.settings.SYSTEM_UPDATE_SETTINGS", first.action)
        assertTrue(first.needsSystemHandler)
    }

    @Test
    fun `every action has a page to try, and none asks for a password complexity`() {
        for (type in ActionType.entries) for (sdk in listOf(26, 28, 29, 30, 37)) {
            val chain = IntentHelper.chainFor(type, "com.example", sdk)
            assertTrue("$type on $sdk", chain.isNotEmpty())
            assertTrue("$type on $sdk", chain.none { "PASSWORD_COMPLEXITY" in it.toString() })
        }
    }

    // Review round 1, M1: a fallback section 5 names is a normal landing; only the top-level
    // Settings page gets the "closest Settings page" toast

    @Test
    fun `no toast when a three-step chain opens its named fallback`() {
        val chain = IntentHelper.chainFor(ActionType.VPN_SETTINGS, null, 35)
        assertEquals(3, chain.size)
        assertFalse(IntentHelper.showsNearestPageToast(chain, 1))
    }

    @Test
    fun `no toast for the first page`() {
        val chain = IntentHelper.chainFor(ActionType.SCREEN_LOCK_SETTINGS, null, 28)
        assertFalse(IntentHelper.showsNearestPageToast(chain, 0))
    }

    @Test
    fun `toast when the chain ends at the top-level Settings page`() {
        for (type in listOf(ActionType.VPN_SETTINGS, ActionType.SCREEN_LOCK_SETTINGS, ActionType.NOTIFICATION_LISTENER)) {
            val chain = IntentHelper.chainFor(type, null, 35)
            assertEquals(Settings.ACTION_SETTINGS, chain.last().action)
            assertTrue("$type", IntentHelper.showsNearestPageToast(chain, chain.lastIndex))
        }
    }
}
