package com.ahcyberdefense.suite

import com.ahcyberdefense.suite.domain.model.AuditEntry
import com.ahcyberdefense.suite.domain.repository.AuditRepository
import com.ahcyberdefense.suite.security.AuthorizationAudit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthorizationAuditTest {

    private class FakeAuditRepository : AuditRepository {
        val entries = mutableListOf<AuditEntry>()
        private val flow = MutableStateFlow<List<AuditEntry>>(emptyList())

        override fun observeAudit(): Flow<List<AuditEntry>> = flow

        override suspend fun record(action: String, target: String) {
            entries += AuditEntry(
                action = action,
                target = target,
                timestampEpochMs = 1_700_000_000_000L
            )
            flow.value = entries.toList()
        }

        override suspend fun clearAudit() {
            entries.clear()
            flow.value = emptyList()
        }
    }

    @Test
    fun record_writesNormalizedTarget() = runTest {
        val repo = FakeAuditRepository()
        val audit = AuthorizationAudit(repo)
        audit.record(AuthorizationAudit.ACTION_TARGET_AUTHORIZED, "https://example.com/path?pid=1")
        assertEquals(1, repo.entries.size)
        assertEquals("TARGET_AUTHORIZED", repo.entries[0].action)
        assertEquals("https://example.com/path", repo.entries[0].target)
        assertEquals(1_700_000_000_000L, repo.entries[0].timestampEpochMs)
    }

    @Test
    fun recordDecision_deniedWritesDenialAction() = runTest {
        val repo = FakeAuditRepository()
        val audit = AuthorizationAudit(repo)
        audit.recordDecision(
            com.ahcyberdefense.suite.security.TargetScopeManager.ScopeDecision.Denied("target not authorized"),
            "https://other.com"
        )
        assertEquals(1, repo.entries.size)
        assertEquals("TARGET_AUTHORIZATION_DENIED", repo.entries[0].action)
        assertTrue(repo.entries[0].target.contains("other.com"))
    }
}
