package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.calculator.CalculatorEngine
import com.example.data.db.AuditLogEntity
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.db.CustomUnitEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.LedgerTransactionEntity
import com.example.data.db.ScheduledReminderEntity
import com.example.data.db.SmsLogEntity
import com.example.data.db.SmsSendMode
import com.example.data.db.TransactionType
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.HisabRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExportAndBackupManager(
    private val context: Context,
    private val repository: HisabRepository,
    private val preferencesRepository: UserPreferencesRepository
) {

    private val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val fileDateFormatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

    private fun exportsDir(): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareText(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    // ==================== PDF STATEMENT EXPORT ====================

    fun generateLedgerPdfFile(
        title: String,
        subtitle: String,
        customersById: Map<Long, CustomerEntity>,
        transactions: List<LedgerTransactionEntity>,
        businessName: String,
        ownerName: String
    ): File {
        val file = File(exportsDir(), "hisab_statement_${fileDateFormatter.format(Date())}.pdf")
        FileOutputStream(file).use { out ->
            writeLedgerPdf(out, title, subtitle, customersById, transactions, businessName, ownerName)
        }
        return file
    }

    fun writeLedgerPdf(
        outputStream: OutputStream,
        title: String,
        subtitle: String,
        customersById: Map<Long, CustomerEntity>,
        transactions: List<LedgerTransactionEntity>,
        businessName: String,
        ownerName: String
    ) {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f

        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 9.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }
        val darkLinePaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 1.5f
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = 48f

        fun drawPageHeader() {
            canvas.drawText(businessName.uppercase(Locale.getDefault()), margin, y, headerPaint)
            y += 16f
            canvas.drawText("$title  •  Owner: $ownerName", margin, y, boldPaint)
            y += 14f
            canvas.drawText("$subtitle  •  Generated: ${dateFormatter.format(Date())}", margin, y, subPaint)
            y += 12f
            canvas.drawLine(margin, y, pageWidth - margin, y, darkLinePaint)
            y += 18f

            canvas.drawText("Date", margin, y, boldPaint)
            canvas.drawText("Customer", margin + 105f, y, boldPaint)
            canvas.drawText("Type", margin + 245f, y, boldPaint)
            canvas.drawText("Amount", margin + 315f, y, boldPaint)
            canvas.drawText("Baaki", margin + 405f, y, boldPaint)
            canvas.drawText("Notes", margin + 480f, y, boldPaint)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 16f
        }

        drawPageHeader()

        val sorted = transactions.sortedByDescending { it.timestamp }
        for (tx in sorted) {
            if (y > pageHeight - 75f) {
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
                drawPageHeader()
            }
            val customerName = customersById[tx.customerId]?.name ?: "#${tx.customerId}"
            val dateText = SimpleDateFormat("dd/MM/yy HH:mm", Locale.US).format(Date(tx.timestamp))
            val typeLabel = if (tx.type == TransactionType.UDHAAR.id) "UDHAAR" else "JAMA"
            val amountText = CalculatorEngine.formatInr(tx.amount)
            val baakiText = CalculatorEngine.formatInr(tx.balanceAfter)
            val noteText = (tx.notes.ifBlank { tx.productName }).take(14)

            canvas.drawText(dateText, margin, y, bodyPaint)
            canvas.drawText(customerName.take(20), margin + 105f, y, bodyPaint)
            canvas.drawText(typeLabel, margin + 245f, y, boldPaint)
            canvas.drawText(amountText, margin + 315f, y, bodyPaint)
            canvas.drawText(baakiText, margin + 405f, y, bodyPaint)
            canvas.drawText(noteText, margin + 480f, y, subPaint)
            y += 16f
            canvas.drawLine(margin, y - 4f, pageWidth - margin, y - 4f, linePaint)
        }

        y += 12f
        if (y > pageHeight - 60f) {
            document.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = document.startPage(pageInfo)
            canvas = page.canvas
            y = 60f
        }

        val totalUdhaar = sorted.filter { it.type == TransactionType.UDHAAR.id }.sumOf { it.amount }
        val totalJama = sorted.filter { it.type == TransactionType.JAMA.id }.sumOf { it.amount }
        val net = totalUdhaar - totalJama
        canvas.drawLine(margin, y, pageWidth - margin, y, darkLinePaint)
        y += 18f
        canvas.drawText(
            "Total Udhaar: ${CalculatorEngine.formatInr(totalUdhaar)}   |   Total Jama: ${CalculatorEngine.formatInr(totalJama)}   |   Net: ${CalculatorEngine.formatInr(net)}",
            margin,
            y,
            boldPaint
        )

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    // ==================== CSV EXPORT ====================

    fun generateLedgerCsvFile(
        customersById: Map<Long, CustomerEntity>,
        transactions: List<LedgerTransactionEntity>
    ): File {
        val file = File(exportsDir(), "hisab_report_${fileDateFormatter.format(Date())}.csv")
        file.writeText(buildLedgerCsvContent(customersById, transactions), Charsets.UTF_8)
        return file
    }

    fun buildLedgerCsvContent(
        customersById: Map<Long, CustomerEntity>,
        transactions: List<LedgerTransactionEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Date,Customer,Phone,Type,Amount (INR),Remaining Balance (INR),Invoice No,Product,Quantity,Notes")
        for (tx in transactions.sortedByDescending { it.timestamp }) {
            val customer = customersById[tx.customerId]
            val row = listOf(
                dateFormatter.format(Date(tx.timestamp)),
                customer?.name ?: "Customer #${tx.customerId}",
                customer?.phone ?: "",
                tx.type,
                String.format(Locale.US, "%.2f", tx.amount),
                String.format(Locale.US, "%.2f", tx.balanceAfter),
                tx.invoiceNumber,
                tx.productName,
                tx.quantitySummary,
                tx.notes
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    // ==================== EXCEL (.XLSX) EXPORT ====================

    fun generateLedgerXlsxFile(
        customersById: Map<Long, CustomerEntity>,
        transactions: List<LedgerTransactionEntity>
    ): File {
        val file = File(exportsDir(), "hisab_report_${fileDateFormatter.format(Date())}.xlsx")
        FileOutputStream(file).use { out ->
            writeLedgerXlsx(out, customersById, transactions)
        }
        return file
    }

    fun writeLedgerXlsx(
        outputStream: OutputStream,
        customersById: Map<Long, CustomerEntity>,
        transactions: List<LedgerTransactionEntity>
    ) {
        val headers = listOf(
            "Date", "Customer", "Phone", "Type", "Amount (INR)",
            "Remaining Balance (INR)", "Invoice", "Product", "Quantity", "Notes"
        )
        val rows = mutableListOf<List<Any>>()
        rows.add(headers)
        for (tx in transactions.sortedByDescending { it.timestamp }) {
            val customer = customersById[tx.customerId]
            rows.add(
                listOf(
                    dateFormatter.format(Date(tx.timestamp)),
                    customer?.name ?: "Customer #${tx.customerId}",
                    customer?.phone ?: "",
                    tx.type,
                    tx.amount,
                    tx.balanceAfter,
                    tx.invoiceNumber,
                    tx.productName,
                    tx.quantitySummary,
                    tx.notes
                )
            )
        }

        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            rows.forEachIndexed { rIdx, cols ->
                val rowNum = rIdx + 1
                append("""<row r="$rowNum">""")
                cols.forEachIndexed { cIdx, cellVal ->
                    val colRef = columnName(cIdx) + rowNum
                    when (cellVal) {
                        is Number -> {
                            append("""<c r="$colRef"><v>${cellVal}</v></c>""")
                        }
                        else -> {
                            val escaped = escapeXml(cellVal.toString())
                            append("""<c r="$colRef" t="inlineStr"><is><t>$escaped</t></is></c>""")
                        }
                    }
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        ZipOutputStream(outputStream).use { zos ->
            writeZipEntry(
                zos,
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
            )
            writeZipEntry(
                zos,
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            writeZipEntry(
                zos,
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Hisab Ledger" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""
            )
            writeZipEntry(
                zos,
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""
            )
            writeZipEntry(zos, "xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun columnName(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.append(('A' + (i % 26)))
            i = (i / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    // ==================== FULL JSON BACKUP & RESTORE ====================

    suspend fun createBackupJsonString(): String {
        val prefs = preferencesRepository.getPreferencesOnce()
        val customers = repository.getAllCustomersOnce()
        val transactions = repository.getAllTransactionsOnce()
        val auditLogs = repository.getAllAuditLogsOnce()
        val calcHistory = repository.getAllCalculatorHistoryOnce()
        val units = repository.getAllUnitsOnce()
        val smsLogs = repository.getAllSmsLogsOnce()
        val reminders = repository.getAllRemindersOnce()

        val root = JSONObject().apply {
            put("app", "CUSTOM HISAB CALCULATOR")
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())

            put("preferences", JSONObject().apply {
                put("ownerName", prefs.ownerName)
                put("businessName", prefs.businessName)
                put("language", prefs.language.code)
                put("autoSmsEnabled", prefs.autoSmsEnabled)
                put("smsSendMode", prefs.smsSendMode.id)
                put("smsOnNewUdhaar", prefs.smsOnNewUdhaar)
                put("smsOnPaymentReceived", prefs.smsOnPaymentReceived)
                put("smsOnBalanceUpdate", prefs.smsOnBalanceUpdate)
                put("smsSignature", prefs.smsSignature)
            })

            put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("address", c.address)
                        put("openingBalance", c.openingBalance)
                        put("currentBalance", c.currentBalance)
                        put("smsConsent", c.smsConsent)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                        put("isArchived", c.isArchived)
                    })
                }
            })

            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("customerId", t.customerId)
                        put("type", t.type)
                        put("amount", t.amount)
                        put("balanceAfter", t.balanceAfter)
                        put("timestamp", t.timestamp)
                        put("notes", t.notes)
                        put("invoiceNumber", t.invoiceNumber)
                        put("productName", t.productName)
                        put("quantitySummary", t.quantitySummary)
                        put("isDeleted", t.isDeleted)
                        put("updatedAt", t.updatedAt)
                    })
                }
            })

            put("auditLogs", JSONArray().apply {
                auditLogs.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("entityType", a.entityType)
                        put("entityId", a.entityId)
                        put("customerId", a.customerId ?: JSONObject.NULL)
                        put("action", a.action)
                        put("previousSnapshotJson", a.previousSnapshotJson)
                        put("newSnapshotJson", a.newSnapshotJson)
                        put("summary", a.summary)
                        put("timestamp", a.timestamp)
                    })
                }
            })

            put("calculatorHistory", JSONArray().apply {
                calcHistory.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("moduleType", h.moduleType)
                        put("title", h.title)
                        put("expressionSummary", h.expressionSummary)
                        put("resultText", h.resultText)
                        put("resultValue", h.resultValue)
                        put("productName", h.productName)
                        put("customerName", h.customerName)
                        put("detailsJson", h.detailsJson)
                        put("timestamp", h.timestamp)
                    })
                }
            })

            put("customUnits", JSONArray().apply {
                units.forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id)
                        put("name", u.name)
                        put("symbol", u.symbol)
                        put("category", u.category)
                        put("factorToBase", u.factorToBase)
                        put("isBuiltIn", u.isBuiltIn)
                        put("createdAt", u.createdAt)
                    })
                }
            })

            put("smsLogs", JSONArray().apply {
                smsLogs.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("customerId", s.customerId)
                        put("customerName", s.customerName)
                        put("phoneNumber", s.phoneNumber)
                        put("eventType", s.eventType)
                        put("messageBody", s.messageBody)
                        put("sendMethod", s.sendMethod)
                        put("deliveryStatus", s.deliveryStatus)
                        put("dedupeKey", s.dedupeKey)
                        put("errorMessage", s.errorMessage)
                        put("timestamp", s.timestamp)
                    })
                }
            })

            put("scheduledReminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("customerId", r.customerId)
                        put("customerName", r.customerName)
                        put("phoneNumber", r.phoneNumber)
                        put("scheduledAt", r.scheduledAt)
                        put("messageBody", r.messageBody)
                        put("status", r.status)
                        put("createdAt", r.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun generateBackupJsonFile(): File {
        val file = File(exportsDir(), "custom_hisab_backup_${fileDateFormatter.format(Date())}.json")
        file.writeText(createBackupJsonString(), Charsets.UTF_8)
        return file
    }

    suspend fun restoreFromBackupJson(jsonText: String): RestoreSummary {
        val root = JSONObject(jsonText)
        if (!root.has("customers") || !root.has("transactions")) {
            throw IllegalArgumentException("Invalid Custom Hisab backup file")
        }

        val customers = mutableListOf<CustomerEntity>()
        val cArr = root.getJSONArray("customers")
        for (i in 0 until cArr.length()) {
            val o = cArr.getJSONObject(i)
            customers.add(
                CustomerEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    phone = o.getString("phone"),
                    address = o.optString("address", ""),
                    openingBalance = o.optDouble("openingBalance", 0.0),
                    currentBalance = o.optDouble("currentBalance", 0.0),
                    smsConsent = o.optBoolean("smsConsent", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    isArchived = o.optBoolean("isArchived", false)
                )
            )
        }

        val transactions = mutableListOf<LedgerTransactionEntity>()
        val tArr = root.getJSONArray("transactions")
        for (i in 0 until tArr.length()) {
            val o = tArr.getJSONObject(i)
            transactions.add(
                LedgerTransactionEntity(
                    id = o.getLong("id"),
                    customerId = o.getLong("customerId"),
                    type = o.getString("type"),
                    amount = o.getDouble("amount"),
                    balanceAfter = o.optDouble("balanceAfter", 0.0),
                    timestamp = o.getLong("timestamp"),
                    notes = o.optString("notes", ""),
                    invoiceNumber = o.optString("invoiceNumber", ""),
                    productName = o.optString("productName", ""),
                    quantitySummary = o.optString("quantitySummary", ""),
                    isDeleted = o.optBoolean("isDeleted", false),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val auditLogs = mutableListOf<AuditLogEntity>()
        val aArr = root.optJSONArray("auditLogs") ?: JSONArray()
        for (i in 0 until aArr.length()) {
            val o = aArr.getJSONObject(i)
            auditLogs.add(
                AuditLogEntity(
                    id = o.getLong("id"),
                    entityType = o.getString("entityType"),
                    entityId = o.getLong("entityId"),
                    customerId = if (o.isNull("customerId")) null else o.getLong("customerId"),
                    action = o.getString("action"),
                    previousSnapshotJson = o.optString("previousSnapshotJson", ""),
                    newSnapshotJson = o.optString("newSnapshotJson", ""),
                    summary = o.getString("summary"),
                    timestamp = o.getLong("timestamp")
                )
            )
        }

        val calcHistory = mutableListOf<CalculatorHistoryEntity>()
        val hArr = root.optJSONArray("calculatorHistory") ?: JSONArray()
        for (i in 0 until hArr.length()) {
            val o = hArr.getJSONObject(i)
            calcHistory.add(
                CalculatorHistoryEntity(
                    id = o.getLong("id"),
                    moduleType = o.getString("moduleType"),
                    title = o.getString("title"),
                    expressionSummary = o.getString("expressionSummary"),
                    resultText = o.getString("resultText"),
                    resultValue = o.optDouble("resultValue", 0.0),
                    productName = o.optString("productName", ""),
                    customerName = o.optString("customerName", ""),
                    detailsJson = o.optString("detailsJson", ""),
                    timestamp = o.getLong("timestamp")
                )
            )
        }

        val units = mutableListOf<CustomUnitEntity>()
        val uArr = root.optJSONArray("customUnits") ?: JSONArray()
        for (i in 0 until uArr.length()) {
            val o = uArr.getJSONObject(i)
            units.add(
                CustomUnitEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    symbol = o.getString("symbol"),
                    category = o.getString("category"),
                    factorToBase = o.getDouble("factorToBase"),
                    isBuiltIn = o.optBoolean("isBuiltIn", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val smsLogs = mutableListOf<SmsLogEntity>()
        val sArr = root.optJSONArray("smsLogs") ?: JSONArray()
        for (i in 0 until sArr.length()) {
            val o = sArr.getJSONObject(i)
            smsLogs.add(
                SmsLogEntity(
                    id = o.getLong("id"),
                    customerId = o.getLong("customerId"),
                    customerName = o.getString("customerName"),
                    phoneNumber = o.getString("phoneNumber"),
                    eventType = o.getString("eventType"),
                    messageBody = o.getString("messageBody"),
                    sendMethod = o.getString("sendMethod"),
                    deliveryStatus = o.getString("deliveryStatus"),
                    dedupeKey = o.optString("dedupeKey", ""),
                    errorMessage = o.optString("errorMessage", ""),
                    timestamp = o.getLong("timestamp")
                )
            )
        }

        val reminders = mutableListOf<ScheduledReminderEntity>()
        val rArr = root.optJSONArray("scheduledReminders") ?: JSONArray()
        for (i in 0 until rArr.length()) {
            val o = rArr.getJSONObject(i)
            reminders.add(
                ScheduledReminderEntity(
                    id = o.getLong("id"),
                    customerId = o.getLong("customerId"),
                    customerName = o.getString("customerName"),
                    phoneNumber = o.getString("phoneNumber"),
                    scheduledAt = o.getLong("scheduledAt"),
                    messageBody = o.getString("messageBody"),
                    status = o.getString("status"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        repository.replaceAllDataFromBackup(
            customers = customers,
            transactions = transactions,
            auditLogs = auditLogs,
            calculatorHistory = calcHistory,
            customUnits = units,
            smsLogs = smsLogs,
            reminders = reminders
        )

        root.optJSONObject("preferences")?.let { p ->
            preferencesRepository.restoreFromBackup(
                UserPreferences(
                    ownerName = p.optString("ownerName", "Hardik Kumar"),
                    businessName = p.optString("businessName", "CUSTOM HISAB"),
                    language = AppLanguage.fromCode(p.optString("language", "en")),
                    autoSmsEnabled = p.optBoolean("autoSmsEnabled", false),
                    smsSendMode = SmsSendMode.fromId(p.optString("smsSendMode", SmsSendMode.INTENT_FALLBACK.id)),
                    smsOnNewUdhaar = p.optBoolean("smsOnNewUdhaar", true),
                    smsOnPaymentReceived = p.optBoolean("smsOnPaymentReceived", true),
                    smsOnBalanceUpdate = p.optBoolean("smsOnBalanceUpdate", false),
                    smsSignature = p.optString("smsSignature", "CUSTOM HISAB")
                )
            )
        }

        return RestoreSummary(
            customersCount = customers.size,
            transactionsCount = transactions.size,
            calculatorHistoryCount = calcHistory.size
        )
    }

    data class RestoreSummary(
        val customersCount: Int,
        val transactionsCount: Int,
        val calculatorHistoryCount: Int
    )
}
