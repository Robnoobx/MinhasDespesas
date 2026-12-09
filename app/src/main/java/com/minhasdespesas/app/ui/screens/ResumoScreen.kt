package com.minhasdespesas.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.ExpenseDueStatus
import com.minhasdespesas.app.domain.model.ExpenseFilterStatus
import com.minhasdespesas.app.domain.model.ExpenseWithCategory
import com.minhasdespesas.app.domain.model.Income
import com.minhasdespesas.app.ui.components.DeleteCentroCustoConfirmationDialog
import com.minhasdespesas.app.ui.components.GerenciarCentroCustoDialog
import com.minhasdespesas.app.ui.components.MonthYearSelector
import com.minhasdespesas.app.ui.theme.LocalSemanticColors
import com.minhasdespesas.app.ui.viewmodel.ResumoViewModel
import com.minhasdespesas.app.util.computeExpenseDueStatus
import com.minhasdespesas.app.util.formatCurrency
import com.minhasdespesas.app.util.formatDateBr
import com.minhasdespesas.app.util.parseBigDecimalInput
import java.math.BigDecimal

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ResumoScreen(
    viewModel: ResumoViewModel,
    onNavigateToNovaDespesa: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current

    var showAddIncomeDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }
    var pendingReceiptExpenseId by remember { mutableStateOf<Long?>(null) }
    var receiptActionExpense by remember { mutableStateOf<Expense?>(null) }
    var deleteConfirmExpense by remember { mutableStateOf<Expense?>(null) }

    val receiptPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val expId = pendingReceiptExpenseId
        if (uri != null && expId != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.attachReceipt(expId, uri.toString())
        }
        pendingReceiptExpenseId = null
    }

    Scaffold(
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = { showAddIncomeDialog = true },
                    containerColor = semantic.incomeGreenContainer,
                    contentColor = semantic.incomeGreen
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Nova Receita")
                }
                FloatingActionButton(onClick = onNavigateToNovaDespesa) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Despesa")
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MonthYearSelector(
                    mes = state.mes,
                    ano = state.ano,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth
                )
            }

            // KPI Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Receitas",
                        value = formatCurrency(state.totalReceitas),
                        subtitle = "${state.incomes.size} lançamento(s)",
                        valueColor = semantic.incomeGreen,
                        modifier = Modifier.weight(1f)
                    )
                    val isNegative = state.saldoPrevisto < BigDecimal.ZERO
                    KpiCard(
                        title = "Saldo Previsto",
                        value = formatCurrency(state.saldoPrevisto),
                        subtitle = if (isNegative) "Saldo negativo" else "No azul",
                        valueColor = if (isNegative) semantic.dangerRed else semantic.incomeGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total de Despesas",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatCurrency(state.totalDespesas),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Pago: ${formatCurrency(state.totalPago)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.incomeGreen,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Falta pagar: ${formatCurrency(state.totalFaltaPagar)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.warningAmber,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Incomes quick section
            if (state.incomes.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = semantic.incomeGreenContainer.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Receitas do Mês",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(onClick = { showAddIncomeDialog = true }) {
                                    Text("+ Receita")
                                }
                            }
                            state.incomes.forEach { inc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = inc.descricao + if (inc.recorrente) " (Recorrente)" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatCurrency(inc.valor),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = semantic.incomeGreen
                                    )
                                    IconButton(
                                        onClick = { viewModel.deleteIncome(inc) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Excluir receita",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Status filter
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseFilterStatus.entries.forEach { filter ->
                        FilterChip(
                            selected = state.statusFilter == filter,
                            onClick = { viewModel.setStatusFilter(filter) },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }

            // Centros de Custo Dinâmicos (com Long Press para excluir e botão "Gerenciar Centros de Custo")
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        DynamicCategoryTab(
                            label = "Todas",
                            colorHex = null,
                            selected = state.selectedCategoryId == null,
                            onClick = { viewModel.setCategoryFilter(null) },
                            onLongClick = {}
                        )
                    }
                    items(state.categories, key = { it.id }) { cat ->
                        DynamicCategoryTab(
                            label = cat.name,
                            colorHex = cat.colorHex,
                            selected = state.selectedCategoryId == cat.id,
                            onClick = {
                                val next = if (state.selectedCategoryId == cat.id) null else cat.id
                                viewModel.setCategoryFilter(next)
                            },
                            onLongClick = { viewModel.requestDeleteCategory(cat) }
                        )
                    }
                    item {
                        Surface(
                            onClick = { showManageCategoriesDialog = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Gerenciar Centros de Custo",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Gerenciar Centros de Custo",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            if (state.filteredExpenses.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Nenhuma conta encontrada para este filtro.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = onNavigateToNovaDespesa) {
                                Text("Adicionar Despesa")
                            }
                        }
                    }
                }
            } else {
                items(state.filteredExpenses, key = { it.expense.id }) { item ->
                    ExpenseListCard(
                        item = item,
                        onTogglePaid = { paid -> viewModel.toggleExpensePaid(item.expense, paid) },
                        onAttachReceipt = {
                            if (item.expense.comprovanteUri != null) {
                                receiptActionExpense = item.expense
                            } else {
                                pendingReceiptExpenseId = item.expense.id
                                receiptPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                            }
                        },
                        onDelete = {
                            if (!item.expense.grupoRecorrenciaId.isNullOrBlank()) {
                                deleteConfirmExpense = item.expense
                            } else {
                                viewModel.deleteExpense(item.expense)
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showManageCategoriesDialog) {
        GerenciarCentroCustoDialog(
            categories = state.categories,
            onAddCategory = viewModel::addCategory,
            onUpdateCategory = viewModel::updateCategory,
            onRequestDeleteCategory = viewModel::requestDeleteCategory,
            onDismiss = { showManageCategoriesDialog = false }
        )
    }

    state.pendingCategoryDelete?.let { pending ->
        DeleteCentroCustoConfirmationDialog(
            pending = pending,
            onConfirm = viewModel::confirmDeleteCategory,
            onDismiss = viewModel::dismissDeleteCategory
        )
    }

    if (showAddIncomeDialog) {
        AddIncomeDialog(
            mes = state.mes,
            ano = state.ano,
            onDismiss = { showAddIncomeDialog = false },
            onConfirm = { income ->
                viewModel.addIncome(income)
                showAddIncomeDialog = false
            }
        )
    }

    receiptActionExpense?.let { exp ->
        AlertDialog(
            onDismissRequest = { receiptActionExpense = null },
            title = { Text("Comprovante Anexado") },
            text = { Text("Deseja visualizar o comprovante de \"${exp.descricao}\" ou substituí-lo?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                data = Uri.parse(exp.comprovanteUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(intent)
                        }
                        receiptActionExpense = null
                    }
                ) { Text("Visualizar") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingReceiptExpenseId = exp.id
                        receiptActionExpense = null
                        receiptPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                    }
                ) { Text("Substituir") }
            }
        )
    }

    deleteConfirmExpense?.let { exp ->
        AlertDialog(
            onDismissRequest = { deleteConfirmExpense = null },
            title = { Text("Excluir Despesa Recorrente") },
            text = { Text("Deseja excluir apenas a ocorrência deste mês ou toda a série de \"${exp.descricao}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteExpense(exp, deleteGroup = true)
                        deleteConfirmExpense = null
                    }
                ) { Text("Toda a série") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteExpense(exp, deleteGroup = false)
                        deleteConfirmExpense = null
                    }
                ) { Text("Somente este mês") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DynamicCategoryTab(
    label: String,
    colorHex: Long?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = border,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (colorHex != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(colorHex), CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExpenseListCard(
    item: ExpenseWithCategory,
    onTogglePaid: (Boolean) -> Unit,
    onAttachReceipt: () -> Unit,
    onDelete: () -> Unit
) {
    val expense = item.expense
    val semantic = LocalSemanticColors.current
    val dueStatus = computeExpenseDueStatus(expense)

    val (badgeBg, badgeFg) = when (dueStatus) {
        ExpenseDueStatus.PAID -> semantic.incomeGreenContainer to semantic.incomeGreen
        ExpenseDueStatus.OVERDUE -> semantic.dangerRedContainer to semantic.dangerRed
        ExpenseDueStatus.DUE_SOON -> semantic.warningAmberContainer to semantic.warningAmber
        ExpenseDueStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val dayStr = expense.diaVencimento.toString().padStart(2, '0')
    val badgeText = "DIA $dayStr - ${expense.formaPagamento.label.uppercase()}"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badgeText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg
                        )
                    }

                    if (expense.parcelaAtual != null && expense.totalParcelas != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${expense.parcelaAtual}/${expense.totalParcelas}",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                val catColor = item.category?.let { Color(it.colorHex) }
                    ?: MaterialTheme.colorScheme.onSurfaceVariant
                val catBg = item.category?.let { Color(it.colorHex).copy(alpha = 0.18f) }
                    ?: MaterialTheme.colorScheme.surfaceVariant
                Box(
                    modifier = Modifier
                        .background(catBg, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = item.category?.name ?: "Sem centro de custo",
                        style = MaterialTheme.typography.labelSmall,
                        color = catColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expense.descricao,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatCurrency(expense.valor),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (expense.pago) semantic.incomeGreen else MaterialTheme.colorScheme.onSurface
                    )
                    if (expense.pago && expense.dataPagamento != null) {
                        Text(
                            text = "Pago em ${formatDateBr(expense.dataPagamento)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.incomeGreen
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAttachReceipt) {
                        Icon(
                            imageVector = if (expense.comprovanteUri != null) {
                                Icons.Default.ReceiptLong
                            } else {
                                Icons.Default.AttachFile
                            },
                            contentDescription = "Anexar comprovante",
                            tint = if (expense.comprovanteUri != null) {
                                semantic.incomeGreen
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Excluir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = expense.pago,
                        onCheckedChange = onTogglePaid
                    )
                }
            }
        }
    }
}

@Composable
private fun AddIncomeDialog(
    mes: Int,
    ano: Int,
    onDismiss: () -> Unit,
    onConfirm: (Income) -> Unit
) {
    var descricao by remember { mutableStateOf("") }
    var valorStr by remember { mutableStateOf("") }
    var recorrente by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova Receita") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text("Descrição (ex: Salário)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = valorStr,
                    onValueChange = { valorStr = it },
                    label = { Text("Valor (R$)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Receita fixa mensal (12 meses)")
                    Switch(checked = recorrente, onCheckedChange = { recorrente = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val valor = parseBigDecimalInput(valorStr) ?: return@TextButton
                    if (descricao.isBlank() || valor <= BigDecimal.ZERO) return@TextButton
                    onConfirm(
                        Income(
                            descricao = descricao.trim(),
                            valor = valor,
                            mesReferencia = mes,
                            anoReferencia = ano,
                            recorrente = recorrente
                        )
                    )
                }
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
