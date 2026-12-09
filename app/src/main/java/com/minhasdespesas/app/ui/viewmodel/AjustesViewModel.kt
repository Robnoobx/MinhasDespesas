package com.minhasdespesas.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.minhasdespesas.app.data.local.SettingsDataStore
import com.minhasdespesas.app.data.repository.CategoryRepository
import com.minhasdespesas.app.domain.model.Category
import com.minhasdespesas.app.domain.usecase.BackupAndExportUseCase
import com.minhasdespesas.app.domain.usecase.ColumnMapping
import com.minhasdespesas.app.domain.usecase.ParsedSpreadsheet
import com.minhasdespesas.app.worker.DueReminderWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

data class AjustesUiState(
    val biometricEnabled: Boolean = false,
    val remindersEnabled: Boolean = true,
    val statusMessage: String? = null,
    val parsedSpreadsheet: ParsedSpreadsheet? = null,
    val reportMes: Int = LocalDate.now().monthValue,
    val reportAno: Int = LocalDate.now().year,
    val categories: List<Category> = emptyList()
)

class AjustesViewModel(
    private val settingsDataStore: SettingsDataStore,
    private val categoryRepository: CategoryRepository,
    private val backupAndExportUseCase: BackupAndExportUseCase
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _parsedSpreadsheet = MutableStateFlow<ParsedSpreadsheet?>(null)
    private val _reportPeriod = MutableStateFlow(LocalDate.now().monthValue to LocalDate.now().year)

    private val _prefsAndCats = combine(
        settingsDataStore.biometricEnabled,
        settingsDataStore.remindersEnabled,
        categoryRepository.observeAll()
    ) { bio, rem, cats -> Triple(bio, rem, cats) }

    val uiState: StateFlow<AjustesUiState> = combine(
        _prefsAndCats,
        _statusMessage,
        _parsedSpreadsheet,
        _reportPeriod
    ) { prefsCats, msg, sheet, period ->
        AjustesUiState(
            biometricEnabled = prefsCats.first,
            remindersEnabled = prefsCats.second,
            statusMessage = msg,
            parsedSpreadsheet = sheet,
            reportMes = period.first,
            reportAno = period.second,
            categories = prefsCats.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AjustesUiState()
    )

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setBiometricEnabled(enabled)
        }
    }

    fun setRemindersEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setRemindersEnabled(enabled)
            if (enabled) {
                DueReminderWorker.schedule(context)
            } else {
                DueReminderWorker.cancel(context)
            }
        }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun addCategory(name: String, colorHex: Long) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            categoryRepository.insert(
                Category(
                    name = trimmed,
                    colorHex = colorHex,
                    iconName = "category"
                )
            )
            _statusMessage.value = "Centro de Custo \"$trimmed\" adicionado!"
        }
    }

    fun exportJsonBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backupAndExportUseCase.exportJsonBackup(uri) }
                .onSuccess { _statusMessage.value = "Backup JSON exportado com sucesso!" }
                .onFailure { _statusMessage.value = "Erro ao exportar JSON: ${it.message}" }
        }
    }

    fun importJsonBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backupAndExportUseCase.importJsonBackup(uri) }
                .onSuccess { _statusMessage.value = "Backup JSON restaurado com sucesso!" }
                .onFailure { _statusMessage.value = "Erro ao restaurar JSON: ${it.message}" }
        }
    }

    fun exportDbBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backupAndExportUseCase.exportDatabaseFile(uri) }
                .onSuccess { _statusMessage.value = "Arquivo .db salvo com sucesso!" }
                .onFailure { _statusMessage.value = "Erro ao salvar .db: ${it.message}" }
        }
    }

    fun restoreDbBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backupAndExportUseCase.restoreDatabaseFile(uri) }
                .onSuccess { _statusMessage.value = "Banco .db restaurado! Reinicie o app." }
                .onFailure { _statusMessage.value = "Erro ao restaurar .db: ${it.message}" }
        }
    }

    fun parseSpreadsheet(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backupAndExportUseCase.parseSpreadsheet(uri) }
                .onSuccess { sheet ->
                    if (sheet.headers.isEmpty()) {
                        _statusMessage.value = "Planilha vazia ou formato não reconhecido."
                    } else {
                        _parsedSpreadsheet.value = sheet
                    }
                }
                .onFailure { _statusMessage.value = "Erro ao ler planilha: ${it.message}" }
        }
    }

    fun dismissSpreadsheetImport() {
        _parsedSpreadsheet.value = null
    }

    fun confirmSpreadsheetImport(mapping: ColumnMapping, mes: Int, ano: Int) {
        val sheet = _parsedSpreadsheet.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                backupAndExportUseCase.importMappedExpenses(sheet.rows, mapping, mes, ano)
            }.onSuccess { count ->
                _parsedSpreadsheet.value = null
                _statusMessage.value = "$count despesa(s) importada(s) para $mes/$ano!"
            }.onFailure {
                _statusMessage.value = "Erro na importação: ${it.message}"
            }
        }
    }

    fun generateCsvReport(mes: Int, ano: Int, onReady: (File) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backupAndExportUseCase.exportMonthlyCsvReport(mes, ano) }
                .onSuccess { file -> withContext(Dispatchers.Main) { onReady(file) } }
                .onFailure { _statusMessage.value = "Erro ao gerar CSV: ${it.message}" }
        }
    }

    fun generatePdfReport(mes: Int, ano: Int, onReady: (File) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backupAndExportUseCase.exportMonthlyPdfReport(mes, ano) }
                .onSuccess { file -> withContext(Dispatchers.Main) { onReady(file) } }
                .onFailure { _statusMessage.value = "Erro ao gerar PDF: ${it.message}" }
        }
    }
}
