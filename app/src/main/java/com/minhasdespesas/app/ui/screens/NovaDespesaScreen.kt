package com.minhasdespesas.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhasdespesas.app.domain.model.CreditCard
import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.PaymentMethod
import com.minhasdespesas.app.domain.model.RecurrenceType
import com.minhasdespesas.app.ui.components.DeleteCentroCustoConfirmationDialog
import com.minhasdespesas.app.ui.components.GerenciarCentroCustoDialog
import com.minhasdespesas.app.ui.components.NovoCartaoDialog
import com.minhasdespesas.app.ui.viewmodel.ResumoViewModel
import com.minhasdespesas.app.util.formatCurrency
import com.minhasdespesas.app.util.monthNamePtBr
import com.minhasdespesas.app.util.parseBigDecimalInput
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NovaDespesaScreen(
    viewModel: ResumoViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var descricao by remember { mutableStateOf("") }
    var valorStr by remember { mutableStateOf("") }
    var diaStr by remember { mutableStateOf("10") }
    var selectedCategoryId by remember {
        mutableStateOf<Long?>(state.selectedCategoryId)
    }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.PIX) }
    var selectedRecurrence by remember { mutableStateOf(RecurrenceType.UNICA) }
    var totalParcelasStandardStr by remember { mutableStateOf("2") }

    // Credit Card specific states
    var selectedCard by remember { mutableStateOf(state.creditCards.firstOrNull()) }
    var cardParcelas by remember { mutableIntStateOf(1) }
    var showNewCardDialog by remember { mutableStateOf(false) }
    var showManageCostCentersDialog by remember { mutableStateOf(false) }

    var catExpanded by remember { mutableStateOf(false) }
    var cardExpanded by remember { mutableStateOf(false) }
    var recExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.creditCards) {
        if (selectedCard == null && state.creditCards.isNotEmpty()) {
            selectedCard = state.creditCards.first()
        }
    }

    val selectedCategory = state.categories.firstOrNull { it.id == selectedCategoryId }
    val parsedValor = parseBigDecimalInput(valorStr)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nova Despesa (${monthNamePtBr(state.mes)}/${state.ano})") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Centro de Custo
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedCategory?.name ?: "Sem centro de custo",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Centro de custo (opcional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sem centro de custo") },
                            onClick = {
                                selectedCategoryId = null
                                catExpanded = false
                            }
                        )
                        state.categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    catExpanded = false
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Gerenciar Centros de Custo",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                catExpanded = false
                                showManageCostCentersDialog = true
                            }
                        )
                    }
                }

                IconButton(onClick = { showManageCostCentersDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Gerenciar Centros de Custo",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Forma de Pagamento
            Text(
                text = "Forma de Pagamento",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(method.label) }
                    )
                }
            }

            // Fluxo Condicional: CARTÃO DE CRÉDITO
            AnimatedVisibility(visible = selectedMethod == PaymentMethod.CARTAO_CREDITO) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CreditCard, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Compra no Cartão de Crédito",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Campo "Cartão" exibindo apenas o nome + "+ Cadastrar novo cartão"
                        ExposedDropdownMenuBox(
                            expanded = cardExpanded,
                            onExpandedChange = { cardExpanded = !cardExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedCard?.nome ?: "Selecione um cartão",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Cartão") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(cardExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = cardExpanded,
                                onDismissRequest = { cardExpanded = false }
                            ) {
                                state.creditCards.forEach { card ->
                                    DropdownMenuItem(
                                        text = { Text(card.nome) },
                                        onClick = {
                                            selectedCard = card
                                            cardExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "+ Cadastrar novo cartão",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        cardExpanded = false
                                        showNewCardDialog = true
                                    }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = descricao,
                            onValueChange = { descricao = it },
                            label = { Text("Local / Descrição da Compra") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = valorStr,
                                onValueChange = { valorStr = it },
                                label = { Text("Valor Total (R$)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = diaStr,
                                onValueChange = { diaStr = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("Dia Venc.") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.width(104.dp)
                            )
                        }

                        // Seletor de Parcelas (1x a 48x)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Parcelas: ${cardParcelas}x",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (cardParcelas > 1) cardParcelas-- },
                                        enabled = cardParcelas > 1
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Diminuir")
                                    }
                                    IconButton(
                                        onClick = { if (cardParcelas < 48) cardParcelas++ },
                                        enabled = cardParcelas < 48
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Aumentar")
                                    }
                                }
                            }
                            Slider(
                                value = cardParcelas.toFloat(),
                                onValueChange = { cardParcelas = it.roundToInt().coerceIn(1, 48) },
                                valueRange = 1f..48f
                            )
                            if (parsedValor != null && parsedValor > BigDecimal.ZERO) {
                                val unitario = parsedValor.divide(BigDecimal(cardParcelas), 2, RoundingMode.HALF_UP)
                                Text(
                                    text = "Prévia: ${cardParcelas}x de ${formatCurrency(unitario)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Fluxo Padrão (PIX, BOLETO, DÉBITO, DINHEIRO)
            AnimatedVisibility(visible = selectedMethod != PaymentMethod.CARTAO_CREDITO) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = descricao,
                        onValueChange = { descricao = it },
                        label = { Text("Descrição") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = valorStr,
                            onValueChange = { valorStr = it },
                            label = { Text("Valor (R$)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = diaStr,
                            onValueChange = { diaStr = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Dia Venc.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(110.dp)
                        )
                    }

                    ExposedDropdownMenuBox(
                        expanded = recExpanded,
                        onExpandedChange = { recExpanded = !recExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedRecurrence.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Recorrência") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(recExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = recExpanded,
                            onDismissRequest = { recExpanded = false }
                        ) {
                            RecurrenceType.entries.forEach { rec ->
                                DropdownMenuItem(
                                    text = { Text(rec.label) },
                                    onClick = {
                                        selectedRecurrence = rec
                                        recExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (selectedRecurrence == RecurrenceType.PARCELADA) {
                        OutlinedTextField(
                            value = totalParcelasStandardStr,
                            onValueChange = { totalParcelasStandardStr = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Quantidade de Parcelas") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val canSave = descricao.isNotBlank() &&
                parsedValor != null &&
                parsedValor > BigDecimal.ZERO &&
                (selectedMethod != PaymentMethod.CARTAO_CREDITO || selectedCard != null)

            Button(
                onClick = {
                    val valor = parsedValor ?: return@Button
                    val dia = (diaStr.toIntOrNull() ?: 10).coerceIn(1, 31)
                    if (selectedMethod == PaymentMethod.CARTAO_CREDITO) {
                        val card = selectedCard ?: return@Button
                        viewModel.addCreditCardExpense(
                            card = card,
                            localCompra = descricao.trim(),
                            valorTotal = valor,
                            quantidadeParcelas = cardParcelas,
                            diaVencimento = dia,
                            costCenterId = selectedCategoryId
                        )
                    } else {
                        viewModel.addExpense(
                            Expense(
                                descricao = descricao.trim(),
                                valor = valor,
                                diaVencimento = dia,
                                formaPagamento = selectedMethod,
                                costCenterId = selectedCategoryId,
                                mesReferencia = state.mes,
                                anoReferencia = state.ano,
                                tipoRecorrencia = selectedRecurrence,
                                parcelaAtual = if (selectedRecurrence == RecurrenceType.PARCELADA) 1 else null,
                                totalParcelas = if (selectedRecurrence == RecurrenceType.PARCELADA) {
                                    (totalParcelasStandardStr.toIntOrNull() ?: 2).coerceAtLeast(2)
                                } else null
                            )
                        )
                    }
                    onNavigateBack()
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Salvar Despesa")
            }
        }
    }

    if (showNewCardDialog) {
        NovoCartaoDialog(
            onDismiss = { showNewCardDialog = false },
            onConfirm = { newCard ->
                viewModel.addCreditCard(newCard) { created ->
                    selectedCard = created
                }
                showNewCardDialog = false
            }
        )
    }

    if (showManageCostCentersDialog) {
        GerenciarCentroCustoDialog(
            categories = state.categories,
            onAddCategory = viewModel::addCategory,
            onUpdateCategory = viewModel::updateCategory,
            onRequestDeleteCategory = viewModel::requestDeleteCategory,
            onDismiss = { showManageCostCentersDialog = false }
        )
    }

    state.pendingCategoryDelete?.let { pending ->
        DeleteCentroCustoConfirmationDialog(
            pending = pending,
            onConfirm = viewModel::confirmDeleteCategory,
            onDismiss = viewModel::dismissDeleteCategory
        )
    }
}
