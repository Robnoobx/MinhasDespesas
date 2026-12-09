package com.minhasdespesas.app.domain.usecase

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.minhasdespesas.app.data.local.AppDatabase
import com.minhasdespesas.app.data.repository.CardPurchaseRepository
import com.minhasdespesas.app.data.repository.CategoryRepository
import com.minhasdespesas.app.data.repository.CreditCardRepository
import com.minhasdespesas.app.data.repository.ExpenseRepository
import com.minhasdespesas.app.data.repository.IncomeRepository
import com.minhasdespesas.app.domain.model.CardPurchase
import com.minhasdespesas.app.domain.model.Category
import com.minhasdespesas.app.domain.model.CreditCard
import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.Income
import com.minhasdespesas.app.domain.model.PaymentMethod
import com.minhasdespesas.app.domain.model.RecurrenceType
import com.minhasdespesas.app.util.formatCurrency
import com.minhasdespesas.app.util.formatDateBr
import com.minhasdespesas.app.util.monthNamePtBr
import com.minhasdespesas.app.util.parseBigDecimalInput
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.math.BigDecimal
import java.time.LocalDate
import java.util.zip.ZipInputStream

data class ParsedSpreadsheet(
    val headers: List<String>,
    val rows: List<List<String>>
)

data class ColumnMapping(
    val descricaoCol: Int,
    val valorCol: Int,
    val diaVencimentoCol: Int?,
    val formaPagamentoCol: Int?,
    val categoriaCol: Int?,
    val pagoCol: Int?
)

