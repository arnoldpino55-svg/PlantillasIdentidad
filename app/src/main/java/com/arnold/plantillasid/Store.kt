package com.arnold.plantillasid

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class Ref(var id: String, var file: String, var tag: String, var score: Double, var origen: String)
class Persona(var id: String, var nombre: String, val refs: MutableList<Ref> = mutableListOf())
class PanelState(var refId: String? = null, var zoom: Double = 1.0, var panX: Double = 0.0, var panY: Double = 0.0)
class Prompt(
    var id: String, var cat: String, var rank: Int, var title: String, var meta: String,
    var why: String, var text: String, var neg: String, var layout: String, var builtin: Boolean
)
class Export(var uri: String, var nombre: String, var layoutId: String, var personaId: String, var fecha: Long)

class AppData {
    val personas = mutableListOf<Persona>()
    val prompts = mutableListOf<Prompt>()
    val templates = HashMap<String, MutableList<PanelState>>()
    val labels = HashMap<String, Boolean>()
    val exports = mutableListOf<Export>()
    var actual: String? = null
    var layoutActual: String = "rostro12"

    fun persona(): Persona? = personas.firstOrNull { it.id == actual } ?: personas.firstOrNull()
    fun key(pid: String, lid: String) = "$pid|$lid"
    fun panels(pid: String, spec: LayoutSpec): MutableList<PanelState> {
        val l = templates.getOrPut(key(pid, spec.id)) { MutableList(spec.panels.size) { PanelState() } }
        while (l.size < spec.panels.size) l.add(PanelState())
        return l
    }

    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("app", "PlantillasIdentidad"); o.put("version", 1)
        o.put("actual", actual ?: ""); o.put("layoutActual", layoutActual)
        o.put("personas", JSONArray().apply {
            personas.forEach { p ->
                put(JSONObject().put("id", p.id).put("nombre", p.nombre).put("refs", JSONArray().apply {
                    p.refs.forEach { r -> put(JSONObject().put("id", r.id).put("file", r.file).put("tag", r.tag).put("score", r.score).put("origen", r.origen)) }
                }))
            }
        })
        o.put("prompts", promptsJson(prompts))
        o.put("templates", JSONObject().apply {
            templates.forEach { (k, l) ->
                put(k, JSONArray().apply { l.forEach { s -> put(JSONObject().put("ref", s.refId ?: "").put("zoom", s.zoom).put("panX", s.panX).put("panY", s.panY)) } })
            }
        })
        o.put("labels", JSONObject().apply { labels.forEach { (k, v) -> put(k, v) } })
        o.put("exports", JSONArray().apply {
            exports.forEach { e -> put(JSONObject().put("uri", e.uri).put("nombre", e.nombre).put("layoutId", e.layoutId).put("personaId", e.personaId).put("fecha", e.fecha)) }
        })
        return o
    }

    companion object {
        fun promptsJson(ps: List<Prompt>) = JSONArray().apply {
            ps.forEach { p ->
                put(JSONObject().put("id", p.id).put("cat", p.cat).put("rank", p.rank).put("title", p.title).put("meta", p.meta)
                    .put("why", p.why).put("text", p.text).put("neg", p.neg).put("layout", p.layout).put("builtin", p.builtin))
            }
        }

        fun parsePrompts(a: JSONArray?): List<Prompt> {
            val out = mutableListOf<Prompt>()
            if (a == null) return out
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                out.add(Prompt(o.optString("id", UUID.randomUUID().toString()), o.optString("cat", "mios"), o.optInt("rank", 99),
                    o.optString("title"), o.optString("meta"), o.optString("why"), o.optString("text"), o.optString("neg"),
                    o.optString("layout"), o.optBoolean("builtin", false)))
            }
            return out
        }

        fun fromJson(o: JSONObject): AppData {
            val d = AppData()
            d.actual = o.optString("actual").ifEmpty { null }
            d.layoutActual = o.optString("layoutActual", "rostro12")
            val ps = o.optJSONArray("personas") ?: JSONArray()
            for (i in 0 until ps.length()) {
                val p = ps.getJSONObject(i)
                val per = Persona(p.getString("id"), p.optString("nombre", "Persona"))
                val rs = p.optJSONArray("refs") ?: JSONArray()
                for (j in 0 until rs.length()) {
                    val r = rs.getJSONObject(j)
                    per.refs.add(Ref(r.getString("id"), r.getString("file"), r.optString("tag", Angulos.SIN), r.optDouble("score", 0.0), r.optString("origen", "")))
                }
                d.personas.add(per)
            }
            d.prompts.addAll(parsePrompts(o.optJSONArray("prompts")))
            val ts = o.optJSONObject("templates")
            if (ts != null) for (k in ts.keys()) {
                val a = ts.getJSONArray(k)
                d.templates[k] = MutableList(a.length()) { i ->
                    val s = a.getJSONObject(i)
                    PanelState(s.optString("ref").ifEmpty { null }, s.optDouble("zoom", 1.0), s.optDouble("panX", 0.0), s.optDouble("panY", 0.0))
                }
            }
            val ls = o.optJSONObject("labels")
            if (ls != null) for (k in ls.keys()) d.labels[k] = ls.optBoolean(k)
            val es = o.optJSONArray("exports") ?: JSONArray()
            for (i in 0 until es.length()) {
                val e = es.getJSONObject(i)
                d.exports.add(Export(e.getString("uri"), e.optString("nombre"), e.optString("layoutId"), e.optString("personaId"), e.optLong("fecha")))
            }
            return d
        }
    }
}

object Store {
    private fun f(ctx: Context) = File(ctx.filesDir, "datos.json")
    fun refsDir(ctx: Context) = File(ctx.filesDir, "refs").apply { mkdirs() }
    fun refFile(ctx: Context, r: Ref) = File(refsDir(ctx), r.file)

    fun builtinPrompts(ctx: Context): List<Prompt> {
        val s = ctx.assets.open("prompts.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        return AppData.parsePrompts(JSONObject(s).getJSONArray("prompts"))
    }

    fun load(ctx: Context): AppData {
        val file = f(ctx)
        val d = if (file.exists()) {
            try { AppData.fromJson(JSONObject(file.readText())) } catch (e: Exception) { AppData() }
        } else AppData()
        if (d.prompts.isEmpty()) d.prompts.addAll(builtinPrompts(ctx))
        return d
    }

    fun save(ctx: Context, d: AppData) {
        val tmp = File(ctx.filesDir, "datos.json.tmp")
        tmp.writeText(d.toJson().toString())
        tmp.renameTo(f(ctx))
    }

    /** Vuelve a poner los prompts originales de los documentos, sin borrar los tuyos. */
    fun restaurarOriginales(ctx: Context, d: AppData) {
        d.prompts.removeAll { it.builtin }
        d.prompts.addAll(0, builtinPrompts(ctx))
    }
}
