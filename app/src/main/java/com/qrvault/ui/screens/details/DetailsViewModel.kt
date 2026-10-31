package com.qrvault.ui.screens.details

import android.content.Context
import android.content.Intent
import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.qrvault.R
import com.qrvault.data.local.database.QrItem
import com.qrvault.data.repository.QrRepository
import com.qrvault.ui.appContainer
import com.qrvault.util.AndroidBankLaunchEnvironment
import com.qrvault.util.BankApp
import com.qrvault.util.LaunchGate
import com.qrvault.util.SmartBankLauncher
import com.qrvault.util.SmartLaunchResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailsViewModel(
    private val repository: QrRepository,
    itemId: Long,
    private val bankLauncher: SmartBankLauncher,
    private val launchFeedbackMillis: Long = LAUNCH_FEEDBACK_MILLIS,
) : ViewModel() {

    private val itemFlow = repository.observeAll()
        .map { items -> items.firstOrNull { it.id == itemId } }

    val item: StateFlow<QrItem?> = itemFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var lastItem: QrItem? = null

    init {
        viewModelScope.launch {
            itemFlow.collect { current -> if (current != null) lastItem = current }
        }
    }

    private val _events = MutableSharedFlow<DetailsEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<DetailsEvent> = _events

    sealed interface DetailsEvent {
        data object Deleted : DetailsEvent
        data object Failed : DetailsEvent
        data class PayResult(val result: SmartLaunchResult) : DetailsEvent
    }

    private val payGate = LaunchGate()

    /** True while a Pay launch attempt is active; the UI shows progress and ignores taps. */
    val paying: StateFlow<Boolean> = payGate.active

    /**
     * Opens the linked banking app (scanner if a verified mechanism exists, else its launcher).
     * Never initiates a payment. Repeated taps during an active attempt are ignored.
     */
    fun onPayClicked() {
        val current = lastItem ?: return
        if (!payGate.tryEnter()) return
        viewModelScope.launch {
            try {
                val result = bankLauncher.launch(BankApp.fromKey(current.bankApp))
                _events.tryEmit(DetailsEvent.PayResult(result))
                // Keep the progress state briefly so it is visible and a double tap cannot relaunch.
                delay(launchFeedbackMillis)
            } finally {
                payGate.exit()
            }
        }
    }

    fun createShareIntent(context: Context): Intent? {
        val current = lastItem ?: return null
        val uri = repository.shareUriFor(current)
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun delete() {
        viewModelScope.launch {
            val current = lastItem
            if (current == null) {
                _events.tryEmit(DetailsEvent.Failed)
                return@launch
            }
            repository.deleteQr(current)
                .onSuccess { _events.tryEmit(DetailsEvent.Deleted) }
                .onFailure { _events.tryEmit(DetailsEvent.Failed) }
        }
    }

    companion object {
        private const val LAUNCH_FEEDBACK_MILLIS = 700L

        fun factory(itemId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                DetailsViewModel(
                    repository = appContainer().repository,
                    itemId = itemId,
                    bankLauncher = SmartBankLauncher(AndroidBankLaunchEnvironment(app)),
                )
            }
        }
    }
}