package com.sebafoundation.blood

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")

fun JSONObject.str(k: String): String = if (isNull(k)) "" else optString(k, "")
fun JSONObject.flag(k: String): Boolean = str(k).let { it == "1" || it.equals("true", true) }
fun JSONArray?.objs(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

fun mediaUrl(path: String?): String? {
    val p = path?.trim().orEmpty()
    if (p.isEmpty() || p == "null") return null
    if (p.startsWith("http", true)) return p
    val clean = p.replace("\\", "/").trimStart('/')
    return Api.BASE + "/" + clean.split("/").joinToString("/") { Uri.encode(it) }
}

fun toast(ctx: Context, m: String) = Toast.makeText(ctx, m, Toast.LENGTH_LONG).show()

fun dial(ctx: Context, phone: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone)))) } catch (_: Exception) {}
}

private val STATUS_BN = mapOf(
    "pending" to "অপেক্ষমাণ", "approved" to "অনুমোদিত", "rejected" to "প্রত্যাখ্যাত",
    "cancelled" to "বাতিল", "completed" to "সম্পন্ন", "published" to "প্রকাশিত", "draft" to "খসড়া",
    "assigned" to "নির্ধারিত", "accepted" to "গ্রহণ করেছেন", "active" to "সক্রিয়",
    "new" to "নতুন", "read" to "পড়া হয়েছে", "verified" to "যাচাইকৃত"
)
fun bn(s: String) = STATUS_BN[s] ?: s

val FIELD_LABELS = mapOf(
    "name" to "নাম", "phone" to "ফোন", "email" to "ইমেইল", "blood_group" to "রক্তের গ্রুপ",
    "division" to "বিভাগ", "district" to "জেলা", "upazila" to "উপজেলা",
    "detailed_address" to "বিস্তারিত ঠিকানা", "last_donation_date" to "সর্বশেষ রক্তদান",
    "created_at" to "তৈরির সময়", "patient_name" to "রোগীর নাম", "units" to "ব্যাগ",
    "hospital" to "হাসপাতাল", "needed_date" to "প্রয়োজনের তারিখ", "contact_phone" to "যোগাযোগের ফোন",
    "status" to "অবস্থা", "account_status" to "অ্যাকাউন্ট", "rejection_reason" to "প্রত্যাখ্যানের কারণ",
    "title" to "শিরোনাম", "category" to "ধরন", "description" to "বিবরণ", "location" to "স্থান",
    "event_date" to "তারিখ", "capacity" to "ধারণক্ষমতা", "skills" to "দক্ষতা",
    "contact_name" to "যোগাযোগকারী", "contact_email" to "যোগাযোগ ইমেইল",
    "registration_open" to "নিবন্ধন চালু", "featured" to "বিশেষ", "available" to "রক্তদানে প্রস্তুত",
    "verified" to "যাচাই", "full_name" to "নাম", "notes" to "নোট"
)
val FLAG_KEYS = setOf("registration_open", "featured", "available", "verified", "is_important")
