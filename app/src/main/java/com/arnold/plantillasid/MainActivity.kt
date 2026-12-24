package com.arnold.plantillasid

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class MainActivity : Activity() {

    companion object {
        const val RC_FOTOS = 1
        const val RC_VIDEO = 2
        const val RC_BACKUP_OUT = 3
        const val RC_BACKUP_IN = 4
        val BG = Color.parseColor("#0E0F13")
        val CARD = Color.parseColor("#1A1C23")
        val CARD2 = Color.parseColor("#252833")
        val TXT = Color.parseColor("#E8EAED")
        val SUB = Color.parseColor("#9AA0A6")
        val ACC = Color.parseColor("#8AB4F8")
        val OK = Color.parseColor("#81C995")
        val BAD = Color.parseColor("#F28B82")
    }

    private lateinit var data: AppData
    private lateinit var content: FrameLayout
    private lateinit var tabBar: LinearLayout
    private var tab = 0
    private var enVideo = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        data = Store.load(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(BG) }
        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        tabBar = LinearLayout(this).apply { setBackgroundColor(CARD) }
        root.addView(tabBar, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
        showTab(0)
    }

    override fun onPause() { super.onPause(); save() }

    override fun onDestroy() {
        cerrarVideo()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (enVideo) { cerrarVideo(); showTab(0) } else if (tab != 0) showTab(0) else super.onBackPressed()
    }

    private fun save() = try { Store.save(this, data) } catch (e: Exception) { }

    // ---------- utilidades de interfaz ----------
    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun tv(text: String, size: Float = 15f, color: Int = TXT, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(3), 0, dp(3))
    }

    private fun bg(color: Int, radius: Int = 12, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        if (stroke != 0) setStroke(dp(1), stroke)
    }

    private fun btn(text: String, primary: Boolean = false, onClick: () -> Unit) = Button(this).apply {
        this.text = text; isAllCaps = false; textSize = 14f
        setTextColor(if (primary) BG else TXT)
        background = bg(if (primary) ACC else CARD2, 10)
        setPadding(dp(10), dp(8), dp(10), dp(8))
        minHeight = dp(44); minimumHeight = dp(44)
        setOnClickListener { onClick() }
    }

    private fun lp(w: Int = -1, h: Int = -2, weight: Float = 0f, m: Int = 4) =
        LinearLayout.LayoutParams(w, h, weight).apply { setMargins(dp(m), dp(m), dp(m), dp(m)) }

    private fun row(vararg views: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        views.forEach { addView(it, lp(0, -2, 1f)) }
    }

    private fun vbox() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun card(): LinearLayout = vbox().apply {
        background = bg(CARD, 14); setPadding(dp(14), dp(12), dp(14), dp(12))
    }

    private fun page(): LinearLayout {
        content.removeAllViews()
        val sv = ScrollView(this)
        val box = vbox().apply { setPadding(dp(12), dp(12), dp(12), dp(24)) }
        sv.addView(box)
        content.addView(sv)
        return box
    }

    private fun LinearLayout.add(v: View, m: Int = 4): View { addView(v, lp(m = m)); return v }

    private fun copiar(t: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("prompt", t))
    }

    private fun async(work: () -> Unit) = Thread { try { work() } catch (e: Throwable) { runOnUiThread { toast("Error: " + (e.message ?: e.javaClass.simpleName)) } } }.start()

    private fun fecha() = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    // ---------- pestañas ----------
    private val tabs = listOf("👤\nPersonas", "▦\nPlantillas", "✎\nPrompts", "?\nGuía", "⛁\nRespaldo")

    private fun showTab(i: Int) {
        tab = i
        if (enVideo) cerrarVideo()
        tabBar.removeAllViews()
        tabs.forEachIndexed { j, t ->
            val b = TextView(this).apply {
                text = t; gravity = Gravity.CENTER; textSize = 12f
                setTextColor(if (j == i) ACC else SUB)
                if (j == i) typeface = Typeface.DEFAULT_BOLD
                setPadding(0, dp(8), 0, dp(8))
                setOnClickListener { showTab(j) }
            }
            tabBar.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }
        when (i) {
            0 -> showPersonas()
            1 -> showPlantillas()
            2 -> showPrompts()
            3 -> showGuia()
            else -> showRespaldo()
        }
    }

    // ---------- PERSONAS / FUENTES ----------
    private fun nuevaPersona(after: () -> Unit) {
        val et = EditText(this).apply { hint = "Nombre (ej.: Arnold)"; setTextColor(TXT); setHintTextColor(SUB) }
        AlertDialog.Builder(this).setTitle("Nueva persona").setView(et)
            .setPositiveButton("Crear") { _, _ ->
                val p = Persona(UUID.randomUUID().toString(), et.text.toString().trim().ifEmpty { "Persona ${data.personas.size + 1}" })
                data.personas.add(p); data.actual = p.id; save(); after()
            }.setNegativeButton("Cancelar", null).show()
    }

    private var modoSelRefs = false
    private val selRefIds = linkedSetOf<String>()

    private fun showPersonas() {
        val per = data.persona()
        if (per == null) {
            modoSelRefs = false; selRefIds.clear()
            val box = page()
            box.add(tv("Personas y referencias", 22f, bold = true))
            box.add(tv("Crea el perfil de una persona y agrega sus fotos o fotogramas de video. Todo queda en tu teléfono, sin internet.", 15f, SUB))
            box.add(btn("＋ Nueva persona", true) { nuevaPersona { showPersonas() } })
            return
        }
        // Limpia IDs seleccionados que ya no existan en esta persona
        val validIds = per.refs.map { it.id }.toSet()
        selRefIds.retainAll(validIds)
        if (per.refs.isEmpty()) { modoSelRefs = false; selRefIds.clear() }

        content.removeAllViews()
        val wrapper = vbox()
        val sv = ScrollView(this)
        val box = vbox().apply { setPadding(dp(12), dp(12), dp(12), dp(24)) }
        sv.addView(box)
        wrapper.addView(sv, LinearLayout.LayoutParams(-1, 0, 1f))

        box.add(tv("Personas y referencias", 22f, bold = true))
        val sp = Spinner(this)
        val nombres = data.personas.map { it.nombre }
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, nombres)
        sp.setSelection(data.personas.indexOf(per))
        sp.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val n = data.personas[pos]
                if (n.id != data.persona()?.id) { data.actual = n.id; modoSelRefs = false; selRefIds.clear(); save(); showPersonas() }
            }
            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
        }
        sp.background = bg(CARD2, 10)
        box.add(sp)
        box.add(row(btn("＋ Nueva") { nuevaPersona { showPersonas() } }, btn("✎ Renombrar / borrar") { editarPersona(per) }))
        box.add(row(btn("🖼 Agregar fotos", true) { pedirFotos() }, btn("🎬 Fotogramas de video", true) { pedirVideo() }))

        val ck = card()
        ck.add(tv("Ángulos sugeridos (de tus documentos)", 16f, bold = true), 0)
        ck.add(tv("Usa 4–6 fotos o fotogramas nítidos: sin desenfoque, sin texto encima y con los ojos abiertos. Toca cada imagen para ponerle su ángulo o mantén presionado para elegir varias.", 13f, SUB), 0)
        Angulos.checklist(per.refs.map { it.tag }).forEach { ck.add(tv((if (it.ok) "✓ " else "○ ") + it.texto, 14f, if (it.ok) OK else TXT), 0) }
        val faltan = Angulos.TODOS.filter { t -> t != Angulos.SIN && per.refs.none { it.tag == t } }
        if (faltan.isNotEmpty()) ck.add(tv("Te faltan: " + faltan.joinToString(", "), 13f, SUB), 0)
        box.add(ck)

        box.add(tv("Referencias (${per.refs.size})", 17f, bold = true))
        if (per.refs.isEmpty()) {
            box.add(tv("Aún no hay imágenes. Agrega fotos de la galería o saca fotogramas de un video.", 14f, SUB))
        } else {
            box.add(row(
                btn(if (modoSelRefs) "✕ Salir selección" else "☑ Seleccionar varias", modoSelRefs) {
                    modoSelRefs = !modoSelRefs
                    if (!modoSelRefs) selRefIds.clear()
                    showPersonas()
                },
                btn("⇅ Por nitidez") { per.refs.sortByDescending { it.score }; save(); showPersonas() }
            ))
        }

        // Barra inferior fija para modo selección múltiple en Personas
        val refBar = vbox().apply {
            setBackgroundColor(CARD)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            visibility = if (modoSelRefs) View.VISIBLE else View.GONE
        }
        val refBarStatus = tv("", 13f, ACC, true)
        val btnRefAll = btn("✓ Todas") {}
        val btnRefPlant = btn("▦ A Plantillas", true) {}
        val btnRefDel = btn("🗑 Borrar") {}
        refBar.addView(refBarStatus, lp(m = 2))
        refBar.addView(row(btnRefAll, btnRefPlant, btnRefDel), lp(m = 0))

        // Grilla de referencias con actualización en el sitio (sin perder scroll)
        class RefHolder(val cell: LinearLayout, val iv: ImageView, val badge: TextView, val label: TextView)
        val refHolders = HashMap<String, RefHolder>()

        fun refreshRefVisuals() {
            val orderList = selRefIds.toList()
            val anySelected = orderList.isNotEmpty()
            per.refs.forEach { r ->
                val h = refHolders[r.id] ?: return@forEach
                val idx = orderList.indexOf(r.id)
                val isSel = idx >= 0
                h.cell.background = bg(CARD, 10, if (isSel) ACC else 0)
                h.iv.alpha = if (!modoSelRefs || !anySelected || isSel) 1f else 0.72f
                if (isSel) {
                    h.badge.text = "✓ #${idx + 1}"
                    h.badge.visibility = View.VISIBLE
                } else {
                    h.badge.visibility = View.GONE
                }
                h.label.setTextColor(if (isSel) ACC else SUB)
            }
            refBar.visibility = if (modoSelRefs) View.VISIBLE else View.GONE
            val n = selRefIds.size
            refBarStatus.text = if (n == 0) "Toca las referencias para elegirlas" else "$n referencia(s) elegida(s)"
            btnRefAll.text = if (n == per.refs.size) "✕ Ninguna" else "✓ Todas"
            btnRefPlant.text = "▦ A Plantillas ($n)"
            btnRefDel.text = "🗑 Borrar ($n)"
        }

        btnRefAll.setOnClickListener {
            if (selRefIds.size == per.refs.size) selRefIds.clear() else per.refs.forEach { selRefIds.add(it.id) }
            refreshRefVisuals()
        }
        btnRefPlant.setOnClickListener {
            val elegidas = per.refs.filter { it.id in selRefIds }
            if (elegidas.isEmpty()) { toast("Elige al menos una referencia"); return@setOnClickListener }
            val spec = Layouts.byId(data.layoutActual)
            val states = data.panels(per.id, spec)
            val asg = AutoFill.asignar(spec.panels, elegidas.map { RefInfo(it.id, it.tag, it.score) })
            asg.forEachIndexed { i, id -> states[i].refId = id; states[i].zoom = 1.0; states[i].panX = 0.0; states[i].panY = 0.0 }
            modoSelRefs = false; selRefIds.clear(); save()
            toast("Plantilla cargada con ${elegidas.size} referencia(s)")
            showTab(1)
        }
        btnRefDel.setOnClickListener {
            val elegidas = per.refs.filter { it.id in selRefIds }
            if (elegidas.isEmpty()) { toast("Elige al menos una referencia"); return@setOnClickListener }
            AlertDialog.Builder(this).setTitle("¿Borrar ${elegidas.size} referencia(s)?")
                .setMessage("Se borrarán de la app. Las copias guardadas en tu Galería no se tocan.")
                .setPositiveButton("Borrar") { _, _ ->
                    elegidas.forEach { Store.refFile(this, it).delete(); per.refs.remove(it) }
                    selRefIds.clear()
                    if (per.refs.isEmpty()) modoSelRefs = false
                    save(); showPersonas()
                }.setNegativeButton("Cancelar", null).show()
        }

        var curRow: LinearLayout? = null
        per.refs.forEachIndexed { i, r ->
            if (i % 3 == 0) { curRow = LinearLayout(this); box.addView(curRow, lp(m = 0)) }
            val cell = vbox().apply { background = bg(CARD, 10); setPadding(dp(4), dp(4), dp(4), dp(4)) }
            val frame = FrameLayout(this)
            val iv = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(Color.WHITE) }
            frame.addView(iv, FrameLayout.LayoutParams(-1, dp(120)))
            val badge = TextView(this).apply {
                textSize = 11f; setTextColor(BG); typeface = Typeface.DEFAULT_BOLD
                background = bg(ACC, 8); setPadding(dp(6), dp(2), dp(6), dp(2))
                visibility = View.GONE
            }
            frame.addView(badge, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
            cell.addView(frame, LinearLayout.LayoutParams(-1, dp(120)))
            val label = tv("${r.tag}\n${Sharpness.etiqueta(r.score)} · ${r.score.roundToInt()}", 11f, SUB).apply { maxLines = 3 }
            cell.addView(label)
            refHolders[r.id] = RefHolder(cell, iv, badge, label)
            cell.setOnClickListener {
                if (modoSelRefs) {
                    if (r.id in selRefIds) selRefIds.remove(r.id) else selRefIds.add(r.id)
                    refreshRefVisuals()
                } else {
                    refMenu(per, r)
                }
            }
            cell.setOnLongClickListener {
                if (!modoSelRefs) {
                    modoSelRefs = true
                    selRefIds.add(r.id)
                    refreshRefVisuals()
                } else {
                    elegirAngulo(r.tag) {
                        r.tag = it; save()
                        label.text = "${r.tag}\n${Sharpness.etiqueta(r.score)} · ${r.score.roundToInt()}"
                    }
                }
                true
            }
            curRow!!.addView(cell, lp(0, -2, 1f, 3))
            val f = Store.refFile(this, r)
            async { val b = Img.thumb(f, 280); runOnUiThread { if (b != null) iv.setImageBitmap(b) } }
        }
        val rest = per.refs.size % 3
        if (rest != 0) repeat(3 - rest) { curRow!!.addView(View(this), lp(0, 1, 1f, 3)) }
        refreshRefVisuals()

        if (per.refs.isNotEmpty()) {
            box.add(row(btn("▦ Hoja de contacto", true) { exportarContacto(per) },
                btn("📤 Compartir + prompt") { compartirRefs(per, promptTexto("face")) }))
        }

        wrapper.addView(refBar, LinearLayout.LayoutParams(-1, -2))
        content.addView(wrapper)
    }

    private fun grid(box: LinearLayout, items: List<Triple<File, String, () -> Unit>>, cols: Int = 3, selected: (Int) -> Boolean = { false }, long: ((Int) -> Unit)? = null) {
        var r: LinearLayout? = null
        items.forEachIndexed { i, (f, label, click) ->
            if (i % cols == 0) { r = LinearLayout(this); box.addView(r, lp(m = 0)) }
            val cell = vbox().apply {
                background = bg(CARD, 10, if (selected(i)) ACC else 0)
                setPadding(dp(4), dp(4), dp(4), dp(4))
            }
            val iv = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(Color.WHITE) }
            cell.addView(iv, LinearLayout.LayoutParams(-1, dp(120)))
            cell.addView(tv(label, 11f, if (selected(i)) ACC else SUB).apply { maxLines = 3 })
            cell.setOnClickListener { click() }
            if (long != null) cell.setOnLongClickListener { long(i); true }
            r!!.addView(cell, lp(0, -2, 1f, 3))
            async { val b = Img.thumb(f, 280); runOnUiThread { if (b != null) iv.setImageBitmap(b) } }
        }
        val rest = items.size % cols
        if (rest != 0) repeat(cols - rest) { r!!.addView(View(this), lp(0, 1, 1f, 3)) }
    }

    private fun editarPersona(per: Persona) {
        val et = EditText(this).apply { setText(per.nombre); setTextColor(TXT) }
        AlertDialog.Builder(this).setTitle("Persona").setView(et)
            .setPositiveButton("Guardar nombre") { _, _ -> per.nombre = et.text.toString().trim().ifEmpty { per.nombre }; save(); showPersonas() }
            .setNeutralButton("Borrar persona") { _, _ ->
                AlertDialog.Builder(this).setTitle("¿Borrar a ${per.nombre}?")
                    .setMessage("Se borran sus referencias guardadas dentro de la app. Las imágenes ya guardadas en la galería no se tocan.")
                    .setPositiveButton("Borrar") { _, _ ->
                        per.refs.forEach { Store.refFile(this, it).delete() }
                        data.personas.remove(per); data.templates.keys.removeAll { it.startsWith(per.id + "|") }
                        data.actual = data.personas.firstOrNull()?.id; save(); showPersonas()
                    }.setNegativeButton("Cancelar", null).show()
            }.setNegativeButton("Cancelar", null).show()
    }

    private fun elegirAngulo(actual: String, done: (String) -> Unit) {
        val items = Angulos.TODOS.toTypedArray()
        AlertDialog.Builder(this).setTitle("¿Qué ángulo muestra?")
            .setSingleChoiceItems(items, max(0, items.indexOf(actual))) { d, w -> done(items[w]); d.dismiss() }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun refMenu(per: Persona, r: Ref) {
        val ops = arrayOf("Cambiar ángulo", "Ver grande", "Guardar en la galería", "Compartir", "Eliminar")
        AlertDialog.Builder(this).setTitle("${r.tag} · ${Sharpness.etiqueta(r.score)} (${r.score.roundToInt()})")
            .setItems(ops) { _, w ->
                when (w) {
                    0 -> elegirAngulo(r.tag) { r.tag = it; save(); showPersonas() }
                    1 -> verGrande(Store.refFile(this, r))
                    2 -> async {
                        val b = Img.decodeFile(Store.refFile(this, r), 4096)
                        val u = b?.let { Img.saveToGallery(this, it, Img.safeName(per.nombre) + "_" + fecha() + ".jpg", "Referencias/" + Img.safeName(per.nombre), false) }
                        runOnUiThread { toast(if (u != null) "Guardada en Imágenes/PlantillasIdentidad/Referencias" else "No se pudo guardar") }
                    }
                    3 -> compartirRefs(per, "", listOf(r))
                    4 -> { Store.refFile(this, r).delete(); per.refs.remove(r); save(); showPersonas() }
                }
            }.show()
    }

    private fun verGrande(f: File) {
        val iv = ImageView(this).apply { adjustViewBounds = true; setBackgroundColor(Color.WHITE) }
        async { val b = Img.decodeFile(f, 1600); runOnUiThread { iv.setImageBitmap(b) } }
        AlertDialog.Builder(this).setView(iv).setPositiveButton("Cerrar", null).show()
    }

    private fun pedirFotos() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        try { startActivityForResult(i, RC_FOTOS) } catch (e: ActivityNotFoundException) { toast("No encontré un selector de imágenes") }
    }

    private fun pedirVideo() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("video/*")
        try { startActivityForResult(i, RC_VIDEO) } catch (e: ActivityNotFoundException) { toast("No encontré un selector de videos") }
    }

    private fun agregarRef(per: Persona, b: Bitmap, origen: String, tag: String = Angulos.SIN, score: Double? = null): Ref {
        val id = UUID.randomUUID().toString()
        val r = Ref(id, "$id.jpg", tag, score ?: Img.score(b), origen)
        Img.saveJpeg(b, Store.refFile(this, r))
        per.refs.add(r)
        return r
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, res: Intent?) {
        super.onActivityResult(requestCode, resultCode, res)
        if (resultCode != RESULT_OK || res == null) return
        when (requestCode) {
            RC_FOTOS -> {
                val uris = mutableListOf<Uri>()
                res.clipData?.let { c -> for (i in 0 until c.itemCount) uris.add(c.getItemAt(i).uri) }
                res.data?.let { if (uris.isEmpty()) uris.add(it) }
                val per = data.persona() ?: return
                toast("Procesando ${uris.size} foto(s)…")
                async {
                    var n = 0
                    uris.forEach { u -> Img.loadUri(this, u)?.let { agregarRef(per, it, "foto"); n++ } }
                    runOnUiThread { save(); toast("Agregadas $n. Toca cada una para ponerle su ángulo."); if (tab == 0 && !enVideo) showPersonas() }
                }
            }
            RC_VIDEO -> res.data?.let { abrirVideo(it) }
            RC_BACKUP_OUT -> res.data?.let { u ->
                try {
                    contentResolver.openOutputStream(u, "wt")?.use { it.write(data.toJson().toString(1).toByteArray()) }
                    toast("Respaldo guardado")
                } catch (e: Exception) { toast("No se pudo guardar el respaldo") }
            }
            RC_BACKUP_IN -> res.data?.let { importar(it) }
        }
    }

    // ---------- VIDEO → FOTOGRAMAS ----------
    private class Cand(
        val id: String = UUID.randomUUID().toString(),
        val ms: Long,
        val file: File,
        val score: Double,
        var sel: Boolean = false,
        var tag: String = Angulos.SIN,
        var saved: Boolean = false
    )
    private class CandHolder(
        val cell: LinearLayout,
        val iv: ImageView,
        val badge: TextView,
        val label: TextView
    )
    private val mmrLock = Any()
    private var mmr: MediaMetadataRetriever? = null
    private var videoDur = 0L
    private val cands = mutableListOf<Cand>()
    private val selectedOrder = mutableListOf<String>()
    private val candHolders = HashMap<String, CandHolder>()
    @Volatile private var cancelar = false
    @Volatile private var ocupado = false
    @Volatile private var extrayendo = false

    private var intervaloMs = 1000L
    private var maxFrames = 60
    private var rangeStartMs = 0L
    private var rangeEndMs = 0L
    private var scrubMs = 0L
    private var ordenNitidez = false

    // Referencias vivas de la vista de video para actualizar sin reconstruir ni perder scroll
    private var candHeaderTv: TextView? = null
    private var candControlsBox: LinearLayout? = null
    private var candGridContainer: LinearLayout? = null
    private var btnOrdenCand: Button? = null
    private var bottomSelTv: TextView? = null
    private var btnSaveSel: Button? = null
    private var btnSaveAndTemplate: Button? = null
    private var videoBottomBar: LinearLayout? = null

    private fun abrirVideo(u: Uri) {
        cerrarVideo()
        try {
            val m = MediaMetadataRetriever()
            m.setDataSource(this, u)
            val dur = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            synchronized(mmrLock) {
                mmr = m
                videoDur = dur
            }
        } catch (e: Exception) { toast("No pude abrir ese video"); return }
        synchronized(cands) { cands.clear() }
        selectedOrder.clear()
        candHolders.clear()
        rangeStartMs = 0L
        rangeEndMs = videoDur
        scrubMs = 0L
        File(cacheDir, "frames").apply { deleteRecursively(); mkdirs() }
        enVideo = true
        showVideo()
    }

    private fun cerrarVideo() {
        cancelar = true
        enVideo = false
        extrayendo = false
        candHolders.clear()
        candHeaderTv = null; candControlsBox = null; candGridContainer = null
        btnOrdenCand = null; bottomSelTv = null; btnSaveSel = null; btnSaveAndTemplate = null; videoBottomBar = null
        synchronized(mmrLock) {
            try { mmr?.release() } catch (_: Exception) { }
            mmr = null
        }
    }

    private fun tiempo(ms: Long): String {
        val s = max(0L, ms) / 1000.0
        return String.format(Locale.US, "%d:%04.1f", (s / 60).toInt(), s % 60)
    }

    private fun frameAt(ms: Long, maxSide: Int, exacto: Boolean): Bitmap? {
        synchronized(mmrLock) {
            val m = mmr ?: return null
            val us = ms.coerceIn(0L, max(0L, videoDur)) * 1000L
            val opt = if (exacto) MediaMetadataRetriever.OPTION_CLOSEST else MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            var b = try { m.getScaledFrameAtTime(us, opt, maxSide, maxSide) } catch (_: Exception) { null }
            if (b == null && exacto) {
                b = try { m.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, maxSide, maxSide) } catch (_: Exception) { null }
            }
            if (b == null) {
                b = try { m.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) } catch (_: Exception) { null }
            }
            return b
        }
    }

    private fun agregarCand(ms: Long, b: Bitmap): Cand {
        val f = File(File(cacheDir, "frames"), "f_" + ms + "_" + UUID.randomUUID().toString().take(6) + ".jpg")
        Img.saveJpeg(b, f, 95)
        val sc = Img.score(b)
        val c = Cand(ms = ms, file = f, score = sc)
        synchronized(cands) { cands.add(c) }
        return c
    }

    private fun toggleCandSel(c: Cand) {
        c.sel = !c.sel
        if (c.sel) {
            if (c.id !in selectedOrder) selectedOrder.add(c.id)
        } else {
            selectedOrder.remove(c.id)
        }
        refreshCandVisuals()
    }

    private fun candLabelText(c: Cand, isTop: Boolean): String {
        val star = if (isTop) "★ " else ""
        val savedMark = if (c.saved) " (guardado)" else ""
        val ang = if (c.tag != Angulos.SIN) "\n" + c.tag else ""
        return star + tiempo(c.ms) + savedMark + "\n" + Sharpness.etiqueta(c.score) + " · " + c.score.roundToInt() + ang
    }

    private fun refreshCandVisuals() {
        val lista = synchronized(cands) { cands.toList() }
        val validIds = lista.map { it.id }.toSet()
        selectedOrder.retainAll(validIds)
        // Asegura que todo c.sel este en selectedOrder
        lista.forEach { c ->
            if (c.sel && c.id !in selectedOrder) selectedOrder.add(c.id)
            if (!c.sel) selectedOrder.remove(c.id)
        }
        val anySelected = selectedOrder.isNotEmpty()
        val topIds = Sharpness.mejores(lista.map { it.score }, 6).map { lista[it].id }.toSet()
        lista.forEach { c ->
            val h = candHolders[c.id] ?: return@forEach
            val idx = selectedOrder.indexOf(c.id)
            val isSel = idx >= 0
            h.cell.background = bg(CARD, 10, if (isSel) ACC else 0)
            h.iv.alpha = if (!anySelected || isSel) 1f else 0.72f
            if (isSel) {
                h.badge.text = "✓ #${idx + 1}"
                h.badge.visibility = View.VISIBLE
            } else {
                h.badge.visibility = View.GONE
            }
            h.label.text = candLabelText(c, c.id in topIds)
            h.label.setTextColor(if (isSel) ACC else SUB)
        }
        val n = selectedOrder.size
        bottomSelTv?.text = if (n == 0) "0 seleccionados · toca fotogramas para elegir varios" else "$n seleccionado(s)"
        btnSaveSel?.text = "💾 Guardar $n"
        btnSaveAndTemplate?.text = "▦ Guardar y armar plantilla"
        videoBottomBar?.visibility = if (lista.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun rebuildCandGrid() {
        val container = candGridContainer ?: return
        container.removeAllViews()
        candHolders.clear()
        val lista = synchronized(cands) { cands.toList() }
        val ordenada = if (ordenNitidez) lista.sortedByDescending { it.score } else lista.sortedBy { it.ms }
        val topIds = Sharpness.mejores(ordenada.map { it.score }, 6).map { ordenada[it].id }.toSet()
        candHeaderTv?.text = "Fotogramas (${lista.size}) · ★ = 6 más nítidas · toque = elegir · mantén = ángulo"
        candControlsBox?.visibility = if (lista.isNotEmpty()) View.VISIBLE else View.GONE
        btnOrdenCand?.text = if (ordenNitidez) "⇅ Ordenar por tiempo" else "⇅ Ordenar por nitidez"

        var curRow: LinearLayout? = null
        ordenada.forEachIndexed { i, c ->
            if (i % 3 == 0) { curRow = LinearLayout(this); container.addView(curRow, lp(m = 0)) }
            val cell = vbox().apply { background = bg(CARD, 10); setPadding(dp(4), dp(4), dp(4), dp(4)) }
            val frame = FrameLayout(this)
            val iv = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(Color.BLACK) }
            frame.addView(iv, FrameLayout.LayoutParams(-1, dp(115)))
            val badge = TextView(this).apply {
                textSize = 11f; setTextColor(BG); typeface = Typeface.DEFAULT_BOLD
                background = bg(ACC, 8); setPadding(dp(6), dp(2), dp(6), dp(2))
                visibility = View.GONE
            }
            frame.addView(badge, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
            cell.addView(frame, LinearLayout.LayoutParams(-1, dp(115)))
            val label = tv(candLabelText(c, c.id in topIds), 11f, SUB).apply { maxLines = 3 }
            cell.addView(label)
            candHolders[c.id] = CandHolder(cell, iv, badge, label)
            cell.setOnClickListener { toggleCandSel(c) }
            cell.setOnLongClickListener {
                elegirAngulo(c.tag) {
                    c.tag = it
                    if (!c.sel) {
                        c.sel = true
                        if (c.id !in selectedOrder) selectedOrder.add(c.id)
                    }
                    refreshCandVisuals()
                }
                true
            }
            curRow!!.addView(cell, lp(0, -2, 1f, 3))
            val f = c.file
            val cached = Img.cache.get(f.absolutePath + "@260")
            if (cached != null) {
                iv.setImageBitmap(cached)
            } else {
                async { val b = Img.thumb(f, 260); runOnUiThread { if (b != null) iv.setImageBitmap(b) } }
            }
        }
        val rest = ordenada.size % 3
        if (rest != 0) repeat(3 - rest) { curRow!!.addView(View(this), lp(0, 1, 1f, 3)) }
        refreshCandVisuals()
    }

    private fun showVideo() {
        val per = data.persona() ?: return
        content.removeAllViews()
        val wrapper = vbox()
        val sv = ScrollView(this)
        val box = vbox().apply { setPadding(dp(12), dp(12), dp(12), dp(24)) }
        sv.addView(box)
        wrapper.addView(sv, LinearLayout.LayoutParams(-1, 0, 1f))

        box.add(row(btn("← Volver") { cerrarVideo(); showTab(0) }, tv("Fotogramas del video", 18f, bold = true)))
        box.add(tv("Duración: ${Frames.formatMinSec(videoDur)} (${tiempo(videoDur)}) · Persona: ${per.nombre}", 13f, SUB))

        // ---------- TARJETA DE RANGO DE EXTRACCIÓN (min : seg) ----------
        val rCard = card()
        rCard.add(tv("Rango de extracción (min : seg)", 16f, bold = true), 0)

        fun numBox(initVal: String, hintTxt: String) = EditText(this).apply {
            setText(initVal); hint = hintTxt
            inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER; textSize = 15f
            setTextColor(TXT); setHintTextColor(SUB)
            background = bg(CARD2, 8)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            minHeight = dp(42)
        }

        val sMin = numBox(((rangeStartMs / 1000L) / 60L).toString(), "min")
        val sSec = numBox(((rangeStartMs / 1000L) % 60L).toString().padStart(2, '0'), "seg")
        val eMin = numBox(((rangeEndMs / 1000L) / 60L).toString(), "min")
        val eSec = numBox(((rangeEndMs / 1000L) % 60L).toString().padStart(2, '0'), "seg")
        val rangoSummary = tv("", 13f, OK, true)
        val intLbl = tv("", 14f)
        var updatingFields = false

        fun parseRangePair(): Pair<Long?, Long?> =
            Frames.parseMinSec(sMin.text.toString(), sSec.text.toString()) to
                Frames.parseMinSec(eMin.text.toString(), eSec.text.toString())

        fun updateSummary() {
            intLbl.text = "Intervalo: cada " + String.format(Locale.US, "%.1f", intervaloMs / 1000.0) + " s (límite máx. $maxFrames)"
            val (s, e) = parseRangePair()
            when {
                s == null || e == null -> {
                    rangoSummary.setTextColor(BAD)
                    rangoSummary.text = "⚠ Revisa minutos y segundos (seg entre 0 y 59)"
                }
                s > videoDur -> {
                    rangoSummary.setTextColor(BAD)
                    rangoSummary.text = "⚠ 'Desde' supera la duración del video (${Frames.formatMinSec(videoDur)})"
                }
                e <= s -> {
                    rangoSummary.setTextColor(BAD)
                    rangoSummary.text = "⚠ 'Hasta' debe ser mayor que 'Desde'"
                }
                else -> {
                    rangeStartMs = s.coerceIn(0L, videoDur)
                    rangeEndMs = e.coerceIn(0L, videoDur)
                    val est = Frames.tiemposRango(rangeStartMs, rangeEndMs, videoDur, intervaloMs, maxFrames).size
                    val extra = if (e > videoDur) " (ajustado al fin)" else ""
                    rangoSummary.setTextColor(OK)
                    rangoSummary.text = "Rango: ${Frames.formatMinSec(rangeStartMs)} → ${Frames.formatMinSec(rangeEndMs)} (${Frames.formatDuracion(rangeEndMs - rangeStartMs)}) · ~$est fotogramas cada ${String.format(Locale.US, "%.1f", intervaloMs / 1000.0)} s$extra"
                }
            }
        }

        fun syncInputsFromState() {
            updatingFields = true
            val st = rangeStartMs.coerceIn(0L, videoDur) / 1000L
            val en = rangeEndMs.coerceIn(0L, videoDur) / 1000L
            sMin.setText((st / 60L).toString())
            sSec.setText((st % 60L).toString().padStart(2, '0'))
            eMin.setText((en / 60L).toString())
            eSec.setText((en % 60L).toString().padStart(2, '0'))
            updatingFields = false
            updateSummary()
        }

        val tw = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { if (!updatingFields) updateSummary() }
        }
        listOf(sMin, sSec, eMin, eSec).forEach { it.addTextChangedListener(tw) }

        fun timeInputRow(title: String, minEt: EditText, secEt: EditText, onUseCurrent: () -> Unit): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                addView(tv(title, 14f, TXT, true), LinearLayout.LayoutParams(dp(56), -2))
                addView(minEt, LinearLayout.LayoutParams(dp(54), -2).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
                addView(tv(":", 16f, TXT, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(dp(14), -2))
                addView(secEt, LinearLayout.LayoutParams(dp(54), -2).apply { setMargins(dp(2), dp(2), dp(6), dp(2)) })
                addView(btn("Usar actual") { onUseCurrent() }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
            }
        }

        fun shiftStart(deltaMs: Long) {
            rangeStartMs = (rangeStartMs + deltaMs).coerceIn(0L, videoDur)
            syncInputsFromState()
        }
        fun shiftEnd(deltaMs: Long) {
            rangeEndMs = (rangeEndMs + deltaMs).coerceIn(0L, videoDur)
            syncInputsFromState()
        }

        rCard.add(timeInputRow("Desde:", sMin, sSec) { rangeStartMs = scrubMs.coerceIn(0L, videoDur); syncInputsFromState() }, 2)
        rCard.add(row(btn("−1m") { shiftStart(-60_000L) }, btn("−10s") { shiftStart(-10_000L) }, btn("+10s") { shiftStart(10_000L) }, btn("+1m") { shiftStart(60_000L) }), 2)
        rCard.add(timeInputRow("Hasta:", eMin, eSec) { rangeEndMs = scrubMs.coerceIn(0L, videoDur); syncInputsFromState() }, 2)
        rCard.add(row(btn("−1m") { shiftEnd(-60_000L) }, btn("−10s") { shiftEnd(-10_000L) }, btn("+10s") { shiftEnd(10_000L) }, btn("+1m") { shiftEnd(60_000L) }), 2)
        rCard.add(btn("↺ Todo el video (00:00 → ${Frames.formatMinSec(videoDur)})") {
            rangeStartMs = 0L; rangeEndMs = videoDur; syncInputsFromState()
        }, 2)
        rCard.add(rangoSummary, 4)

        rCard.add(intLbl, 0)
        // Intervalo 0.5 s a 15.0 s (pasos de 0.5 s => 0..29)
        val sb = SeekBar(this).apply { max = 29; progress = ((intervaloMs / 500L) - 1L).toInt().coerceIn(0, 29) }
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { intervaloMs = (p + 1) * 500L; updateSummary() }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        rCard.add(sb, 0)

        // Selector de límite máximo (30 / 60 / 80)
        val limRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        limRow.addView(tv("Máx.:", 13f, SUB), LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, 0, dp(6), 0) })
        val limBtns = mutableListOf<Pair<Int, Button>>()
        fun refreshLimBtns() {
            limBtns.forEach { (v, b) ->
                val active = v == maxFrames
                b.setTextColor(if (active) BG else TXT)
                b.background = bg(if (active) ACC else CARD2, 10)
            }
        }
        listOf(30, 60, 80).forEach { lim ->
            val b = btn("$lim fotos", lim == maxFrames) { maxFrames = lim; refreshLimBtns(); updateSummary() }
            limBtns.add(lim to b)
            limRow.addView(b, lp(0, -2, 1f, 3))
        }
        rCard.add(limRow, 2)

        val prog = tv("", 13f, ACC)
        rCard.add(prog, 0)
        rCard.add(row(
            btn("▶ Extraer rango", true) {
                val (s, e) = parseRangePair()
                if (s == null || e == null) { toast("Revisa los minutos y segundos (seg: 0–59)"); return@btn }
                if (s > videoDur) { toast("'Desde' supera la duración del video"); return@btn }
                if (e <= s) { toast("'Hasta' debe ser mayor que 'Desde'"); return@btn }
                rangeStartMs = s.coerceIn(0L, videoDur)
                rangeEndMs = e.coerceIn(0L, videoDur)
                iniciarExtraccionRango(rangeStartMs, rangeEndMs, prog)
            },
            btn("■ Detener") { cancelar = true }
        ), 2)
        rCard.add(btn("🗑 Limpiar lista de fotogramas") {
            if (extrayendo) { toast("Primero detén la extracción en curso"); return@btn }
            synchronized(cands) { cands.forEach { it.file.delete() }; cands.clear() }
            selectedOrder.clear()
            prog.text = ""
            rebuildCandGrid()
            toast("Lista limpia")
        }, 2)
        box.add(rCard)
        updateSummary()

        // ---------- TARJETA MANUAL ----------
        val mcard = card()
        mcard.add(tv("Manual (elige el momento exacto)", 16f, bold = true), 0)
        val iv = ImageView(this).apply { adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_CENTER; setBackgroundColor(Color.BLACK) }
        mcard.addView(iv, LinearLayout.LayoutParams(-1, dp(210)))
        val tl = tv("${Frames.formatMinSec(scrubMs)} (${tiempo(scrubMs)})", 13f, SUB)
        mcard.add(tl, 0)
        val scrub = SeekBar(this).apply { max = max(1, (videoDur / 100).toInt()); progress = (scrubMs / 100).toInt() }
        fun preview(exacto: Boolean) {
            if (ocupado && !exacto) return
            val ms = scrubMs
            ocupado = true
            async {
                val b = frameAt(ms, if (exacto) 900 else 480, exacto)
                ocupado = false
                runOnUiThread { if (b != null && ms == scrubMs && enVideo) iv.setImageBitmap(b) }
            }
        }
        scrub.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                scrubMs = p * 100L
                tl.text = "${Frames.formatMinSec(scrubMs)} (${tiempo(scrubMs)})"
                if (u) preview(false)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) { preview(true) }
        })
        mcard.add(scrub, 0)
        fun moverA(destMs: Long) {
            scrubMs = destMs.coerceIn(0L, videoDur)
            scrub.progress = (scrubMs / 100).toInt()
            tl.text = "${Frames.formatMinSec(scrubMs)} (${tiempo(scrubMs)})"
            preview(true)
        }
        mcard.add(row(btn("◀ 1 s") { moverA(scrubMs - 1000) }, btn("◀ 0,1") { moverA(scrubMs - 100) }, btn("0,1 ▶") { moverA(scrubMs + 100) }, btn("1 s ▶") { moverA(scrubMs + 1000) }))
        mcard.add(row(btn("⏮ Ir a Inicio") { moverA(rangeStartMs) }, btn("⏭ Ir a Fin") { moverA(rangeEndMs) }))
        mcard.add(btn("📸 Capturar este fotograma", true) {
            val ms = scrubMs
            async {
                val b = frameAt(ms, 1920, true)
                if (b != null) {
                    val c = agregarCand(ms, b)
                    c.sel = true
                    runOnUiThread {
                        if (c.id !in selectedOrder) selectedOrder.add(c.id)
                        toast("Capturado ${tiempo(ms)} (seleccionado)")
                        if (enVideo) rebuildCandGrid()
                    }
                } else {
                    runOnUiThread { toast("No pude leer ese fotograma") }
                }
            }
        })
        box.add(mcard)
        preview(true)

        // ---------- SECCIÓN DE CANDIDATOS (SELECCIÓN MÚLTIPLE SIN PERDER SCROLL) ----------
        candHeaderTv = tv("", 14f, SUB)
        box.add(candHeaderTv!!)

        val ctrlBox = vbox()
        ctrlBox.add(row(
            btn("✓ Todos") {
                val lista = synchronized(cands) { cands.toList() }
                val ordenada = if (ordenNitidez) lista.sortedByDescending { it.score } else lista.sortedBy { it.ms }
                selectedOrder.clear()
                ordenada.forEach { it.sel = true; selectedOrder.add(it.id) }
                refreshCandVisuals()
            },
            btn("★ 6 más nítidas") {
                val lista = synchronized(cands) { cands.toList() }
                val topIdx = Sharpness.mejores(lista.map { it.score }, 6)
                val topList = topIdx.map { lista[it] }.sortedByDescending { it.score }
                val topIds = topList.map { it.id }.toSet()
                selectedOrder.clear()
                lista.forEach { it.sel = it.id in topIds }
                topList.forEach { selectedOrder.add(it.id) }
                refreshCandVisuals()
            },
            btn("✕ Limpiar") {
                synchronized(cands) { cands.forEach { it.sel = false } }
                selectedOrder.clear()
                refreshCandVisuals()
            }
        ), 2)
        btnOrdenCand = btn("") {
            ordenNitidez = !ordenNitidez
            rebuildCandGrid()
        }
        ctrlBox.add(btnOrdenCand!!, 2)
        candControlsBox = ctrlBox
        box.add(ctrlBox)

        candGridContainer = vbox()
        box.add(candGridContainer!!)

        // ---------- BARRA FIJA INFERIOR (SIEMPRE VISIBLE AL HACER SCROLL) ----------
        val bBar = vbox().apply {
            setBackgroundColor(CARD)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        bottomSelTv = tv("", 13f, ACC, true)
        btnSaveSel = btn("💾 Guardar 0", true) { guardarCands(per, false) }
        btnSaveAndTemplate = btn("▦ Guardar y armar plantilla") { guardarCands(per, true) }
        bBar.addView(bottomSelTv, lp(m = 2))
        bBar.addView(row(btnSaveSel!!, btnSaveAndTemplate!!), lp(m = 0))
        videoBottomBar = bBar
        wrapper.addView(bBar, LinearLayout.LayoutParams(-1, -2))

        content.addView(wrapper)
        rebuildCandGrid()
    }

    private fun iniciarExtraccionRango(startMs: Long, endMs: Long, prog: TextView) {
        if (extrayendo) { toast("Ya hay una extracción en curso"); return }
        val existingCount = synchronized(cands) { cands.size }
        if (existingCount == 0) {
            extraerAuto(startMs, endMs, prog, reemplazar = false)
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Ya hay $existingCount fotograma(s) en la lista")
            .setMessage("¿Quieres sumar los nuevos del rango ${Frames.formatMinSec(startMs)} → ${Frames.formatMinSec(endMs)} (sin duplicar tiempos) o reemplazar la lista actual?")
            .setPositiveButton("Sumar nuevos") { _, _ -> extraerAuto(startMs, endMs, prog, reemplazar = false) }
            .setNeutralButton("Reemplazar lista") { _, _ -> extraerAuto(startMs, endMs, prog, reemplazar = true) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun extraerAuto(startMs: Long, endMs: Long, prog: TextView, reemplazar: Boolean) {
        if (mmr == null) return
        val ts = Frames.tiemposRango(startMs, endMs, videoDur, intervaloMs, maxFrames)
        if (ts.isEmpty()) { toast("No hay fotogramas en ese rango"); return }
        if (reemplazar) {
            synchronized(cands) { cands.forEach { it.file.delete() }; cands.clear() }
            selectedOrder.clear()
            rebuildCandGrid()
        }
        val existingTimes = synchronized(cands) { cands.map { it.ms } }
        cancelar = false
        extrayendo = true
        prog.text = "Extrayendo 0/${ts.size} (${Frames.formatMinSec(startMs)} → ${Frames.formatMinSec(endMs)})…"
        async {
            var k = 0
            var agregados = 0
            try {
                for (t in ts) {
                    if (cancelar || !enVideo) break
                    val duplicado = !reemplazar && existingTimes.any { kotlin.math.abs(it - t) < 100L }
                    if (!duplicado) {
                        frameAt(t, 1920, true)?.let { agregarCand(t, it); agregados++ }
                    }
                    k++
                    val kk = k
                    runOnUiThread { prog.text = "Extrayendo $kk/${ts.size} ($agregados nuevos)…" }
                }
            } finally {
                extrayendo = false
                runOnUiThread {
                    if (enVideo) {
                        prog.text = if (cancelar) "Detenido ($agregados agregados)" else "Listo: $agregados fotograma(s) extraídos en ${Frames.formatMinSec(startMs)} → ${Frames.formatMinSec(endMs)}"
                        rebuildCandGrid()
                    }
                }
            }
        }
    }

    private fun guardarCands(per: Persona, irAPlantillas: Boolean) {
        val orderedIds = selectedOrder.toList()
        val allCands = synchronized(cands) { cands.toList() }
        val byId = allCands.associateBy { it.id }
        val sel = orderedIds.mapNotNull { byId[it] }.filter { it.sel }
        if (sel.isEmpty()) { toast("Primero elige uno o más fotogramas tocándolos"); return }
        toast("Guardando ${sel.size}…")
        async {
            var guardadas = 0
            var omitidas = 0
            var falloGaleria = 0
            val nuevasRefs = mutableListOf<Ref>()
            for (c in sel) {
                val origenTxt = "video " + tiempo(c.ms)
                val yaExiste = c.saved || per.refs.any { it.origen == origenTxt && kotlin.math.abs(it.score - c.score) < 0.01 }
                if (yaExiste) {
                    omitidas++
                    c.sel = false
                    continue
                }
                val b = Img.decodeFile(c.file, 2560) ?: continue
                try {
                    val ref = agregarRef(per, b, origenTxt, c.tag, c.score)
                    nuevasRefs.add(ref)
                    c.saved = true
                    c.sel = false
                    guardadas++
                    val galUri = try {
                        Img.saveToGallery(this, b, Img.safeName(per.nombre) + "_frame_" + c.ms + "_" + fecha() + ".jpg", "Referencias/" + Img.safeName(per.nombre), false)
                    } catch (_: Exception) { null }
                    if (galUri == null) falloGaleria++
                } finally {
                    b.recycle()
                }
            }
            runOnUiThread {
                selectedOrder.removeAll(sel.map { it.id }.toSet())
                save()
                val msg = buildString {
                    append("Guardadas $guardadas referencia(s)")
                    if (omitidas > 0) append(" · $omitidas ya estaban guardadas")
                    if (falloGaleria > 0) append(" · $falloGaleria no se pudieron copiar a Galería")
                    else if (guardadas > 0) append(" (también en Galería)")
                }
                toast(msg)
                if (irAPlantillas && (guardadas > 0 || nuevasRefs.isNotEmpty() || per.refs.isNotEmpty())) {
                    val spec = Layouts.byId(data.layoutActual)
                    val states = data.panels(per.id, spec)
                    val pool = if (nuevasRefs.isNotEmpty()) nuevasRefs else per.refs
                    val asg = AutoFill.asignar(spec.panels, pool.map { RefInfo(it.id, it.tag, it.score) })
                    asg.forEachIndexed { i, id -> states[i].refId = id; states[i].zoom = 1.0; states[i].panX = 0.0; states[i].panY = 0.0 }
                    save()
                    cerrarVideo()
                    showTab(1)
                } else if (enVideo) {
                    refreshCandVisuals()
                }
            }
        }
    }

    // ---------- PLANTILLAS ----------
    private fun showPlantillas() {
        val box = page()
        box.add(tv("Plantillas", 22f, bold = true))
        val per = data.persona()
        if (per == null) { box.add(tv("Primero crea una persona y agrega sus referencias en la pestaña Personas.", 15f, SUB)); return }
        val spec = Layouts.byId(data.layoutActual)
        box.add(tv("Persona: ${per.nombre} · ${per.refs.size} referencias", 13f, SUB))
        val hs = HorizontalScrollView(this)
        val chips = LinearLayout(this)
        Layouts.TODOS.forEach { l ->
            val sel = l.id == spec.id
            chips.addView(TextView(this).apply {
                text = l.name + "\n" + l.ratio; textSize = 12f; gravity = Gravity.CENTER
                setTextColor(if (sel) BG else TXT); background = bg(if (sel) ACC else CARD2, 18)
                setPadding(dp(12), dp(6), dp(12), dp(6))
                setOnClickListener { data.layoutActual = l.id; save(); showPlantillas() }
            }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        hs.addView(chips); box.add(hs)
        box.add(tv(spec.desc + "\nExporta en ${spec.width}×${spec.height} px, fondo blanco y separadores finos.", 13f, SUB))
        box.add(tv("Toca un panel para elegir su imagen y encuadrarla (pellizca para zoom, arrastra para mover).", 13f, ACC))

        val states = data.panels(per.id, spec)
        val key = data.key(per.id, spec.id)
        val labels = data.labels[key] ?: false
        val iv = ImageView(this).apply { adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_CENTER; setBackgroundColor(CARD2) }
        box.add(iv)
        val scale = 1080.0 / max(spec.width, spec.height)
        async {
            val b = Renderer.render(this, spec, states, per, labels, scale, true)
            runOnUiThread { iv.setImageBitmap(b) }
        }
        val rects = LayoutMath.panelRects(spec, scale)
        iv.setOnTouchListener { v, e ->
            if (e.action == MotionEvent.ACTION_UP) {
                val sx = (spec.width * scale) / max(1, v.width)
                val i = LayoutMath.hit(rects, e.x * sx, e.y * sx)
                if (i >= 0) editarPanel(per, spec, states, i)
            }
            true
        }
        val cb = CheckBox(this).apply {
            text = "Mostrar etiquetas en los paneles (los prompts piden hojas sin texto)"; setTextColor(TXT); isChecked = labels
            setOnCheckedChangeListener { _, c -> data.labels[key] = c; save(); showPlantillas() }
        }
        box.add(cb)
        box.add(row(btn("✨ Autollenar por ángulo") {
            if (per.refs.isEmpty()) { toast("No hay referencias"); return@btn }
            val asg = AutoFill.asignar(spec.panels, per.refs.map { RefInfo(it.id, it.tag, it.score) })
            asg.forEachIndexed { i, id -> states[i].refId = id; states[i].zoom = 1.0; states[i].panX = 0.0; states[i].panY = 0.0 }
            save(); showPlantillas()
        }, btn("🧹 Vaciar") { states.forEach { it.refId = null; it.zoom = 1.0; it.panX = 0.0; it.panY = 0.0 }; save(); showPlantillas() }))
        box.add(row(btn("💾 Exportar PNG", true) { exportar(per, spec) { } }, btn("📤 Compartir + prompt", true) { compartirPlantilla(per, spec) }))
        box.add(btn("📋 Copiar el prompt de esta hoja") { copiar(promptTexto(spec.promptId)); toast("Prompt copiado") })
        val ex = data.exports.filter { it.personaId == per.id }.takeLast(8).reversed()
        if (ex.isNotEmpty()) {
            box.add(tv("Exportadas recientes (toca para compartir)", 15f, bold = true))
            ex.forEach { e ->
                box.add(btn("🖼 " + e.nombre) { compartir(listOf(Uri.parse(e.uri)), promptTexto(Layouts.byId(e.layoutId).promptId)) })
            }
        }
    }

    private fun promptTexto(id: String): String = data.prompts.firstOrNull { it.id == id }?.text ?: ""

    private fun editarPanel(per: Persona, spec: LayoutSpec, states: MutableList<PanelState>, i: Int) {
        val st = states[i]
        val ps = spec.panels[i]
        val r0 = LayoutMath.panelRects(spec)[i]
        val box = vbox().apply { setPadding(dp(12), dp(8), dp(12), dp(8)) }
        box.add(tv("Panel ${ps.n}: ${ps.label}\nÁngulo ideal: ${ps.want}", 14f))
        val ed = PanelEditView(this, r0.w.toDouble() / r0.h, st) { }
        box.addView(ed, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL })
        fun cargar() {
            val ref = per.refs.firstOrNull { it.id == st.refId }
            if (ref == null) { ed.bitmap = null; return }
            async { val b = Img.decodeFile(Store.refFile(this, ref), 1400); runOnUiThread { ed.bitmap = b } }
        }
        cargar()
        val hs = HorizontalScrollView(this)
        val strip = LinearLayout(this)
        val orden = per.refs.sortedWith(compareByDescending<Ref> { it.tag == ps.want }.thenByDescending { Angulos.grupo(it.tag) == Angulos.grupo(ps.want) }.thenByDescending { it.score })
        orden.forEach { ref ->
            val c = vbox().apply { setPadding(dp(3), dp(3), dp(3), dp(3)); background = bg(CARD2, 8, if (ref.id == st.refId) ACC else 0) }
            val iv = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
            c.addView(iv, LinearLayout.LayoutParams(dp(84), dp(84)))
            c.addView(tv((if (ref.tag == ps.want) "✓ " else "") + ref.tag, 10f, SUB).apply { maxLines = 2; width = dp(84) })
            c.setOnClickListener { st.refId = ref.id; st.zoom = 1.0; st.panX = 0.0; st.panY = 0.0; cargar() }
            strip.addView(c, LinearLayout.LayoutParams(-2, -2).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            async { val b = Img.thumb(Store.refFile(this, ref), 240); runOnUiThread { iv.setImageBitmap(b) } }
        }
        if (per.refs.isEmpty()) strip.addView(tv("No hay referencias todavía.", 13f, SUB))
        hs.addView(strip); box.add(hs)
        val sv = ScrollView(this); sv.addView(box)
        val d = AlertDialog.Builder(this).setView(sv)
            .setPositiveButton("Listo") { _, _ -> save(); showPlantillas() }
            .setNeutralButton("Quitar imagen") { _, _ -> st.refId = null; save(); showPlantillas() }
            .setNegativeButton("Centrar") { _, _ -> st.zoom = 1.0; st.panX = 0.0; st.panY = 0.0; save(); showPlantillas() }
            .create()
        d.show()
    }

    private fun exportar(per: Persona, spec: LayoutSpec, done: (Uri) -> Unit) {
        val states = data.panels(per.id, spec)
        if (states.none { it.refId != null }) { toast("La plantilla está vacía. Toca los paneles o usa Autollenar."); return }
        toast("Exportando ${spec.width}×${spec.height}…")
        val labels = data.labels[data.key(per.id, spec.id)] ?: false
        async {
            val b = Renderer.render(this, spec, states, per, labels, 1.0, false)
            val name = Img.safeName(per.nombre) + "_" + spec.id + "_" + fecha() + ".png"
            val u = Img.saveToGallery(this, b, name)
            b.recycle()
            runOnUiThread {
                if (u == null) toast("No se pudo guardar")
                else {
                    data.exports.add(Export(u.toString(), name, spec.id, per.id, System.currentTimeMillis())); save()
                    toast("Guardada en Imágenes/PlantillasIdentidad")
                    done(u)
                    if (tab == 1) showPlantillas()
                }
            }
        }
    }

    private fun compartirPlantilla(per: Persona, spec: LayoutSpec) {
        exportar(per, spec) { u -> compartir(listOf(u), promptTexto(spec.promptId)) }
    }

    private fun exportarContacto(per: Persona, share: Boolean = false) {
        toast("Armando hoja de contacto…")
        async {
            val b = Renderer.contactSheet(this, per, false)
            val name = Img.safeName(per.nombre) + "_contacto_" + fecha() + ".png"
            val u = b?.let { Img.saveToGallery(this, it, name) }
            runOnUiThread {
                if (u == null) toast("No se pudo crear la hoja de contacto")
                else {
                    data.exports.add(Export(u.toString(), name, "contacto", per.id, System.currentTimeMillis())); save()
                    toast("Hoja de contacto guardada en Imágenes/PlantillasIdentidad")
                    if (share) compartir(listOf(u), promptTexto("face"))
                }
            }
        }
    }

    private fun refUri(r: Ref): Uri = FileProvider.getUriForFile(this, "com.arnold.plantillasid.files", Store.refFile(this, r))

    private fun compartirRefs(per: Persona, texto: String, solo: List<Ref>? = null) {
        val refs = (solo ?: per.refs.sortedByDescending { it.score }.take(6)).filter { Store.refFile(this, it).exists() }
        if (refs.isEmpty()) { toast("No hay referencias"); return }
        compartir(refs.map { refUri(it) }, texto)
    }

    private fun compartir(uris: List<Uri>, texto: String) {
        if (texto.isNotEmpty()) copiar(texto)
        val i = if (uris.isEmpty()) Intent(Intent.ACTION_SEND).setType("text/plain")
        else if (uris.size == 1) Intent(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, uris[0])
        else Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        if (texto.isNotEmpty()) i.putExtra(Intent.EXTRA_TEXT, texto)
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (uris.isNotEmpty()) i.clipData = ClipData.newRawUri("img", uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        try {
            startActivity(Intent.createChooser(i, "Compartir"))
            if (texto.isNotEmpty() && uris.isNotEmpty()) toast("El prompt también quedó copiado: pégalo si la app no lo muestra")
        } catch (e: Exception) { toast("No hay apps para compartir. El prompt quedó copiado.") }
    }

    // ---------- PROMPTS ----------
    private val cats = linkedMapOf("todas" to "Todas", "plantilla" to "Plantillas", "afinar" to "Afinar rostro/cuerpo/ropa",
        "nitidez" to "Nitidez", "negativo" to "Negativo", "recopilacion" to "Recopilación", "mios" to "Mis prompts")
    private var catActual = "plantilla"
    private var buscar = ""

    private fun showPrompts() {
        val box = page()
        box.add(tv("Prompts", 22f, bold = true))
        box.add(tv("Ordenados como en tus documentos (votos de las IAs). Los textos van tal cual, en inglés, porque las herramientas los siguen mejor así.", 13f, SUB))
        val hs = HorizontalScrollView(this)
        val chips = LinearLayout(this)
        cats.forEach { (k, v) ->
            val sel = k == catActual
            chips.addView(TextView(this).apply {
                text = v; textSize = 13f; setTextColor(if (sel) BG else TXT); background = bg(if (sel) ACC else CARD2, 18)
                setPadding(dp(12), dp(6), dp(12), dp(6)); setOnClickListener { catActual = k; showPrompts() }
            }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        hs.addView(chips); box.add(hs)
        val et = EditText(this).apply { hint = "Buscar…"; setText(buscar); setTextColor(TXT); setHintTextColor(SUB); isSingleLine = true }
        val lista = vbox()
        et.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { buscar = s.toString(); llenarPrompts(lista) }
        })
        box.add(row(et, btn("＋ Nuevo prompt", true) { editarPrompt(null) }))
        box.addView(lista, lp(m = 0))
        llenarPrompts(lista)
    }

    private fun llenarPrompts(lista: LinearLayout) {
        lista.removeAllViews()
        val q = buscar.trim().lowercase()
        val ps = data.prompts.filter { (catActual == "todas" || it.cat == catActual) && (q.isEmpty() || (it.title + " " + it.text).lowercase().contains(q)) }
            .sortedWith(compareBy<Prompt> { cats.keys.indexOf(it.cat) }.thenBy { it.rank })
        if (ps.isEmpty()) lista.add(tv("No hay prompts en esta categoría.", 14f, SUB))
        ps.forEach { p -> lista.add(promptCard(p), 6) }
    }

    private fun promptCard(p: Prompt): View {
        val c = card()
        val rank = if (p.cat == "mios") "Mío" else "#${p.rank}"
        c.add(tv("$rank · ${p.title}", 16f, bold = true), 0)
        if (p.meta.isNotEmpty()) c.add(tv(cats[p.cat].orEmpty() + " · " + p.meta, 12f, ACC), 0)
        if (p.why.isNotEmpty()) c.add(tv(p.why, 13f, SUB), 0)
        val body = TextView(this).apply {
            text = p.text; textSize = 12.5f; setTextColor(TXT); setTextIsSelectable(true); typeface = Typeface.MONOSPACE
            background = bg(BG, 8, CARD2); setPadding(dp(10), dp(8), dp(10), dp(8)); maxLines = 7
        }
        c.add(body)
        val more = tv("Ver completo ▾", 13f, ACC).apply { setOnClickListener { if (body.maxLines == 7) { body.maxLines = Int.MAX_VALUE; text = "Ver menos ▴" } else { body.maxLines = 7; text = "Ver completo ▾" } } }
        c.add(more, 0)
        c.add(row(btn("📋 Copiar", true) { copiar(p.text); toast("Prompt copiado") }, btn("📤 Compartir", true) { compartirPrompt(p) }))
        if (p.neg.isNotEmpty()) {
            c.add(tv("Prompt negativo:", 13f, SUB), 0)
            c.add(TextView(this).apply { text = p.neg; textSize = 12f; setTextColor(TXT); typeface = Typeface.MONOSPACE; setTextIsSelectable(true); background = bg(BG, 8, CARD2); setPadding(dp(10), dp(8), dp(10), dp(8)) })
            c.add(btn("📋 Copiar negativo") { copiar(p.neg); toast("Negativo copiado") })
        }
        c.add(tv("Opcional: copiar y abrir otra app", 12f, SUB), 0)
        c.add(row(btn("Gemini") { abrirIA(p.text, "com.google.android.apps.bard", "https://gemini.google.com/app", "Gemini") },
            btn("ChatGPT") { abrirIA(p.text, "com.openai.chatgpt", "https://chatgpt.com/", "ChatGPT") },
            btn("Grok") { abrirIA(p.text, "ai.x.grok", "https://grok.com/", "Grok") }))
        c.add(row(btn("✎ Editar") { editarPrompt(p) }, btn("⧉ Duplicar") {
            data.prompts.add(Prompt(UUID.randomUUID().toString(), "mios", 99, p.title + " (copia)", "", "", p.text, p.neg, p.layout, false))
            save(); toast("Duplicado en «Mis prompts»")
        }, btn("🗑") {
            AlertDialog.Builder(this).setTitle("¿Eliminar este prompt?").setMessage(if (p.builtin) "Puedes recuperarlo con «Restaurar prompts originales» en Respaldo." else "")
                .setPositiveButton("Eliminar") { _, _ -> data.prompts.remove(p); save(); showPrompts() }.setNegativeButton("Cancelar", null).show()
        }))
        return c
    }

    private fun abrirIA(texto: String, pkg: String, url: String, nombre: String) {
        copiar(texto)
        val li = packageManager.getLaunchIntentForPackage(pkg)
        try {
            if (li != null) startActivity(li) else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            toast("Prompt copiado. Pégalo en $nombre y adjunta tus imágenes.")
        } catch (e: Exception) {
            toast("Prompt copiado. No encontré $nombre ni un navegador: pégalo donde quieras.")
        }
    }

    private fun compartirPrompt(p: Prompt) {
        val per = data.persona()
        val ops = mutableListOf("Solo el texto")
        val acciones = mutableListOf<() -> Unit>({ compartir(emptyList(), p.text) })
        val ex = data.exports.takeLast(15).reversed()
        if (ex.isNotEmpty()) {
            ops.add("Con una imagen exportada…")
            acciones.add {
                AlertDialog.Builder(this).setTitle("Elige la imagen").setItems(ex.map { it.nombre }.toTypedArray()) { _, w -> compartir(listOf(Uri.parse(ex[w].uri)), p.text) }.show()
            }
        }
        if (per != null && per.refs.isNotEmpty()) {
            ops.add("Con las 6 referencias más nítidas de ${per.nombre}")
            acciones.add { compartirRefs(per, p.text) }
            ops.add("Con una hoja de contacto nueva de ${per.nombre}")
            acciones.add { exportarContactoYCompartir(per, p.text) }
        }
        AlertDialog.Builder(this).setTitle("Compartir prompt").setItems(ops.toTypedArray()) { _, w -> acciones[w]() }.show()
    }

    private fun exportarContactoYCompartir(per: Persona, texto: String) {
        async {
            val b = Renderer.contactSheet(this, per, false)
            val name = Img.safeName(per.nombre) + "_contacto_" + fecha() + ".png"
            val u = b?.let { Img.saveToGallery(this, it, name) }
            runOnUiThread {
                if (u == null) toast("No se pudo crear la hoja de contacto")
                else { data.exports.add(Export(u.toString(), name, "contacto", per.id, System.currentTimeMillis())); save(); compartir(listOf(u), texto) }
            }
        }
    }

    private fun editarPrompt(p: Prompt?) {
        val box = vbox().apply { setPadding(dp(16), dp(8), dp(16), dp(8)) }
        fun campo(h: String, v: String, multi: Boolean) = EditText(this).apply {
            hint = h; setText(v); setTextColor(TXT); setHintTextColor(SUB)
            if (multi) { inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE; minLines = 4; maxLines = 12; gravity = Gravity.TOP }
        }
        val t = campo("Título", p?.title ?: "", false)
        val sp = Spinner(this)
        val keys = cats.keys.filter { it != "todas" }
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, keys.map { cats[it] })
        sp.setSelection(max(0, keys.indexOf(p?.cat ?: "mios")))
        val tx = campo("Texto del prompt", p?.text ?: "", true)
        val ng = campo("Prompt negativo (opcional)", p?.neg ?: "", true)
        box.add(t); box.add(tv("Categoría", 12f, SUB)); box.add(sp); box.add(tx); box.add(ng)
        if (p?.builtin == true) box.add(tv("Es un prompt de tus documentos. «Restaurar prompts originales» (en Respaldo) deshace los cambios.", 12f, SUB))
        val sv = ScrollView(this); sv.addView(box)
        AlertDialog.Builder(this).setTitle(if (p == null) "Nuevo prompt" else "Editar prompt").setView(sv)
            .setPositiveButton("Guardar") { _, _ ->
                val text = tx.text.toString().trim()
                if (text.isEmpty()) { toast("El texto está vacío"); return@setPositiveButton }
                val cat = keys[sp.selectedItemPosition]
                if (p == null) {
                    data.prompts.add(Prompt(UUID.randomUUID().toString(), cat, 99, t.text.toString().trim().ifEmpty { "Mi prompt" }, "", "", text, ng.text.toString().trim(), "", false))
                    catActual = cat
                } else {
                    p.title = t.text.toString().trim().ifEmpty { p.title }; p.cat = cat; p.text = text; p.neg = ng.text.toString().trim()
                }
                save(); showPrompts()
            }.setNegativeButton("Cancelar", null).show()
    }

    // ---------- GUÍA ----------
    private fun showGuia() {
        val box = page()
        box.add(tv("Guía paso a paso", 22f, bold = true))
        box.add(tv("Resumen de tus documentos (recopilación de prompts, votación de 6 IAs y el PDF de mejores prompts).", 13f, SUB))
        val secciones = listOf(
            "1. Elige bien las referencias" to "• Usa 4–6 fotos o fotogramas nítidos: 2 de cara, 2 de cuerpo completo y, si hay, 1 de perfil y 1 de espalda.\n• Sin desenfoque, sin texto encima y con los ojos abiertos. Mira el puntaje de nitidez: elige las marcadas como «Nítida».\n• No subas el video entero a un generador de imágenes: saca los fotogramas aquí (pestaña Personas → Fotogramas de video).\n• Si el material lo permite, junta 8–15 capturas y separa las de rostro de las de cuerpo y ropa.",
            "2. Adjunta las fotos separadas" to "• Para la IA, adjunta las referencias como imágenes separadas (botón «Compartir referencias + prompt»), no una hoja ya armada en grilla: según las IAs, una grilla como referencia baja la fidelidad de la cara.\n• Las hojas que armas en la pestaña Plantillas sirven para ordenar, revisar y presentar, y como guía de encuadre.",
            "3. Una hoja a la vez, primero el rostro" to "Orden recomendado:\n1) Hoja de rostro 4×3 (prompt #1, el más votado).\n2) Giro de cuerpo completo 9:16 (prompt #2) y luego el giro 360°.\n3) Hoja combinada y hoja de expresiones (prompt #4).\n4) Hoja editorial 16:9 (prompt #5) solo al final, como presentación: es donde más se pierde la identidad.\nCuando una hoja salga bien, apruébala y adjúntala también en las siguientes.",
            "4. Qué herramienta usar" to "• Para crear las hojas: Gemini (Nano Banana Pro / Nano Banana 2) y ChatGPT Images. Alternativas mencionadas: Runway (Gen-4 References) y Adobe Firefly.\n• Para ampliar sin cambiar a la persona: Topaz Photo AI o Gigapixel.\n• Gemini y ChatGPT no tienen campo de prompt negativo: los prompts principales ya traen al final una línea «AVOID: …». Si tu herramienta sí tiene campo negativo, usa el de la categoría Negativo.",
            "5. Ajustes de calidad" to "• Deja el denoise, strength o creatividad bajo: 0,15–0,35.\n• Amplía en pasos de 2x.\n• No pidas «16K». Usa la resolución del prompt (2304×1728 en 4:3, 1080×1920 en 9:16, 3840×2160 en 16:9) y luego amplía.\n• Para mejorar la nitidez sin cambiar la cara usa los prompts de la categoría Nitidez (el más completo, el más práctico y el tuyo).",
            "6. Si la identidad se desvía" to "• Si una hoja sale con otra cara, no sigas: regénerala antes de pasar a la siguiente.\n• Vuelve a adjuntar los fotogramas más nítidos de la cara y la hoja de rostro ya aprobada.\n• Baja la creatividad / denoise.\n• Usa una hoja con menos paneles (el giro 9:16 de 6 paneles deja cada figura más grande).\n• En expresiones, modera la risa y la sorpresa, que es donde más se deforma la cara.\n• Revisa los ángulos que no aparecen en tus referencias (por ejemplo la espalda): el modelo los reconstruye, así que compáralos con las fotos originales. Ninguna herramienta garantiza una cara 100 % idéntica.",
            "7. Cómo usar esta app" to "1) Personas: crea la persona, agrega fotos o saca fotogramas de un video (automático cada N segundos o manual con la barra), elige los más nítidos y guárdalos.\n2) Toca cada referencia y ponle su ángulo (frente, ¾, perfil, espalda…).\n3) Plantillas: elige el formato, toca «Autollenar por ángulo» y ajusta cada panel (pellizca y arrastra).\n4) Exporta el PNG: queda en Imágenes/PlantillasIdentidad.\n5) Prompts: copia el prompt de la hoja que vas a pedir, o compártelo junto con las imágenes.\n6) Respaldo: guarda tus prompts y personas en un archivo .json.",
            "Reglas" to "• Úsala solo con tus propias fotos o de personas que dieron su permiso.\n• Nada de contenido sexual o sugerente, y nada de cambiar la cara de otra persona.\n• La app funciona 100 % sin internet: no usa claves ni servicios pagados."
        )
        secciones.forEach { (t, b) -> val c = card(); c.add(tv(t, 16f, bold = true), 0); c.add(tv(b, 14f), 0); box.add(c, 6) }
    }

    // ---------- RESPALDO ----------
    private fun showRespaldo() {
        val box = page()
        box.add(tv("Respaldo", 22f, bold = true))
        box.add(tv("El respaldo guarda en un archivo .json tus prompts (incluidos los tuyos), las personas, los ángulos de cada referencia y cómo armaste cada plantilla. Las imágenes no van dentro: quedan en la galería, en Imágenes/PlantillasIdentidad.", 14f, SUB))
        box.add(btn("💾 Exportar respaldo (.json)", true) {
            val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json")
                .putExtra(Intent.EXTRA_TITLE, "PlantillasIdentidad_respaldo_" + fecha() + ".json")
            try { startActivityForResult(i, RC_BACKUP_OUT) } catch (e: Exception) { toast("No encontré dónde guardar") }
        })
        box.add(btn("📂 Importar respaldo") {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            try { startActivityForResult(i, RC_BACKUP_IN) } catch (e: Exception) { toast("No encontré el selector de archivos") }
        })
        box.add(btn("↺ Restaurar prompts originales") {
            AlertDialog.Builder(this).setTitle("¿Restaurar prompts originales?").setMessage("Los prompts de tus documentos vuelven a su texto original. Tus prompts propios no se tocan.")
                .setPositiveButton("Restaurar") { _, _ -> Store.restaurarOriginales(this, data); save(); toast("Prompts restaurados") }
                .setNegativeButton("Cancelar", null).show()
        })
        val per = data.persona()
        if (per != null && per.refs.isNotEmpty()) box.add(btn("🖼 Guardar todas las referencias de ${per.nombre} en la galería") {
            async {
                var n = 0
                per.refs.forEach { r -> Img.decodeFile(Store.refFile(this, r), 4096)?.let { if (Img.saveToGallery(this, it, Img.safeName(per.nombre) + "_" + r.id.take(8) + ".jpg", "Referencias/" + Img.safeName(per.nombre), false) != null) n++ } }
                runOnUiThread { toast("Guardadas $n en Imágenes/PlantillasIdentidad/Referencias") }
            }
        })
        box.add(tv("Datos: ${data.personas.size} persona(s), ${data.prompts.size} prompts, ${data.exports.size} imágenes exportadas.", 13f, SUB))
        box.add(tv("Funciona sin internet · Plantillas de Identidad 1.0", 12f, SUB))
    }

    private fun importar(u: Uri) {
        val nuevo = try {
            val s = contentResolver.openInputStream(u)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
            AppData.fromJson(JSONObject(s))
        } catch (e: Exception) { toast("Ese archivo no es un respaldo válido"); return }
        var faltan = 0
        nuevo.personas.forEach { p -> val antes = p.refs.size; p.refs.removeAll { !Store.refFile(this, it).exists() }; faltan += antes - p.refs.size }
        val aviso = if (faltan > 0) "\n\n$faltan referencia(s) no están en este teléfono; vuelve a agregarlas desde la galería." else ""
        AlertDialog.Builder(this).setTitle("Importar respaldo")
            .setMessage("Trae ${nuevo.prompts.size} prompts y ${nuevo.personas.size} persona(s).$aviso")
            .setPositiveButton("Combinar") { _, _ ->
                val ids = data.prompts.map { it.id }.toSet()
                nuevo.prompts.filter { it.id !in ids }.forEach { data.prompts.add(it) }
                val pids = data.personas.map { it.id }.toSet()
                nuevo.personas.filter { it.id !in pids }.forEach { data.personas.add(it) }
                nuevo.templates.forEach { (k, v) -> data.templates.putIfAbsent(k, v) }
                save(); toast("Respaldo combinado"); showTab(tab)
            }
            .setNeutralButton("Reemplazar todo") { _, _ ->
                data = nuevo
                if (data.prompts.isEmpty()) data.prompts.addAll(Store.builtinPrompts(this))
                save(); toast("Respaldo importado"); showTab(tab)
            }
            .setNegativeButton("Cancelar", null).show()
    }
}