class BackupAndExportUseCase(
    private val context: Context,
    private val database: AppDatabase,
    private val categoryRepository: CategoryRepository,
    private val incomeRepository: IncomeRepository,
    private val expenseRepository: ExpenseRepository,
    private val creditCardRepository: CreditCardRepository,
    private val cardPurchaseRepository: CardPurchaseRepository
) {

    // ---------- JSON Backup & Restore ----------

    suspend fun exportJsonBackup(destUri: Uri) {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", LocalDate.now().toString())

        val categoriesArr = JSONArray()
        categoryRepository.getAll().forEach { c ->
            categoriesArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("colorHex", c.colorHex)
                put("iconName", c.iconName)
            })
        }
        root.put("categories", categoriesArr)

        val incomesArr = JSONArray()
        incomeRepository.getAll().forEach { i ->
            incomesArr.put(JSONObject().apply {
                put("id", i.id)
                put("descricao", i.descricao)
                put("valor", i.valor.toPlainString())
                put("mesReferencia", i.mesReferencia)
                put("anoReferencia", i.anoReferencia)
                put("recorrente", i.recorrente)
            })
        }
        root.put("incomes", incomesArr)

        val expensesArr = JSONArray()
        expenseRepository.getAll().forEach { e ->
            expensesArr.put(JSONObject().apply {
                put("id", e.id)
                put("descricao", e.descricao)
                put("valor", e.valor.toPlainString())
                put("diaVencimento", e.diaVencimento)
                put("formaPagamento", e.formaPagamento.name)
                put("pago", e.pago)
                put("dataPagamento", e.dataPagamento?.toEpochDay() ?: JSONObject.NULL)
                put("comprovanteUri", e.comprovanteUri ?: JSONObject.NULL)
                put("costCenterId", e.costCenterId ?: JSONObject.NULL)
                put("mesReferencia", e.mesReferencia)
                put("anoReferencia", e.anoReferencia)
                put("tipoRecorrencia", e.tipoRecorrencia.name)
                put("parcelaAtual", e.parcelaAtual ?: JSONObject.NULL)
                put("totalParcelas", e.totalParcelas ?: JSONObject.NULL)
                put("grupoRecorrenciaId", e.grupoRecorrenciaId ?: JSONObject.NULL)
                put("creditCardId", e.creditCardId ?: JSONObject.NULL)
            })
        }
        root.put("expenses", expensesArr)

        val cardsArr = JSONArray()
        creditCardRepository.getAll().forEach { card ->
            cardsArr.put(JSONObject().apply {
                put("id", card.id)
                put("nome", card.nome)
            })
        }
        root.put("creditCards", cardsArr)

        val purchasesArr = JSONArray()
        cardPurchaseRepository.getAll().forEach { p ->
            purchasesArr.put(JSONObject().apply {
                put("id", p.id)
                put("cardId", p.cardId)
                put("localCompra", p.localCompra)
                put("valorTotal", p.valorTotal.toPlainString())
                put("quantidadeParcelas", p.quantidadeParcelas)
                put("dataCompra", p.dataCompra.toEpochDay())
                put("mesInicioFatura", p.mesInicioFatura)
                put("anoInicioFatura", p.anoInicioFatura)
                put("costCenterId", p.costCenterId ?: JSONObject.NULL)
            })
        }
        root.put("cardPurchases", purchasesArr)

        context.contentResolver.openOutputStream(destUri)?.use { out ->
            out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        }
    }

    suspend fun importJsonBackup(sourceUri: Uri) {
        val content = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: return

        val root = JSONObject(content)

        cardPurchaseRepository.deleteAll()
        expenseRepository.deleteAll()
        incomeRepository.deleteAll()
        creditCardRepository.deleteAll()

        val categoriesArr = root.optJSONArray("categories")
        if (categoriesArr != null && categoriesArr.length() > 0) {
            val cats = (0 until categoriesArr.length()).map { idx ->
                val obj = categoriesArr.getJSONObject(idx)
                Category(
                    id = obj.getLong("id"),
                    name = obj.getString("name"),
                    colorHex = obj.getLong("colorHex"),
                    iconName = obj.getString("iconName")
                )
            }
            categoryRepository.insertAll(cats)
        }

        val cardsArr = root.optJSONArray("creditCards")
        if (cardsArr != null) {
            val cards = (0 until cardsArr.length()).map { idx ->
                val obj = cardsArr.getJSONObject(idx)
                CreditCard(
                    id = obj.getLong("id"),
                    nome = obj.optString("nome", obj.optString("nomeCartao", "Cartão"))
                )
            }
            creditCardRepository.insertAll(cards)
        }

        val incomesArr = root.optJSONArray("incomes")
        if (incomesArr != null) {
            val incomes = (0 until incomesArr.length()).map { idx ->
                val obj = incomesArr.getJSONObject(idx)
                Income(
                    id = obj.getLong("id"),
                    descricao = obj.getString("descricao"),
                    valor = BigDecimal(obj.getString("valor")),
                    mesReferencia = obj.getInt("mesReferencia"),
                    anoReferencia = obj.getInt("anoReferencia"),
                    recorrente = obj.optBoolean("recorrente", false)
                )
            }
            incomeRepository.insertAll(incomes)
        }

        val expensesArr = root.optJSONArray("expenses")
        if (expensesArr != null) {
            val expenses = (0 until expensesArr.length()).map { idx ->
                val obj = expensesArr.getJSONObject(idx)
                Expense(
                    id = obj.getLong("id"),
                    descricao = obj.getString("descricao"),
                    valor = BigDecimal(obj.getString("valor")),
                    diaVencimento = obj.getInt("diaVencimento"),
                    formaPagamento = PaymentMethod.valueOf(obj.getString("formaPagamento")),
                    pago = obj.getBoolean("pago"),
                    dataPagamento = if (obj.isNull("dataPagamento")) null else LocalDate.ofEpochDay(obj.getLong("dataPagamento")),
                    comprovanteUri = if (obj.isNull("comprovanteUri")) null else obj.getString("comprovanteUri"),
                    costCenterId = if (obj.isNull("costCenterId")) null else obj.getLong("costCenterId"),
                    mesReferencia = obj.getInt("mesReferencia"),
                    anoReferencia = obj.getInt("anoReferencia"),
                    tipoRecorrencia = RecurrenceType.valueOf(obj.getString("tipoRecorrencia")),
                    parcelaAtual = if (obj.isNull("parcelaAtual")) null else obj.getInt("parcelaAtual"),
                    totalParcelas = if (obj.isNull("totalParcelas")) null else obj.getInt("totalParcelas"),
                    grupoRecorrenciaId = if (obj.isNull("grupoRecorrenciaId")) null else obj.getString("grupoRecorrenciaId"),
                    creditCardId = if (obj.isNull("creditCardId")) null else obj.getLong("creditCardId")
                )
            }
            expenseRepository.insertAll(expenses)
        }

        val purchasesArr = root.optJSONArray("cardPurchases")
        if (purchasesArr != null) {
            val purchases = (0 until purchasesArr.length()).map { idx ->
                val obj = purchasesArr.getJSONObject(idx)
                CardPurchase(
                    id = obj.getLong("id"),
                    cardId = obj.getLong("cardId"),
                    localCompra = obj.getString("localCompra"),
                    valorTotal = BigDecimal(obj.getString("valorTotal")),
                    quantidadeParcelas = obj.getInt("quantidadeParcelas"),
                    dataCompra = LocalDate.ofEpochDay(obj.getLong("dataCompra")),
                    mesInicioFatura = obj.getInt("mesInicioFatura"),
                    anoInicioFatura = obj.getInt("anoInicioFatura"),
                    costCenterId = if (obj.isNull("costCenterId")) null else obj.getLong("costCenterId")
                )
            }
            cardPurchaseRepository.insertAll(purchases)
        }
    }

    // ---------- Raw .db Backup & Restore ----------

    fun exportDatabaseFile(destUri: Uri) {
        // Flush WAL to main db file before copying
        database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
        val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
        if (!dbFile.exists()) return
        context.contentResolver.openOutputStream(destUri)?.use { out ->
            FileInputStream(dbFile).use { input ->
                input.copyTo(out)
            }
        }
    }

    fun restoreDatabaseFile(sourceUri: Uri) {
        database.close()
        val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
        File(dbFile.path + "-wal").delete()
        File(dbFile.path + "-shm").delete()
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(dbFile).use { out ->
                input.copyTo(out)
            }
        }
    }

    // ---------- Monthly Report Export (CSV & PDF) ----------

    suspend fun exportMonthlyCsvReport(mes: Int, ano: Int): File {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "relatorio_${mes}_${ano}.csv")
        val expenses = expenseRepository.getByMonthWithCategory(mes, ano)
        val incomes = incomeRepository.getByMonth(mes, ano)

        val sb = StringBuilder()
        sb.appendLine("Tipo;Descrição;Categoria;Vencimento;Forma Pagamento;Status;Valor")
        for (inc in incomes) {
            sb.appendLine("Receita;${inc.descricao};Receitas;-;-;Recebido;${inc.valor.toPlainString()}")
        }
        for (item in expenses) {
            val e = item.expense
            val catName = item.category?.name ?: "Sem centro de custo"
            val status = if (e.pago) "Pago (${e.dataPagamento?.let { formatDateBr(it) } ?: ""})" else "Pendente"
            sb.appendLine(
                "Despesa;${e.descricao};$catName;Dia ${e.diaVencimento};${e.formaPagamento.label};$status;${e.valor.toPlainString()}"
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    suspend fun exportMonthlyPdfReport(mes: Int, ano: Int): File {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "relatorio_${mes}_${ano}.pdf")
        val expenses = expenseRepository.getByMonthWithCategory(mes, ano)
        val incomes = incomeRepository.getByMonth(mes, ano)

        val totalReceitas = incomes.fold(BigDecimal.ZERO) { acc, i -> acc.add(i.valor) }
        val totalDespesas = expenses.fold(BigDecimal.ZERO) { acc, e -> acc.add(e.expense.valor) }
        val totalPago = expenses.filter { it.expense.pago }.fold(BigDecimal.ZERO) { acc, e -> acc.add(e.expense.valor) }
        val saldo = totalReceitas.subtract(totalDespesas)

        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 18f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 12f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
        }

        var y = 48f
        canvas.drawText("Minhas Despesas - ${monthNamePtBr(mes)} / $ano", 40f, y, titlePaint)
        y += 28f
        canvas.drawText("Receitas: ${formatCurrency(totalReceitas)}   |   Despesas: ${formatCurrency(totalDespesas)}", 40f, y, headerPaint)
        y += 18f
        canvas.drawText("Pago: ${formatCurrency(totalPago)}   |   Saldo Previsto: ${formatCurrency(saldo)}", 40f, y, headerPaint)
        y += 28f
        canvas.drawText("Venc. | Descrição | Categoria | Pagamento | Status | Valor", 40f, y, headerPaint)
        y += 16f

        for (item in expenses) {
            if (y > pageHeight - 40) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
            val e = item.expense
            val catName = item.category?.name ?: "Sem centro de custo"
            val status = if (e.pago) "Pago" else "Aberto"
            val line = "Dia ${e.diaVencimento.toString().padStart(2, '0')} | ${e.descricao.take(22)} | ${catName.take(12)} | ${e.formaPagamento.label} | $status | ${formatCurrency(e.valor)}"
            canvas.drawText(line, 40f, y, bodyPaint)
            y += 16f
        }

        document.finishPage(page)
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    // ---------- Spreadsheet (.csv / .xlsx) Import ----------

    fun parseSpreadsheet(uri: Uri): ParsedSpreadsheet {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val fileName = uri.lastPathSegment.orEmpty().lowercase()
        val isXlsx = mime.contains("spreadsheetml") || fileName.endsWith(".xlsx")
        return if (isXlsx) parseXlsx(uri) else parseCsv(uri)
    }

    private fun parseCsv(uri: Uri): ParsedSpreadsheet {
        val lines = mutableListOf<List<String>>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                val rawLines = reader.readLines().filter { it.isNotBlank() }
                if (rawLines.isEmpty()) return ParsedSpreadsheet(emptyList(), emptyList())
                val delimiter = if (rawLines.first().count { it == ';' } >= rawLines.first().count { it == ',' }) ';' else ','
                for (line in rawLines) {
                    lines.add(line.split(delimiter).map { it.trim().removeSurrounding("\"") })
                }
            }
        }
        if (lines.isEmpty()) return ParsedSpreadsheet(emptyList(), emptyList())
        return ParsedSpreadsheet(headers = lines.first(), rows = lines.drop(1))
    }

    private fun parseXlsx(uri: Uri): ParsedSpreadsheet {
        val sharedStrings = mutableListOf<String>()
        val rows = mutableListOf<List<String>>()

        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var sheetXmlBytes: ByteArray? = null
                var sharedStringsBytes: ByteArray? = null

                var entry = zip.nextEntry
                while (entry != null) {
                    when (entry.name) {
                        "xl/sharedStrings.xml" -> sharedStringsBytes = zip.readBytes()
                        "xl/worksheets/sheet1.xml" -> sheetXmlBytes = zip.readBytes()
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }

                if (sharedStringsBytes != null) {
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(sharedStringsBytes.inputStream(), "UTF-8")
                    var inSi = false
                    var currentText = StringBuilder()
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        when (event) {
                            XmlPullParser.START_TAG -> if (parser.name == "si") {
                                inSi = true
                                currentText = StringBuilder()
                            }
                            XmlPullParser.TEXT -> if (inSi) currentText.append(parser.text)
                            XmlPullParser.END_TAG -> if (parser.name == "si") {
                                sharedStrings.add(currentText.toString())
                                inSi = false
                            }
                        }
                        event = parser.next()
                    }
                }

                if (sheetXmlBytes != null) {
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(sheetXmlBytes.inputStream(), "UTF-8")
                    var currentRow = mutableListOf<String>()
                    var cellType = ""
                    var currentValue = ""
                    var inValue = false
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        when (event) {
                            XmlPullParser.START_TAG -> when (parser.name) {
                                "row" -> currentRow = mutableListOf()
                                "c" -> cellType = parser.getAttributeValue(null, "t").orEmpty()
                                "v", "t" -> {
                                    inValue = true
                                    currentValue = ""
                                }
                            }
                            XmlPullParser.TEXT -> if (inValue) currentValue += parser.text
                            XmlPullParser.END_TAG -> when (parser.name) {
                                "v", "t" -> inValue = false
                                "c" -> {
                                    val resolved = if (cellType == "s") {
                                        val idx = currentValue.toIntOrNull()
                                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else currentValue
                                    } else {
                                        currentValue
                                    }
                                    currentRow.add(resolved.trim())
                                }
                                "row" -> if (currentRow.any { it.isNotBlank() }) rows.add(currentRow)
                            }
                        }
                        event = parser.next()
                    }
                }
            }
        }

        if (rows.isEmpty()) return ParsedSpreadsheet(emptyList(), emptyList())
        return ParsedSpreadsheet(headers = rows.first(), rows = rows.drop(1))
    }

    suspend fun importMappedExpenses(
        rows: List<List<String>>,
        mapping: ColumnMapping,
        targetMes: Int,
        targetAno: Int
    ): Int {
        val categories = categoryRepository.getAll()
        val toInsert = mutableListOf<Expense>()
        for (row in rows) {
            val desc = row.getOrNull(mapping.descricaoCol)?.trim().orEmpty()
            val rawValor = row.getOrNull(mapping.valorCol)?.trim().orEmpty()
            val valor = parseBigDecimalInput(rawValor)
            if (desc.isBlank() || valor == null || valor <= BigDecimal.ZERO) continue

            val dia = mapping.diaVencimentoCol?.let { col ->
                row.getOrNull(col)?.filter { it.isDigit() }?.toIntOrNull()?.coerceIn(1, 31)
            } ?: 10

            val forma = mapping.formaPagamentoCol?.let { col ->
                val raw = row.getOrNull(col)?.uppercase().orEmpty()
                PaymentMethod.entries.firstOrNull { raw.contains(it.name) || raw.contains(it.label.uppercase()) }
            } ?: PaymentMethod.DINHEIRO

            val catId = mapping.categoriaCol?.let { col ->
                val raw = row.getOrNull(col)?.trim().orEmpty()
                categories.firstOrNull { it.name.equals(raw, ignoreCase = true) }?.id
            }

            val pago = mapping.pagoCol?.let { col ->
                val raw = row.getOrNull(col)?.trim()?.lowercase().orEmpty()
                raw in listOf("sim", "pago", "true", "1", "ok", "s")
            } ?: false

            toInsert.add(
                Expense(
                    descricao = desc,
                    valor = valor,
                    diaVencimento = dia,
                    formaPagamento = forma,
                    pago = pago,
                    dataPagamento = if (pago) LocalDate.now() else null,
                    costCenterId = catId,
                    mesReferencia = targetMes,
                    anoReferencia = targetAno
                )
            )
        }

        if (toInsert.isNotEmpty()) {
            expenseRepository.insertAll(toInsert)
        }
        return toInsert.size
    }
}
