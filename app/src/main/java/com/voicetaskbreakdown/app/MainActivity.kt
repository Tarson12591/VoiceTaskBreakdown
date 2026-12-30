package com.voicetaskbreakdown.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voicetaskbreakdown.app.data.local.AppDatabase
import com.voicetaskbreakdown.app.data.preferences.AppPreferences
import com.voicetaskbreakdown.app.data.repository.RoomTodoRepository
import com.voicetaskbreakdown.app.domain.breakdown.HybridTaskBreakdownService
import com.voicetaskbreakdown.app.ui.TodoViewModel
import com.voicetaskbreakdown.app.ui.TodoViewModelFactory
import com.voicetaskbreakdown.app.ui.screens.TodoTimelineScreen
import com.voicetaskbreakdown.app.ui.theme.VoiceTaskTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: TodoViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val preferences = AppPreferences(applicationContext)
        val database = AppDatabase.getInstance(applicationContext)
        val repository = RoomTodoRepository(database.todoDao())
        val breakdownService = HybridTaskBreakdownService(
            apiKeyProvider = { preferences.geminiApiKey },
            modelProvider = { preferences.geminiModel }
        )

        val factory = TodoViewModelFactory(
            repository = repository,
            breakdownService = breakdownService,
            settingsStore = preferences
        )
        viewModel = ViewModelProvider(this, factory)[TodoViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            VoiceTaskTheme(appearance = uiState.appearance) {
                TodoTimelineScreen(
                    uiState = uiState,
                    onOpenCapture = viewModel::openCaptureSheet,
                    onCloseCapture = viewModel::closeCaptureSheet,
                    onSubmitTranscript = viewModel::submitSpokenList,
                    onConfirmPendingDeadline = viewModel::confirmPendingDeadline,
                    onSpokenPendingDeadline = viewModel::submitSpokenDeadlineReply,
                    onDeferPendingDeadline = viewModel::deferPendingDeadline,
                    onStartEditingDeadline = viewModel::startEditingDeadline,
                    onCancelEditingDeadline = viewModel::cancelEditingDeadline,
                    onUpdateExistingDeadline = viewModel::updateExistingDeadline,
                    onSpokenExistingDeadline = viewModel::submitSpokenDeadlineForExisting,
                    onSelectFilter = viewModel::selectFilter,
                    onToggleMiniTask = viewModel::toggleMiniTask,
                    onAddManualMiniTask = viewModel::addManualMiniTask,
                    onDeleteMiniTask = viewModel::deleteMiniTask,
                    onRegenerateMiniTasks = viewModel::regenerateMiniTasks,
                    onDeleteTodo = viewModel::deleteTodo,
                    onOpenSettings = viewModel::openSettingsDialog,
                    onCloseSettings = viewModel::closeSettingsDialog,
                    onSelectFontSize = viewModel::updateFontSize,
                    onSelectColorTheme = viewModel::updateColorTheme,
                    onSelectSurfaceMode = viewModel::updateSurfaceMode,
                    onSaveGeminiConfig = viewModel::saveGeminiConfig,
                    onDismissBanner = viewModel::dismissStatusBanner
                )
            }
        }
    }
}
