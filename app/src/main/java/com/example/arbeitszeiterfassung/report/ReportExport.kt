package com.example.arbeitszeiterfassung.report

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File

/** Schreibt Monatsreports als PDF/CSV in den Cache und teilt sie. */
object ReportExport {

    private fun berichtOrdner(context: Context): File =
        File(context.cacheDir, "berichte").apply { mkdirs() }

    fun pdf(context: Context, report: MonatsReport): File {
        val datei = File(berichtOrdner(context), "Arbeitszeitnachweis_${report.monat}.pdf")
        PdfZeichner(report).schreiben(datei)
        return datei
    }

    fun csv(context: Context, report: MonatsReport): File {
        val datei = File(berichtOrdner(context), "Arbeitszeitnachweis_${report.monat}.csv")
        // BOM, damit Excel Umlaute korrekt erkennt
        datei.writeText("﻿" + MonatsReportBauer.csv(report), Charsets.UTF_8)
        return datei
    }

    fun teilen(context: Context, datei: File, mimeType: String, betreff: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", datei)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, betreff)
            clipData = ClipData.newRawUri(datei.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Monatsreport teilen"))
    }
}

/** Zeichnet den Report auf A4-Seiten (595 x 842 pt). */
private class PdfZeichner(private val report: MonatsReport) {
    private val breite = 595
    private val hoehe = 842
    private val rand = 40f
    private val zeilenHoehe = 15f
    private val nutzbreite = breite - 2 * rand

    private data class Spalte(val titel: String, val anteil: Float, val rechts: Boolean)

    private val spalten = listOf(
        Spalte("Datum", 42f, false),
        Spalte("Tag", 26f, false),
        Spalte("Art", 62f, false),
        Spalte("Beginn", 40f, true),
        Spalte("Ende", 40f, true),
        Spalte("Pause", 40f, true),
        Spalte("Stunden", 48f, true),
        Spalte("Saldo", 46f, true),
        Spalte("Notiz", 0f, false), // Rest
    )
    private val spaltenBreiten: List<Float> = spalten.map { s ->
        if (s.anteil > 0f) s.anteil else nutzbreite - spalten.sumOf { it.anteil.toDouble() }.toFloat()
    }

    private val fett: Typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    private val titelFarbe = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 15f; typeface = fett; color = 0xFF222222.toInt() }
    private val untertitelFarbe = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8.5f; color = 0xFF666666.toInt() }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8.5f; color = 0xFF222222.toInt() }
    private val textFett = Paint(text).apply { typeface = fett }
    private val fussText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 7.5f; color = 0xFF888888.toInt() }
    private val kopfFlaeche = Paint().apply { color = 0xFFF5E6C8.toInt(); style = Paint.Style.FILL }
    private val wochenendFlaeche = Paint().apply { color = 0xFFF3F0EE.toInt(); style = Paint.Style.FILL }
    private val linie = Paint().apply { color = 0xFFCCCCCC.toInt(); strokeWidth = 0.5f }

    private val dokument = PdfDocument()
    private var seite: PdfDocument.Page? = null
    private var seitenNummer = 0
    private var y = 0f

    private val canvas: Canvas get() = seite!!.canvas

    fun schreiben(ziel: File) {
        try {
            neueSeite(mitTitel = true)
            tabellenKopf()
            report.zeilen.forEach { zeile ->
                if (y + zeilenHoehe > hoehe - rand - 20f) {
                    neueSeite(mitTitel = false)
                    tabellenKopf()
                }
                tabellenZeile(zeile)
            }
            summen()
            seiteAbschliessen()
            ziel.outputStream().use { dokument.writeTo(it) }
        } finally {
            dokument.close()
        }
    }

    private fun neueSeite(mitTitel: Boolean) {
        seiteAbschliessen()
        seitenNummer++
        seite = dokument.startPage(PdfDocument.PageInfo.Builder(breite, hoehe, seitenNummer).create())
        y = rand
        if (mitTitel) {
            y += 15f
            canvas.drawText(kuerzen(report.titel, titelFarbe, nutzbreite), rand, y, titelFarbe)
            y += 14f
            canvas.drawText(kuerzen(report.untertitel, untertitelFarbe, nutzbreite), rand, y, untertitelFarbe)
            y += 16f
        }
    }

    private fun seiteAbschliessen() {
        val aktuell = seite ?: return
        val fuss = "${report.fusszeile}   ·   Seite $seitenNummer"
        aktuell.canvas.drawText(fuss, rand, hoehe - rand + 10f, fussText)
        dokument.finishPage(aktuell)
        seite = null
    }

    private fun tabellenKopf() {
        canvas.drawRect(rand, y, rand + nutzbreite, y + zeilenHoehe, kopfFlaeche)
        zelleZeichnen(spalten.map { it.titel }, textFett)
        y += zeilenHoehe
    }

    private fun tabellenZeile(z: ReportZeile) {
        if (z.wochenende) canvas.drawRect(rand, y, rand + nutzbreite, y + zeilenHoehe, wochenendFlaeche)
        zelleZeichnen(listOf(z.datum, z.wochentag, z.art, z.beginn, z.ende, z.pause, z.stunden, z.tagessaldo, z.notiz), text)
        y += zeilenHoehe
        canvas.drawLine(rand, y, rand + nutzbreite, y, linie)
    }

    private fun zelleZeichnen(werte: List<String>, paint: Paint) {
        var x = rand
        val grundlinie = y + zeilenHoehe - 4.5f
        werte.forEachIndexed { i, wert ->
            val b = spaltenBreiten[i]
            val inhalt = kuerzen(wert, paint, b - 6f)
            val tx = if (spalten[i].rechts) x + b - 3f - paint.measureText(inhalt) else x + 3f
            canvas.drawText(inhalt, tx, grundlinie, paint)
            x += b
        }
    }

    private fun summen() {
        val benoetigt = 12f + report.summen.size * 14f
        if (y + benoetigt > hoehe - rand - 20f) neueSeite(mitTitel = false)
        y += 18f
        val labelX = rand + nutzbreite - 220f
        val wertRechts = rand + nutzbreite - 3f
        report.summen.forEach { (label, wert) ->
            val paint = if (label == "Saldo") textFett else text
            canvas.drawText(label, labelX, y, paint)
            canvas.drawText(wert, wertRechts - paint.measureText(wert), y, paint)
            y += 14f
        }
    }

    private fun kuerzen(s: String, paint: Paint, maxBreite: Float): String {
        if (paint.measureText(s) <= maxBreite) return s
        val n = paint.breakText(s, true, maxBreite - paint.measureText("…"), null)
        return s.take(n.coerceAtLeast(0)) + "…"
    }
}
