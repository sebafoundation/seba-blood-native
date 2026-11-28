package com.sebafoundation.blood

import android.content.Context
import org.json.JSONArray

data class Dist(val name: String, val upazilas: List<String>)
data class Div(val name: String, val districts: List<Dist>)

/** ওয়েবসাইটের bd-locations.json — ওয়েবের মতোই বাংলা নাম সংরক্ষিত হয়। */
object Locations {
    var divisions: List<Div> = emptyList(); private set

    fun load(ctx: Context) {
        if (divisions.isNotEmpty()) return
        try {
            val txt = ctx.assets.open("bd-locations.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(txt)
            divisions = (0 until arr.length()).map { i ->
                val d = arr.getJSONObject(i)
                val ds = d.getJSONArray("districts")
                Div(d.getString("bn_name"), (0 until ds.length()).map { j ->
                    val x = ds.getJSONObject(j)
                    val us = x.getJSONArray("upazilas")
                    Dist(x.getString("bn_name"), (0 until us.length()).map { k -> us.getJSONObject(k).getString("bn_name") })
                })
            }
        } catch (_: Exception) {}
    }
    fun districts(div: String) = divisions.firstOrNull { it.name == div }?.districts.orEmpty()
    fun upazilas(div: String, dist: String) = districts(div).firstOrNull { it.name == dist }?.upazilas.orEmpty()
}
