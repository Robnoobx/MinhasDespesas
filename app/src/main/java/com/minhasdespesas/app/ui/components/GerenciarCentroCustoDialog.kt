package com.minhasdespesas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.minhasdespesas.app.domain.model.Category
import com.minhasdespesas.app.domain.usecase.CategoryDeleteAction
import com.minhasdespesas.app.ui.viewmodel.PendingCategoryDelete

@Composable
fun GerenciarCentroCustoDialog(
    categories: List<Category>,
    onAddCategory: (name: String, colorHex: Long, iconName: String) -> Unit,
    onUpdateCategory: (category: Category, newName: String, newColorHex: Long, newIconName: String) -> Unit,
    onRequestDeleteCategory: (Category) -> Unit,
    onDismiss: () -> Unit
) {
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var name by remember { mutableStateOf("") }
    val palette = listOf(
        0xFF1E88E5L,
        0xFF43A047L,
        0xFFFB8C00L,
        0xFFE53935L,
        0xFF8E24AAL,
        0xFF00897BL,
        0xFFFDD835L
    )
    var selectedColor by remember { mutableLongStateOf(palette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gerenciar Centros de Custo") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (editingCategory != null) {
                        "Editar Centro de Custo"
                    } else {
                        "Novo Centro de Custo"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome (ex: Casa, Sítio, Vem Brincar)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    palette.forEach { colorHex ->
                        val isSelected = selectedColor == colorHex
                        Surface(
                            onClick = { selectedColor = colorHex },
                            shape = CircleShape,
                            color = Color(colorHex),
                            border = if (isSelected) {
                                BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                            } else null,
                            modifier = Modifier.size(28.dp)
                        ) {}
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val target = editingCategory
                                if (target != null) {
                                    onUpdateCategory(target, name.trim(), selectedColor, target.iconName)
                                    editingCategory = null
                                } else {
                                    onAddCategory(name.trim(), selectedColor, "category")
                                }
                                name = ""
                            }
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (editingCategory != null) "Salvar Alterações" else "Adicionar Centro de Custo")
                    }
                    if (editingCategory != null) {
                        OutlinedButton(
                            onClick = {
                                editingCategory = null
                                name = ""
                            }
                        ) {
                            Text("Cancelar")
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = "Centros de Custo Existentes",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                categories.forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(Color(cat.colorHex), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    editingCategory = cat
                                    name = cat.name
                                    selectedColor = cat.colorHex
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Editar ${cat.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onRequestDeleteCategory(cat) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Excluir ${cat.name}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Concluir") }
        }
    )
}

@Composable
fun DeleteCentroCustoConfirmationDialog(
    pending: PendingCategoryDelete,
    onConfirm: (CategoryDeleteAction) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Excluir Centro de Custo \"${pending.category.name}\"?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pending.linkedExpensesCount > 0) {
                    Text(
                        text = "Existem ${pending.linkedExpensesCount} despesa(s) vinculada(s) a este Centro de Custo. O que deseja fazer com elas?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { onConfirm(CategoryDeleteAction.UNLINK_EXPENSES) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Desvincular (Sem centro de custo)")
                    }
                    OutlinedButton(
                        onClick = { onConfirm(CategoryDeleteAction.DELETE_EXPENSES) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Excluir despesas em conjunto")
                    }
                } else {
                    Text(
                        text = "Nenhuma despesa vinculada. Deseja realmente excluir este Centro de Custo?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            if (pending.linkedExpensesCount == 0) {
                TextButton(
                    onClick = { onConfirm(CategoryDeleteAction.UNLINK_EXPENSES) }
                ) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
