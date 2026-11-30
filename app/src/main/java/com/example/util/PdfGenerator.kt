package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.WorkOrder
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

object PdfGenerator {

    fun generateWorkOrderPdf(context: Context, order: WorkOrder): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        drawOrderPage(canvas, order)

        pdfDocument.finishPage(page)

        val ordersDir = File(context.filesDir, "orders")
        if (!ordersDir.exists()) {
            ordersDir.mkdirs()
        }

        val pdfFile = File(ordersDir, "OT_${order.orderNumber}.pdf")
        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return pdfFile
    }

    fun generateExecutiveReportPdf(context: Context, order: WorkOrder): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        drawExecutiveReportPage(canvas, order)

        pdfDocument.finishPage(page)

        val reportsDir = File(context.filesDir, "reports")
        if (!reportsDir.exists()) {
            reportsDir.mkdirs()
        }

        val pdfFile = File(reportsDir, "Reporte_Ejecutivo_OT_${order.orderNumber}.pdf")
        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return pdfFile
    }

    private fun drawExecutiveReportPage(canvas: Canvas, order: WorkOrder) {
        val report = ExecutiveReportHelper.buildOrderExecutiveReport(order)
        val paint = Paint().apply { isAntiAlias = true }
        canvas.drawColor(Color.WHITE)

        val margin = 24f
        val pageWidth = 595f
        val contentWidth = pageWidth - (margin * 2)

        // Top Executive Banner
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(22, 42, 98)
        canvas.drawRoundRect(RectF(margin, margin, pageWidth - margin, margin + 62f), 8f, 8f, paint)

        drawBrandLogo(canvas, margin + 12f, margin + 18f, 100f, 26f, order.brand.ifBlank { "STA" })

        paint.color = Color.WHITE
        paint.textSize = 13.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("REPORTE EJECUTIVO DE ORDEN DE TRABAJO", margin + 124f, margin + 27f, paint)

        paint.textSize = 9.5f
        paint.color = Color.rgb(203, 213, 225)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        drawSingleLineEllipsized(
            canvas,
            "${report.staName} • ${report.cityDepartment}",
            margin + 124f,
            margin + 43f,
            contentWidth - 235f,
            paint
        )

        // Right badge: Order Number + Status
        paint.color = Color.rgb(220, 38, 38)
        canvas.drawRoundRect(RectF(pageWidth - margin - 104f, margin + 12f, pageWidth - margin - 10f, margin + 34f), 5f, 5f, paint)
        paint.color = Color.WHITE
        paint.textSize = 10.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("OT Nº ${report.orderNumber}", pageWidth - margin - 96f, margin + 27f, paint)

        paint.color = Color.rgb(22, 163, 74)
        canvas.drawRoundRect(RectF(pageWidth - margin - 104f, margin + 38f, pageWidth - margin - 10f, margin + 52f), 4f, 4f, paint)
        paint.color = Color.WHITE
        paint.textSize = 7.5f
        canvas.drawText(report.status, pageWidth - margin - 84f, margin + 48f, paint)

        // KPI Row (4 Tiles)
        var y = margin + 74f
        val kpiGap = 8f
        val kpiWidth = (contentWidth - (kpiGap * 3)) / 4f
        val kpiHeight = 46f

        data class KpiTile(val title: String, val value: String, val sub: String, val accent: Int)
        val tiles = listOf(
            KpiTile(
                "REPUESTOS TOTAL",
                "S/ ${String.format(Locale.US, "%.2f", report.totalPartsCostSoles)}",
                "${report.totalPartsUnits} unid. (${report.spareParts.size} ítems)",
                Color.rgb(124, 58, 237)
            ),
            KpiTile(
                "TIPO DE SERVICIO",
                report.serviceType,
                "Entrega: ${report.deliveryDate}",
                Color.rgb(30, 64, 175)
            ),
            KpiTile(
                "FIRMAS CONFORMIDAD",
                "${report.signaturesCount} / 4",
                "Recepción y entrega",
                Color.rgb(22, 163, 74)
            ),
            KpiTile(
                "TRAZABILIDAD GPS",
                if (report.hasGps) "Registrada" else "No registrada",
                if (report.hasGps) report.gpsCoordinatesText else "Sin coordenadas",
                Color.rgb(2, 132, 199)
            )
        )

        tiles.forEachIndexed { idx, tile ->
            val kx = margin + idx * (kpiWidth + kpiGap)
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(248, 250, 252)
            canvas.drawRoundRect(RectF(kx, y, kx + kpiWidth, y + kpiHeight), 6f, 6f, paint)

            paint.style = Paint.Style.STROKE
            paint.color = Color.rgb(203, 213, 225)
            paint.strokeWidth = 0.8f
            canvas.drawRoundRect(RectF(kx, y, kx + kpiWidth, y + kpiHeight), 6f, 6f, paint)

            // Accent bar
            paint.style = Paint.Style.FILL
            paint.color = tile.accent
            canvas.drawRoundRect(RectF(kx, y, kx + 3.5f, y + kpiHeight), 2f, 2f, paint)

            paint.color = Color.rgb(100, 116, 139)
            paint.textSize = 6.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(tile.title, kx + 8f, y + 12f, paint)

            paint.color = tile.accent
            paint.textSize = if (tile.value.length > 16) 8.5f else 10.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            drawSingleLineEllipsized(canvas, tile.value, kx + 8f, y + 27f, kpiWidth - 14f, paint)

            paint.color = Color.rgb(71, 85, 105)
            paint.textSize = 6.3f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            drawSingleLineEllipsized(canvas, tile.sub, kx + 8f, y + 39f, kpiWidth - 14f, paint)
        }

        // Section 1: Resumen de Cliente y Unidad
        y += kpiHeight + 16f
        paint.color = Color.rgb(20, 50, 130)
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("1. RESUMEN DE CLIENTE, UNIDAD Y ATENCIÓN", margin, y, paint)

        y += 6f
        val sec1Top = y
        val sec1Height = 96f
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(203, 213, 225)
        canvas.drawRoundRect(RectF(margin, sec1Top, pageWidth - margin, sec1Top + sec1Height), 6f, 6f, paint)

        paint.style = Paint.Style.FILL
        val lblPaint = Paint().apply {
            isAntiAlias = true
            textSize = 7.5f
            color = Color.rgb(30, 41, 59)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valPaint = Paint().apply {
            isAntiAlias = true
            textSize = 7.5f
            color = Color.rgb(51, 65, 85)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val col1LX = margin + 10f
        val col1VX = col1LX + lblPaint.measureText("TELÉFONO:") + 8f
        val col2LX = margin + 278f
        val col2VX = col2LX + lblPaint.measureText("KILOMETRAJE:") + 8f
        val col1MaxW = col2LX - col1VX - 10f
        val col2MaxW = pageWidth - margin - 10f - col2VX

        val sec1Rows = listOf(
            ("CLIENTE:" to report.clientName) to ("UNIDAD:" to "${report.vehicleBrand} ${report.vehicleModel}"),
            ("DNI / RUC:" to report.clientDniRuc) to ("TIPO:" to report.vehicleType),
            ("TELÉFONO:" to report.clientPhone) to ("Nº PLACA:" to report.plateNumber),
            ("CORREO:" to report.clientEmail) to ("Nº CHASIS:" to report.chassisNumber),
            ("ATENCIÓN:" to "${report.attentionDate} (${report.registrationTime})") to ("KILOMETRAJE:" to report.mileage),
            ("ENTREGA:" to report.deliveryDate) to ("TÉCNICO:" to report.technicianName)
        )

        var ry = sec1Top + 14f
        for ((left, right) in sec1Rows) {
            canvas.drawText(left.first, col1LX, ry, lblPaint)
            drawSingleLineEllipsized(canvas, left.second, col1VX, ry, col1MaxW, valPaint)
            canvas.drawText(right.first, col2LX, ry, lblPaint)
            drawSingleLineEllipsized(canvas, right.second, col2VX, ry, col2MaxW, valPaint)
            ry += 14f
        }

        // Section 2: Diagnóstico Técnico y Observaciones
        y = sec1Top + sec1Height + 16f
        paint.color = Color.rgb(20, 50, 130)
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("2. DIAGNÓSTICO TÉCNICO Y OBSERVACIONES", margin, y, paint)

        y += 6f
        val halfBoxW = (contentWidth - 8f) / 2f
        val obsBoxH = 54f
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(203, 213, 225)
        canvas.drawRoundRect(RectF(margin, y, margin + halfBoxW, y + obsBoxH), 6f, 6f, paint)
        canvas.drawRoundRect(RectF(margin + halfBoxW + 8f, y, pageWidth - margin, y + obsBoxH), 6f, 6f, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(30, 41, 59)
        paint.textSize = 7f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("OBSERVACIONES DEL CLIENTE:", margin + 8f, y + 12f, paint)
        canvas.drawText("OBSERVACIÓN DEL STA:", margin + halfBoxW + 16f, y + 12f, paint)

        drawMultilineText(canvas, report.clientObservations, margin + 8f, y + 23f, halfBoxW - 16f, 3)
        drawMultilineText(canvas, report.staObservations, margin + halfBoxW + 16f, y + 23f, halfBoxW - 16f, 3)

        y += obsBoxH + 8f
        val diagBoxH = 68f
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(203, 213, 225)
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + diagBoxH), 6f, 6f, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(30, 41, 59)
        paint.textSize = 7.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DIAGNÓSTICO Y TRABAJO REALIZADO:", margin + 8f, y + 13f, paint)
        drawMultilineText(canvas, report.diagnosisAndWorkDone, margin + 8f, y + 24f, contentWidth - 16f, 4)

        // Section 3: Detalle Económico de Repuestos (S/)
        y += diagBoxH + 16f
        paint.color = Color.rgb(20, 50, 130)
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("3. RESUMEN ECONÓMICO DE REPUESTOS UTILIZADOS (SOLES)", margin, y, paint)

        y += 6f
        val tableHeaderH = 18f
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(241, 245, 249)
        canvas.drawRect(margin, y, pageWidth - margin, y + tableHeaderH, paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(203, 213, 225)
        canvas.drawRect(margin, y, pageWidth - margin, y + tableHeaderH, paint)

        val colCantX = margin + 8f
        val colCodX = margin + 45f
        val colDescX = margin + 120f
        val colUnitX = pageWidth - margin - 140f
        val colSubX = pageWidth - margin - 70f

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(30, 41, 59)
        paint.textSize = 7.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("CANT.", colCantX, y + 12f, paint)
        canvas.drawText("CÓDIGO", colCodX, y + 12f, paint)
        canvas.drawText("DESCRIPCIÓN", colDescX, y + 12f, paint)
        canvas.drawText("P. UNIT (S/)", colUnitX, y + 12f, paint)
        canvas.drawText("SUBTOTAL (S/)", colSubX, y + 12f, paint)

        y += tableHeaderH
        val maxTableRows = 8
        val displayedParts = report.spareParts.take(maxTableRows)
        if (displayedParts.isEmpty()) {
            paint.style = Paint.Style.STROKE
            paint.color = Color.rgb(226, 232, 240)
            canvas.drawRect(margin, y, pageWidth - margin, y + 20f, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(100, 116, 139)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            canvas.drawText("No se registraron repuestos utilizados en esta orden.", colCantX, y + 13f, paint)
            y += 20f
        } else {
            for (part in displayedParts) {
                val rowH = 16f
                paint.style = Paint.Style.STROKE
                paint.color = Color.rgb(226, 232, 240)
                canvas.drawRect(margin, y, pageWidth - margin, y + rowH, paint)

                val qty = part.quantity.coerceAtLeast(0)
                val sub = qty * part.unitPrice.coerceAtLeast(0.0)
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(51, 65, 85)
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                canvas.drawText("$qty", colCantX, y + 11f, paint)
                drawSingleLineEllipsized(canvas, part.code.ifBlank { "-" }, colCodX, y + 11f, colDescX - colCodX - 6f, paint)
                drawSingleLineEllipsized(canvas, part.description, colDescX, y + 11f, colUnitX - colDescX - 8f, paint)
                canvas.drawText(String.format(Locale.US, "S/ %.2f", part.unitPrice), colUnitX, y + 11f, paint)
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(String.format(Locale.US, "S/ %.2f", sub), colSubX, y + 11f, paint)
                y += rowH
            }
            if (report.spareParts.size > maxTableRows) {
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(100, 116, 139)
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                canvas.drawText("+ ${report.spareParts.size - maxTableRows} ítems adicionales incluidos en el total.", colCantX, y + 11f, paint)
                y += 14f
            }
        }

        // Total Row
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(245, 243, 255)
        canvas.drawRect(margin, y, pageWidth - margin, y + 22f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(196, 181, 253)
        canvas.drawRect(margin, y, pageWidth - margin, y + 22f, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(76, 29, 149)
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("REPUESTOS TOTAL (SOLES):", colDescX, y + 14.5f, paint)
        canvas.drawText(String.format(Locale.US, "S/ %.2f", report.totalPartsCostSoles), colSubX - 6f, y + 14.5f, paint)

        // Section 4: Conformidad y Trazabilidad
        y += 38f
        paint.color = Color.rgb(20, 50, 130)
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("4. CONFORMIDAD, INVENTARIO Y TRAZABILIDAD", margin, y, paint)

        y += 6f
        val sec4H = 74f
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(203, 213, 225)
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + sec4H), 6f, 6f, paint)

        paint.style = Paint.Style.FILL
        var cY = y + 14f
        canvas.drawText("• Declaración de Conformidad:", margin + 10f, cY, lblPaint)
        drawSingleLineEllipsized(
            canvas,
            "${report.declarationPersonName} (DNI: ${report.declarationPersonDni}) — Firmas registradas: ${report.signaturesCount}/4",
            margin + 140f,
            cY,
            contentWidth - 150f,
            valPaint
        )
        cY += 15f
        canvas.drawText("• Inventario y Combustible:", margin + 10f, cY, lblPaint)
        drawSingleLineEllipsized(
            canvas,
            "Combustible ingreso: ${report.fuelPercent}% • Ítems verificados: ${report.inventoryCheckedCount}/16",
            margin + 140f,
            cY,
            contentWidth - 150f,
            valPaint
        )
        cY += 15f
        canvas.drawText("• Geolocalización GPS:", margin + 10f, cY, lblPaint)
        val gpsLine = if (report.geoAddress.isNotBlank()) "${report.gpsCoordinatesText} (${report.geoAddress})" else report.gpsCoordinatesText
        drawSingleLineEllipsized(canvas, gpsLine, margin + 140f, cY, contentWidth - 150f, valPaint)
        cY += 15f
        canvas.drawText("• Técnico Responsable:", margin + 10f, cY, lblPaint)
        drawSingleLineEllipsized(
            canvas,
            "${report.technicianName} (${report.technicianEmail})",
            margin + 140f,
            cY,
            contentWidth - 150f,
            valPaint
        )

        // Footer
        paint.color = Color.rgb(148, 163, 184)
        paint.textSize = 6.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(
            "Documento Ejecutivo generado automáticamente por Sistema STA • Orden de Trabajo Nº ${report.orderNumber}",
            margin,
            842f - margin,
            paint
        )
    }

    private fun drawOrderPage(canvas: Canvas, order: WorkOrder) {
        val paint = Paint().apply { isAntiAlias = true }

        // Background white
        canvas.drawColor(Color.WHITE)

        val margin = 20f
        val pageWidth = 595f
        val contentWidth = pageWidth - (margin * 2)

        // Outer border
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(180, 180, 180)
        paint.strokeWidth = 1f
        canvas.drawRect(margin, margin, pageWidth - margin, 842f - margin, paint)

        // --- 1. HEADER WITH LOGO ACCORDING TO REGISTERED VEHICLE BRAND ---
        val brandName = order.brand.ifBlank { "MOTO" }
        // Left: Dynamic brand logo of the registered vehicle
        drawBrandLogo(canvas, margin + 8, margin + 8, 115f, 26f, brandName)

        // Center Title & Serial Number
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(20, 20, 20)
        paint.textSize = 15.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("ORDEN DE TRABAJO", margin + 140, margin + 26, paint)

        // Right: Serial number & pending badge if applicable
        paint.color = Color.rgb(210, 35, 35)
        paint.textSize = 16f
        canvas.drawText("Nº ${order.orderNumber}", pageWidth - margin - 120, margin + 24, paint)

        if (order.status != "COMPLETADO") {
            paint.color = Color.rgb(217, 119, 6)
            paint.textSize = 6.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("ESTADO: ${order.status} (SIN ENTREGA)", pageWidth - margin - 140, margin + 35, paint)
        }

        // Top line
        var y = margin + 42
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(200, 200, 200)
        paint.strokeWidth = 0.8f
        canvas.drawLine(margin, y, pageWidth - margin, y, paint)

        // --- 2. HEADER METADATA (FECHA, STA, DISTRITO, PROVINCIA, DEPARTAMENTO) ---
        y += 12
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(30, 30, 30)
        paint.textSize = 7.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("SERVICIO TÉCNICO AUTORIZADO:", margin + 8, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(order.staName.ifBlank { "SERVICIO TÉCNICO AUTORIZADO" }, margin + 140, y, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("FECHA DE ATENCIÓN:", pageWidth - margin - 165, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(order.attentionDate, pageWidth - margin - 70, y, paint)

        y += 11
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DISTRITO:", margin + 8, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        drawSingleLineEllipsized(canvas, order.city, margin + 52, y, 128f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("PROVINCIA:", margin + 188, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        drawSingleLineEllipsized(canvas, order.province, margin + 240, y, 125f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DEPARTAMENTO:", margin + 372, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        drawSingleLineEllipsized(canvas, order.department, margin + 448, y, pageWidth - margin - 8 - (margin + 448), paint)

        // Divider
        y += 8
        canvas.drawLine(margin, y, pageWidth - margin, y, paint)

        // --- 3. DATOS DEL CLIENTE ---
        y += 11
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(20, 50, 130)
        canvas.drawText("DATOS DEL CLIENTE", margin + 8, y, paint)

        y += 11
        paint.color = Color.rgb(40, 40, 40)
        paint.textSize = 7.5f
        canvas.drawText("NOMBRES Y APELLIDOS:", margin + 8, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(order.clientName, margin + 110, y, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("TELÉFONO:", margin + 350, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(order.clientPhone, margin + 400, y, paint)

        y += 11
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DIRECCIÓN:", margin + 8, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(order.clientAddress, margin + 65, y, paint)

        y += 11
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("E-MAIL:", margin + 8, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(order.clientEmail, margin + 50, y, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DNI / RUC:", margin + 350, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(order.clientDniRuc, margin + 400, y, paint)

        // Divider
        y += 8
        canvas.drawLine(margin, y, pageWidth - margin, y, paint)

        // --- 4. TIPO DE VEHICULO / PRODUCTO ---
        y += 11
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(20, 50, 130)
        canvas.drawText("TIPO DE VEHICULO / PRODUCTO:", margin + 8, y, paint)

        val vTypes = listOf("Motocicleta Lineal", "Mototaxi", "Carguero", "Motor", "Otros")
        var vx = margin + 140
        paint.color = Color.rgb(40, 40, 40)
        paint.textSize = 7f
        for (vt in vTypes) {
            val isChecked = order.vehicleType.contains(vt, ignoreCase = true)
            drawCheckbox(canvas, vx, y - 6, isChecked)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(vt, vx + 12, y, paint)
            vx += 78
        }

        // Divider
        y += 8
        canvas.drawLine(margin, y, pageWidth - margin, y, paint)

        // --- 5. DATOS DE LA UNIDAD ---
        y += 11
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(20, 50, 130)
        paint.textSize = 7.5f
        canvas.drawText("DATOS DE LA UNIDAD", margin + 8, y, paint)

        // Uniform column alignment based on widest label in each column
        val leftLabelX = margin + 8f
        val leftValueX = leftLabelX + paint.measureText("Nº CHASIS:") + 10f
        val rightLabelX = margin + 270f
        val rightValueX = rightLabelX + paint.measureText("FECHA DE COMPRA:") + 10f
        val leftMaxW = (rightLabelX - leftValueX - 10f).coerceAtLeast(80f)
        val rightMaxW = (pageWidth - margin - 8f - rightValueX).coerceAtLeast(70f)

        val boldUnitPaint = Paint(paint).apply {
            color = Color.rgb(40, 40, 40)
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normalUnitPaint = Paint(paint).apply {
            color = Color.rgb(40, 40, 40)
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val unitRows = listOf(
            Pair("MARCA:" to order.brand, "COLOR:" to order.color),
            Pair("MODELO:" to order.model, "Nº PLACA:" to order.plateNumber.ifBlank { "S/P (En Trámite)" }),
            Pair("Nº CHASIS:" to order.chassisNumber, "KILOMETRAJE:" to if (order.mileage.isNotBlank()) "${order.mileage} km" else ""),
            Pair("Nº MOTOR:" to order.engineNumber, "CILINDRADA:" to order.displacement),
            Pair(null to "", "FECHA DE COMPRA:" to order.purchaseDate)
        )

        for ((leftPair, rightPair) in unitRows) {
            y += 11
            if (leftPair.first != null) {
                canvas.drawText(leftPair.first!!, leftLabelX, y, boldUnitPaint)
                drawSingleLineEllipsized(canvas, leftPair.second, leftValueX, y, leftMaxW, normalUnitPaint)
            }
            if (rightPair.first != null) {
                canvas.drawText(rightPair.first!!, rightLabelX, y, boldUnitPaint)
                drawSingleLineEllipsized(canvas, rightPair.second, rightValueX, y, rightMaxW, normalUnitPaint)
            }
        }

        // Divider
        y += 8
        paint.color = Color.rgb(40, 40, 40)
        canvas.drawLine(margin, y, pageWidth - margin, y, paint)

        // --- 6. TIPO DE SERVICIO ---
        y += 11
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(20, 50, 130)
        canvas.drawText("TIPO DE SERVICIO:", margin + 8, y, paint)

        val sTypes = listOf(
            "Mantenimiento Preventivo", "Reparación", "Atención por Garantía",
            "Auxilio Mecánico", "Activación", "Recuperación", "Ensamblaje / PDI"
        )
        y += 10
        var sx = margin + 8
        paint.color = Color.rgb(40, 40, 40)
        paint.textSize = 6.8f
        for (st in sTypes) {
            val checked = order.serviceTypes.contains(st, ignoreCase = true)
            drawCheckbox(canvas, sx, y - 6, checked)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(st, sx + 10, y, paint)
            sx += if (st.length > 18) 100 else 75
            if (sx > pageWidth - margin - 60) {
                sx = margin + 8
                y += 10
            }
        }

        // Divider
        y += 7
        canvas.drawLine(margin, y, pageWidth - margin, y, paint)

        // --- 7. OBSERVACIONES DEL CLIENTE & STA ---
        val boxWidth = (contentWidth - 8) / 2
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(20, 50, 130)
        paint.textSize = 7f
        canvas.drawText("OBSERVACIONES DEL CLIENTE (Lo manifestado):", margin + 8, y + 10, paint)
        canvas.drawText("OBSERVACIÓN DEL STA (Condición visual, accesorios):", margin + boxWidth + 12, y + 10, paint)

        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(210, 210, 210)
        canvas.drawRect(margin + 6, y + 14, margin + boxWidth + 2, y + 46, paint)
        canvas.drawRect(margin + boxWidth + 10, y + 14, pageWidth - margin - 6, y + 46, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(50, 50, 50)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 6.5f
        drawMultilineText(canvas, order.clientObservations, margin + 10, y + 23, boxWidth - 8, 3)
        drawMultilineText(canvas, order.staObservations, margin + boxWidth + 14, y + 23, boxWidth - 8, 3)

        y += 50

        // --- 8. DIAGNÓSTICO Y TRABAJO REALIZADO & REPUESTOS ---
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(20, 50, 130)
        paint.textSize = 7f
        canvas.drawText("DIAGNÓSTICO Y TRABAJO REALIZADO:", margin + 8, y + 8, paint)
        canvas.drawText("REPUESTOS UTILIZADOS:", margin + boxWidth + 12, y + 8, paint)

        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(210, 210, 210)
        canvas.drawRect(margin + 6, y + 12, margin + boxWidth + 2, y + 62, paint)
        canvas.drawRect(margin + boxWidth + 10, y + 12, pageWidth - margin - 6, y + 62, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(50, 50, 50)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 6.5f
        drawMultilineText(canvas, order.diagnosisAndWorkDone, margin + 10, y + 21, boxWidth - 8, 5)

        // Draw spare parts table
        drawSparePartsSummary(canvas, order.sparePartsJson, margin + boxWidth + 12, y + 21, boxWidth - 10)

        y += 66

        // --- 9. DECLARACIÓN DE CONFORMIDAD Y ENTREGA ---
        paint.color = Color.rgb(240, 243, 248)
        paint.style = Paint.Style.FILL
        canvas.drawRect(margin + 6, y, pageWidth - margin - 6, y + 26, paint)

        paint.color = Color.rgb(40, 40, 40)
        paint.textSize = 6.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val legalText = "Yo, ${order.declarationPersonName.ifBlank { order.clientName }}, identificado(a) con D.N.I. Nº ${order.declarationPersonDni.ifBlank { order.clientDniRuc }}, manifiesto mediante el presente documento, mi satisfacción por el trabajo realizado. Luego de probar el vehículo, doy conformidad que las fallas y observaciones antes del servicio han sido superadas, sin lugar a otro reclamo."
        drawMultilineText(canvas, legalText, margin + 10, y + 8, contentWidth - 16, 3)

        y += 30

        // Delivery Signatures
        val sigBoxWidth = (contentWidth - 20) / 3
        drawSignatureBox(
            canvas = canvas,
            x = margin + 10,
            y = y,
            width = sigBoxWidth,
            height = 46f,
            title = "FIRMA DEL TALLER AUTORIZADO",
            signatureBase64 = order.mechanicDeliverySignature,
            name = order.mechanicDeliveryName,
            dni = order.mechanicDeliveryDni
        )

        // Date centered between delivery signature boxes
        drawCenteredSignatureDate(
            canvas = canvas,
            centerX = pageWidth / 2f,
            boxTopY = y,
            boxHeight = 46f,
            label = "FECHA DE ENTREGA:",
            dateText = order.deliveryDate.ifBlank { order.attentionDate },
            paint = paint
        )

        drawSignatureBox(
            canvas = canvas,
            x = pageWidth - margin - sigBoxWidth - 10,
            y = y,
            width = sigBoxWidth,
            height = 46f,
            title = "FIRMA DEL CLIENTE",
            signatureBase64 = order.clientDeliverySignature,
            name = order.declarationPersonName.ifBlank { order.clientName },
            dni = order.declarationPersonDni.ifBlank { order.clientDniRuc }
        )

        y += 52

        // Divider banner for INVENTARIO DE RECEPCIÓN
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(30, 41, 59)
        canvas.drawRect(margin, y, pageWidth - margin, y + 16, paint)

        paint.color = Color.WHITE
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("INVENTARIO DE RECEPCIÓN", margin + 10, y + 12, paint)

        paint.color = Color.rgb(255, 120, 120)
        canvas.drawText("Nº ${order.orderNumber}", pageWidth - margin - 80, y + 12, paint)

        y += 20

        // --- 10. INVENTARIO DE RECEPCIÓN (GAUGE + CHECKLIST) ---
        // Fuel Gauge drawing
        drawFuelGauge(canvas, margin + 15, y, 75f, 40f, order.fuelLevel)

        // Basic inventory metadata
        paint.color = Color.rgb(40, 40, 40)
        paint.textSize = 6.8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Km: ${order.inventoryMileage.ifBlank { order.mileage }}", margin + 10, y + 52, paint)
        canvas.drawText("Mod: ${order.inventoryModel.ifBlank { order.model }}", margin + 10, y + 62, paint)
        canvas.drawText("Placa: ${order.inventoryPlate.ifBlank { order.plateNumber.ifBlank { "S/P" } }}", margin + 10, y + 72, paint)

        // 15 Checklist Items in 3 columns
        val col1X = margin + 105
        val col2X = margin + 225
        val col3X = margin + 355
        var cy = y + 8

        val checkItems = listOf(
            Triple("Tarjeta Propiedad", order.invPropertyCard, col1X),
            Triple("Asiento", order.invSeat, col2X),
            Triple("Pedal Arranque", order.invKickStarter, col3X),

            Triple("SOAT", order.invSoat, col1X),
            Triple("Manual de Propietario", order.invOwnerManual, col2X),
            Triple("Pedal Cambio", order.invGearPedal, col3X),

            Triple("Casco", order.invHelmet, col1X),
            Triple("Espejo (I) [D]", order.invLeftMirror && order.invRightMirror, col2X),
            Triple("Claxon", order.invHorn, col3X),

            Triple("Batería", order.invBattery, col1X),
            Triple("Faro Delantero", order.invFrontLight, col2X),
            Triple("Video Moto", order.invVideoRecord, col3X),

            Triple("Tapa Combustible", order.invFuelCap, col1X),
            Triple("Luces Direccionales", order.invTurnSignals, col2X),
            Triple("Llave Contacto", order.invContactKey, col3X)
        )

        for (i in 0 until checkItems.size step 3) {
            val item1 = checkItems[i]
            val item2 = checkItems[i + 1]
            val item3 = checkItems[i + 2]

            drawCheckbox(canvas, item1.third, cy - 6, item1.second)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(item1.first, item1.third + 10, cy, paint)

            drawCheckbox(canvas, item2.third, cy - 6, item2.second)
            canvas.drawText(item2.first, item2.third + 10, cy, paint)

            drawCheckbox(canvas, item3.third, cy - 6, item3.second)
            canvas.drawText(item3.first, item3.third + 10, cy, paint)

            cy += 12
        }

        y += 76

        // Reception Signatures
        drawSignatureBox(
            canvas = canvas,
            x = margin + 10,
            y = y,
            width = sigBoxWidth,
            height = 46f,
            title = "FIRMA RECEPCIONISTA STA",
            signatureBase64 = order.mechanicReceptionSignature,
            name = order.mechanicReceptionName,
            dni = order.mechanicReceptionDni
        )

        // Date centered between reception signature boxes
        drawCenteredSignatureDate(
            canvas = canvas,
            centerX = pageWidth / 2f,
            boxTopY = y,
            boxHeight = 46f,
            label = "FECHA DE RECEPCIÓN:",
            dateText = order.receptionDate.ifBlank { order.attentionDate },
            paint = paint
        )

        drawSignatureBox(
            canvas = canvas,
            x = pageWidth - margin - sigBoxWidth - 10,
            y = y,
            width = sigBoxWidth,
            height = 46f,
            title = "FIRMA RECEPCIÓN CLIENTE",
            signatureBase64 = order.clientReceptionSignature,
            name = order.clientReceptionName.ifBlank { order.clientName },
            dni = order.clientReceptionDni.ifBlank { order.clientDniRuc }
        )

        // --- PIE DEL INVENTARIO DE RECEPCIÓN: GPS REGISTRADO Y HORA DE REGISTRO ---
        y += 50
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(240, 244, 255)
        canvas.drawRect(margin + 6, y, pageWidth - margin - 6, y + 15, paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(199, 210, 254)
        paint.strokeWidth = 0.8f
        canvas.drawRect(margin + 6, y, pageWidth - margin - 6, y + 15, paint)

        paint.style = Paint.Style.FILL
        paint.textSize = 6.4f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(29, 78, 216)
        canvas.drawText("GPS REGISTRADO:", margin + 12, y + 10.5f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(30, 41, 59)
        val gpsCoords = if (order.latitude != null && order.longitude != null) {
            String.format(java.util.Locale.US, "Lat: %.6f, Lng: %.6f", order.latitude, order.longitude) +
                if (order.geoAddress.isNotBlank()) " • ${order.geoAddress.take(45)}" else ""
        } else {
            "Sin coordenadas capturadas"
        }
        canvas.drawText(gpsCoords, margin + 88, y + 10.5f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(29, 78, 216)
        canvas.drawText("HORA DE REGISTRO:", pageWidth - margin - 150, y + 10.5f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(30, 41, 59)
        val regTime = order.registrationTime.ifBlank { "10:30 AM" }
        canvas.drawText(regTime, pageWidth - margin - 65, y + 10.5f, paint)

        y += 18

        // Warning Footer Box
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(245, 245, 245)
        canvas.drawRect(margin + 6, y, pageWidth - margin - 6, 842f - margin - 6, paint)

        paint.color = Color.rgb(80, 80, 80)
        paint.textSize = 5.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val footerNotice = "IMPORTANTE: PARA TODO TIPO DE ATENCIÓN, EL CLIENTE DEBE PRESENTAR EL MANUAL DE GARANTÍA, REALIZAR TODOS LOS MANTENIMIENTOS EN EL TIEMPO Y KILOMETRAJE REQUERIDOS Y MANTENER EL VEHÍCULO EN BUENAS CONDICIONES, SIN INSTALARSE ACCESORIOS NO HOMOLOGADOS POR LA MARCA. DOCUMENTO VÁLIDO COMO CONSTANCIA OFICIAL STA."
        drawMultilineText(canvas, footerNotice, margin + 10, y + 6, contentWidth - 16, 2)
    }

    private fun drawCheckbox(canvas: Canvas, x: Float, y: Float, isChecked: Boolean) {
        val paint = Paint().apply { isAntiAlias = true }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        paint.color = Color.rgb(80, 80, 80)
        canvas.drawRect(x, y, x + 7.5f, y + 7.5f, paint)

        if (isChecked) {
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(20, 50, 130)
            paint.textSize = 7f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("✓", x + 1.2f, y + 6.2f, paint)
        }
    }

    private fun drawFuelGauge(canvas: Canvas, x: Float, y: Float, width: Float, height: Float, level: Float) {
        val paint = Paint().apply { isAntiAlias = true }
        // Draw fuel arc
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = Color.rgb(180, 180, 180)
        val arcRect = RectF(x + 5, y + 5, x + width - 5, y + height * 1.5f)
        canvas.drawArc(arcRect, 180f, 180f, false, paint)

        // Draw tick marks E, 1/2, F
        paint.style = Paint.Style.FILL
        paint.textSize = 6.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(200, 30, 30) // Red for Empty
        canvas.drawText("E", x + 4, y + 25, paint)

        paint.color = Color.rgb(60, 60, 60)
        canvas.drawText("1/2", x + (width / 2) - 4, y + 6, paint)

        paint.color = Color.rgb(20, 120, 40) // Green for Full
        canvas.drawText("F", x + width - 8, y + 25, paint)

        // Needle
        val clampedLevel = level.coerceIn(0f, 1f)
        val angleDeg = 180f + (clampedLevel * 180f)
        val angleRad = Math.toRadians(angleDeg.toDouble())
        val cx = x + (width / 2)
        val cy = y + (height * 0.75f)
        val needleLength = width * 0.35f
        val nx = cx + (needleLength * cos(angleRad)).toFloat()
        val ny = cy + (needleLength * sin(angleRad)).toFloat()

        paint.color = Color.rgb(220, 30, 30)
        paint.strokeWidth = 1.5f
        paint.style = Paint.Style.STROKE
        canvas.drawLine(cx, cy, nx, ny, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy, 2.5f, paint)
    }

    private fun drawCenteredSignatureDate(
        canvas: Canvas,
        centerX: Float,
        boxTopY: Float,
        boxHeight: Float,
        label: String,
        dateText: String,
        paint: Paint
    ) {
        val previousAlign = paint.textAlign
        val verticalCenterY = boxTopY + (boxHeight / 2f)

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(40, 40, 40)
        paint.textSize = 7f
        paint.textAlign = Paint.Align.CENTER

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(label, centerX, verticalCenterY - 3f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(dateText, centerX, verticalCenterY + 9f, paint)

        paint.textAlign = previousAlign
    }

    private fun drawSignatureBox(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        title: String,
        signatureBase64: String?,
        name: String,
        dni: String
    ) {
        val paint = Paint().apply { isAntiAlias = true }

        // Box border
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(200, 205, 215)
        paint.strokeWidth = 0.6f
        canvas.drawRect(x, y, x + width, y + height, paint)

        // Subtle background fill
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(252, 253, 255)
        canvas.drawRect(x + 0.6f, y + 0.6f, x + width - 0.6f, y + height - 0.6f, paint)

        val centerX = x + (width / 2f)
        val detailsY = y + height - 2.5f
        val titleBaselineY = y + height - 9f
        val lineY = titleBaselineY - 5.5f

        // Draw signature baseline separator line
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(180, 185, 195)
        paint.strokeWidth = 0.6f
        canvas.drawLine(x + 8f, lineY, x + width - 8f, lineY, paint)

        // Draw signature bitmap trimmed and scaled completely inside the upper signature zone
        val rawBitmap = SignatureUtils.base64ToBitmap(signatureBase64)
        val bitmap = rawBitmap?.let { SignatureUtils.trimTransparentBorders(it) }
        if (bitmap != null) {
            val sigZoneHeight = (lineY - y).coerceAtLeast(10f)
            val fit = SignatureUtils.calculateFitRect(
                contentWidth = bitmap.width.toFloat(),
                contentHeight = bitmap.height.toFloat(),
                boxLeft = x,
                boxTop = y,
                boxWidth = width,
                boxHeight = sigZoneHeight,
                paddingX = 6f,
                paddingY = 2f
            )
            val destRect = RectF(fit.left, fit.top, fit.right, fit.bottom)
            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.save()
            canvas.clipRect(x + 1.5f, y + 1f, x + width - 1.5f, lineY - 0.5f)
            canvas.drawBitmap(bitmap, null, destRect, bitmapPaint)
            canvas.restore()
        } else {
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(150, 150, 160)
            paint.textSize = 5.5f
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            val fallbackLabel = if (signatureBase64.isNullOrBlank()) "[ Pendiente de Firma ]" else "[ Firma Registrada ]"
            canvas.drawText(fallbackLabel, centerX, y + (lineY - y) / 2f + 2f, paint)
        }

        // Title centered above the bottom details
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(20, 30, 60)
        paint.textSize = 5.2f
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, centerX, titleBaselineY, paint)

        // Signer name and DNI centered at the bottom
        paint.textSize = 4.8f
        paint.color = Color.rgb(70, 75, 85)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val details = if (name.isNotBlank()) {
            if (dni.isNotBlank()) "${name.take(24)} | DNI: $dni" else name.take(28)
        } else if (dni.isNotBlank()) {
            "DNI: $dni"
        } else {
            ""
        }
        if (details.isNotBlank()) {
            canvas.drawText(details, centerX, detailsY, paint)
        }

        // Reset alignment to default
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawSparePartsSummary(canvas: Canvas, json: String, x: Float, y: Float, width: Float) {
        val paint = Paint().apply { isAntiAlias = true }
        paint.textSize = 5.8f
        paint.color = Color.rgb(40, 40, 40)

        try {
            val array = JSONArray(json)
            if (array.length() == 0) {
                paint.color = Color.rgb(130, 130, 130)
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                canvas.drawText("Sin repuestos adicionales registrados.", x, y, paint)
                return
            }

            var currentY = y
            val maxItems = minOf(array.length(), 5)
            for (i in 0 until maxItems) {
                val obj = array.getJSONObject(i)
                val code = obj.optString("code", "").trim()
                val desc = obj.optString("description", "").trim()
                val qty = obj.optInt("quantity", 1)

                // Bold item prefix and code tag
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = Color.rgb(20, 50, 130)
                val qtyPrefix = "(${qty}x) "
                canvas.drawText(qtyPrefix, x, currentY, paint)
                val prefixWidth = paint.measureText(qtyPrefix)

                val codeTag = if (code.isNotBlank()) "[$code] " else ""
                if (codeTag.isNotBlank()) {
                    paint.color = Color.rgb(180, 40, 40)
                    canvas.drawText(codeTag, x + prefixWidth, currentY, paint)
                }
                val codeWidth = if (codeTag.isNotBlank()) paint.measureText(codeTag) else 0f

                // Description
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = Color.rgb(50, 50, 50)
                val availableWidth = width - (prefixWidth + codeWidth) - 4f
                var truncatedDesc = desc
                while (truncatedDesc.isNotEmpty() && paint.measureText(truncatedDesc) > availableWidth) {
                    truncatedDesc = truncatedDesc.dropLast(1)
                }
                if (truncatedDesc.length < desc.length && truncatedDesc.length > 3) {
                    truncatedDesc = truncatedDesc.dropLast(3) + "..."
                }

                canvas.drawText(truncatedDesc, x + prefixWidth + codeWidth, currentY, paint)
                currentY += 9f
            }
            if (array.length() > 5) {
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                paint.color = Color.rgb(100, 100, 100)
                canvas.drawText("+ ${array.length() - 5} repuestos adicionales...", x, currentY, paint)
            }
        } catch (e: Exception) {
            paint.color = Color.rgb(130, 130, 130)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            canvas.drawText("Sin repuestos adicionales registrados.", x, y, paint)
        }
    }

    private fun drawMultilineText(canvas: Canvas, text: String, x: Float, y: Float, maxWidth: Float, maxLines: Int) {
        if (text.isBlank()) return
        val paint = Paint().apply {
            isAntiAlias = true
            textSize = 6.5f
            color = Color.rgb(50, 50, 50)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val words = text.split(" ")
        var line = ""
        var currentY = y
        var lineCount = 0

        for (word in words) {
            val testLine = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(testLine) < maxWidth) {
                line = testLine
            } else {
                canvas.drawText(line, x, currentY, paint)
                currentY += 8.5f
                lineCount++
                if (lineCount >= maxLines) return
                line = word
            }
        }
        if (line.isNotEmpty() && lineCount < maxLines) {
            canvas.drawText(line, x, currentY, paint)
        }
    }

    private fun drawSingleLineEllipsized(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: Paint
    ) {
        if (text.isBlank()) return
        if (paint.measureText(text) <= maxWidth) {
            canvas.drawText(text, x, y, paint)
            return
        }
        var truncated = text
        while (truncated.isNotEmpty() && paint.measureText("$truncated...") > maxWidth) {
            truncated = truncated.dropLast(1)
        }
        val finalStr = if (truncated.isEmpty()) "" else "$truncated..."
        canvas.drawText(finalStr, x, y, paint)
    }

    /**
     * Generates a tailored official brand logo/badge on the PDF according to the registered vehicle's brand.
     */
    private fun drawBrandLogo(canvas: Canvas, x: Float, y: Float, width: Float, height: Float, rawBrand: String) {
        val brand = rawBrand.trim()
        val brandLower = brand.lowercase()
        val paint = Paint().apply { isAntiAlias = true }

        when {
            brandLower.contains("hero") -> {
                // Hero Official Logo Badge: Hero Red with bold white "Hero" typography and genuine styling
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(225, 25, 40) // Hero Racing Red
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                // White accent bar
                paint.color = Color.WHITE
                canvas.drawRect(x + 5, y + 4, x + 7.5f, y + height - 4, paint)

                paint.textSize = 14f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("Hero", x + 14, y + 18.5f, paint)

                paint.textSize = 5.5f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                canvas.drawText("GENUINE", x + width - 36, y + 17.5f, paint)
            }
            brandLower.contains("lifan") -> {
                // Lifan Official Logo Badge: Deep Royal Blue with bold italic "LIFAN"
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(0, 56, 130) // Lifan Royal Blue
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                // Inner styling frame
                paint.style = Paint.Style.STROKE
                paint.color = Color.WHITE
                paint.strokeWidth = 0.8f
                canvas.drawRoundRect(RectF(x + 2, y + 2, x + width - 2, y + height - 2), 3f, 3f, paint)

                paint.style = Paint.Style.FILL
                paint.textSize = 13.5f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                canvas.drawText("LIFAN", x + 12, y + 18.5f, paint)

                paint.textSize = 6f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = Color.rgb(255, 204, 0) // Gold accent
                canvas.drawText("MOTORS", x + width - 36, y + 17.5f, paint)
            }
            brandLower.contains("honda") -> {
                // Honda Official Logo Badge: Honda Red with bold white "HONDA"
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(204, 0, 0) // Honda Red
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.color = Color.WHITE
                paint.textSize = 14f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("HONDA", x + 14, y + 18.5f, paint)

                // Wing underline
                paint.strokeWidth = 1.2f
                paint.style = Paint.Style.STROKE
                canvas.drawLine(x + 14, y + 21, x + width - 14, y + 21, paint)
            }
            brandLower.contains("yamaha") -> {
                // Yamaha Official Logo Badge: Racing Blue with white "YAMAHA"
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(0, 45, 114) // Yamaha Racing Blue
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.color = Color.WHITE
                paint.textSize = 13f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("YAMAHA", x + 10, y + 18.5f, paint)

                // Emblem accent
                paint.color = Color.rgb(220, 30, 30)
                canvas.drawCircle(x + width - 15, y + (height / 2), 6.5f, paint)
                paint.color = Color.WHITE
                paint.textSize = 6.5f
                canvas.drawText("Y", x + width - 18, y + (height / 2) + 2.5f, paint)
            }
            brandLower.contains("bajaj") -> {
                // Bajaj Official Logo Badge: Bajaj Blue with white typography
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(0, 90, 156) // Bajaj Blue
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.color = Color.WHITE
                paint.textSize = 14f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("BAJAJ", x + 16, y + 18.5f, paint)
            }
            brandLower.contains("ktm") -> {
                // KTM Racing Logo Badge: KTM Orange with bold black "KTM"
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(255, 102, 0) // KTM Orange
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.color = Color.BLACK
                paint.textSize = 15f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                canvas.drawText("KTM", x + 16, y + 19.5f, paint)
            }
            brandLower.contains("suzuki") -> {
                // Suzuki Logo Badge
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(227, 6, 19)
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.color = Color.WHITE
                paint.textSize = 13f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("SUZUKI", x + 12, y + 18.5f, paint)
            }
            brandLower.contains("kawasaki") -> {
                // Kawasaki Logo Badge
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(102, 204, 0) // Lime Green
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.color = Color.BLACK
                paint.textSize = 12f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("Kawasaki", x + 10, y + 18.5f, paint)
            }
            brandLower.contains("wanxin") -> {
                // Wanxin Logo Badge
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(180, 20, 20)
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.color = Color.WHITE
                paint.textSize = 13f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("WANXIN", x + 12, y + 18.5f, paint)
            }
            brandLower.contains("ronco") -> {
                // Ronco Logo Badge
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(20, 80, 160)
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.color = Color.WHITE
                paint.textSize = 13.5f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("RONCO", x + 14, y + 18.5f, paint)
            }
            brandLower.contains("italika") -> {
                // Italika Logo Badge
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(30, 30, 30)
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.color = Color.rgb(255, 204, 0)
                paint.textSize = 13.5f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                canvas.drawText("ITALIKA", x + 12, y + 18.5f, paint)
            }
            else -> {
                // Any other brand registered by the user
                val displayName = if (brand.isNotBlank()) brand.uppercase() else "STA"
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(30, 58, 138) // Automotive Deep Navy
                val rect = RectF(x, y, x + width, y + height)
                canvas.drawRoundRect(rect, 4f, 4f, paint)

                paint.style = Paint.Style.STROKE
                paint.color = Color.WHITE
                paint.strokeWidth = 0.8f
                canvas.drawRoundRect(RectF(x + 2, y + 2, x + width - 2, y + height - 2), 3f, 3f, paint)

                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                paint.textSize = if (displayName.length > 9) 10.5f else 13f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(displayName.take(12), x + 10, y + 18.5f, paint)
            }
        }
    }
}
