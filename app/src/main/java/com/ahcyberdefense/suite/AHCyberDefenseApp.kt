package com.ahcyberdefense.suite

import android.app.Application
import com.ahcyberdefense.suite.data.local.db.AHCyberDatabase
import com.ahcyberdefense.suite.data.local.preferences.SettingsDataStore
import com.ahcyberdefense.suite.data.repository.ExternalToolRepositoryImpl
import com.ahcyberdefense.suite.data.repository.ScanRepositoryImpl
import com.ahcyberdefense.suite.data.repository.SettingsRepositoryImpl
import com.ahcyberdefense.suite.domain.ai.LocalRuleBasedAnalystEngine
import com.ahcyberdefense.suite.domain.ai.SecurityAnalystEngine
import com.ahcyberdefense.suite.domain.engine.ScanExecutionEngine
import com.ahcyberdefense.suite.data.repository.AuditRepositoryImpl
import com.ahcyberdefense.suite.data.repository.ReportRepositoryImpl
import com.ahcyberdefense.suite.data.repository.TargetRepositoryImpl
import com.ahcyberdefense.suite.domain.report.FindingSignature
import com.ahcyberdefense.suite.domain.repository.AuditRepository
import com.ahcyberdefense.suite.domain.repository.ExternalToolRepository
import com.ahcyberdefense.suite.domain.repository.ReportRepository
import com.ahcyberdefense.suite.domain.repository.TargetRepository
import com.ahcyberdefense.suite.domain.repository.ScanRepository
import com.ahcyberdefense.suite.domain.repository.SettingsRepository
import com.ahcyberdefense.suite.security.ApkAnalyzer
import com.ahcyberdefense.suite.security.SourceCodeAnalyzer
import com.ahcyberdefense.suite.security.WebsiteSecurityScanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application-level lightweight dependency container (no heavy DI framework required).
 */
class AHCyberDefenseApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: AHCyberDatabase
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var scanRepository: ScanRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var externalToolRepository: ExternalToolRepository
        private set
    lateinit var websiteScanner: WebsiteSecurityScanner
        private set
    lateinit var apkAnalyzer: ApkAnalyzer
        private set
    lateinit var sourceCodeAnalyzer: SourceCodeAnalyzer
        private set
    lateinit var aiAnalystEngine: SecurityAnalystEngine
        private set
    lateinit var executionEngine: ScanExecutionEngine
        private set
    lateinit var platformDao: com.ahcyberdefense.suite.data.local.db.PlatformDao
        private set
    lateinit var targetRepository: TargetRepository
        private set
    lateinit var auditRepository: AuditRepository
        private set
    lateinit var reportRepository: ReportRepository
        private set

    // De-duplication state for the monitoring loop: identical consecutive
    // findings for the same target are not stored twice in history.
    private var lastSavedTarget: String? = null
    private var lastSavedSignature: String? = null

    override fun onCreate() {
        super.onCreate()
        database = AHCyberDatabase.getInstance(this)
        platformDao = database.platformDao()
        targetRepository = TargetRepositoryImpl(platformDao)
        auditRepository = AuditRepositoryImpl(platformDao)
        reportRepository = ReportRepositoryImpl(platformDao)
        settingsDataStore = SettingsDataStore(this)
        scanRepository = ScanRepositoryImpl(database.scanDao())
        settingsRepository = SettingsRepositoryImpl(settingsDataStore)
        externalToolRepository = ExternalToolRepositoryImpl(database.scanDao())

        websiteScanner = WebsiteSecurityScanner()
        apkAnalyzer = ApkAnalyzer(this)
        sourceCodeAnalyzer = SourceCodeAnalyzer()
        aiAnalystEngine = LocalRuleBasedAnalystEngine()

        executionEngine = ScanExecutionEngine(
            onTick = { cycle, target ->
                if (target.isNotBlank()) {
                    val report = websiteScanner.scan(target)
                    val signature = FindingSignature.of(report.findings)
                    if (target != lastSavedTarget || signature != lastSavedSignature) {
                        lastSavedTarget = target
                        lastSavedSignature = signature
                        scanRepository.saveScanReport(
                            report.copy(summary = "Cycle #$cycle • ${report.summary}")
                        )
                    }
                }
            }
        )

        // Synchronize saved interval preference into the engine safely at startup
        applicationScope.launch {
            val saved = settingsRepository.getCurrentSettings()
            executionEngine.updateInterval(saved.intervalSeconds)
        }
    }
}
