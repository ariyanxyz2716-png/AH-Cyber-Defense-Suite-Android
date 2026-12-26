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
import com.ahcyberdefense.suite.domain.repository.ExternalToolRepository
import com.ahcyberdefense.suite.domain.repository.ScanRepository
import com.ahcyberdefense.suite.domain.repository.SettingsRepository
import com.ahcyberdefense.suite.security.ApkAnalyzer
import com.ahcyberdefense.suite.security.SourceCodeAnalyzer
import com.ahcyberdefense.suite.security.WebsiteSecurityScanner
import com.ahcyberdefense.suite.security.auth.AuthStore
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
    lateinit var authStore: AuthStore
        private set

    override fun onCreate() {
        super.onCreate()
        authStore = AuthStore(this)
        database = AHCyberDatabase.getInstance(this)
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
                    scanRepository.saveScanReport(
                        report.copy(summary = "Cycle #$cycle • ${report.summary}")
                    )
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
