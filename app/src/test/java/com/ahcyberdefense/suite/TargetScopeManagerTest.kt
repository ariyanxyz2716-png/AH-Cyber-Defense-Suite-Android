package com.ahcyberdefense.suite

import com.ahcyberdefense.suite.security.TargetScopeManager
import com.ahcyberdefense.suite.security.TargetScopeManager.ScopeDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetScopeManagerTest {

    @Test
    fun normalizeUrl_stripsQueryAndFragment() {
        assertEquals(
            "https://example.com/path",
            TargetScopeManager.normalizeUrl("https://example.com/path?pid=123&x=1#frag")
        )
    }

    @Test
    fun normalizeUrl_lowercasesSchemeAndHost() {
        assertEquals(
            "https://example.com",
            TargetScopeManager.normalizeUrl("HTTPS://Example.COM")
        )
    }

    @Test
    fun normalizeUrl_addsHttpsWhenMissing() {
        assertEquals("https://example.com", TargetScopeManager.normalizeUrl("example.com"))
    }

    @Test
    fun normalizeUrl_rejectsBadInput() {
        assertNull(TargetScopeManager.normalizeUrl(""))
        assertNull(TargetScopeManager.normalizeUrl("   "))
        assertNull(TargetScopeManager.normalizeUrl("ftp://example.com"))
        assertNull(TargetScopeManager.normalizeUrl("javascript:alert(1)"))
        assertNull(TargetScopeManager.normalizeUrl("https://exa mple.com"))
        assertNull(TargetScopeManager.normalizeUrl("not a url"))
    }

    @Test
    fun isValidTarget_acceptsHttpAndHttps() {
        assertTrue(TargetScopeManager.isValidTarget("https://example.com"))
        assertTrue(TargetScopeManager.isValidTarget("http://localhost:8080"))
        assertFalse(TargetScopeManager.isValidTarget("gopher://example.com"))
    }

    @Test
    fun authorize_requiresConfirmation() {
        val denied = TargetScopeManager.authorize("https://example.com", confirmed = false)
        assertTrue(denied is ScopeDecision.Denied)
        val allowed = TargetScopeManager.authorize("https://example.com?a=b", confirmed = true)
        assertEquals(
            ScopeDecision.Allowed("https://example.com"),
            allowed
        )
    }

    @Test
    fun canEnterWorkflow_requiresAuthorizationWhenSafeModeOn() {
        val authorized = setOf("https://example.com")
        assertTrue(
            TargetScopeManager.canEnterWorkflow("https://example.com", authorized, true)
                is ScopeDecision.Allowed
        )
        val denied = TargetScopeManager.canEnterWorkflow("https://other.com", authorized, true)
        assertTrue(denied is ScopeDecision.Denied)
        assertEquals("target not authorized", (denied as ScopeDecision.Denied).reason)
    }

    @Test
    fun canEnterWorkflow_invalidUrlIsDenied() {
        val denied = TargetScopeManager.canEnterWorkflow(":::", emptySet(), true)
        assertTrue(denied is ScopeDecision.Denied)
    }

    @Test
    fun hostOf_returnsLowercaseHost() {
        assertEquals("example.com", TargetScopeManager.hostOf("https://Example.COM/path"))
        assertNull(TargetScopeManager.hostOf("not a url"))
    }
}
