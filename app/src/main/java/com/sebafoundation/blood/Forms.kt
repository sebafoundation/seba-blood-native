package com.sebafoundation.blood

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min

/** ছবি ছোট করে JPEG বানিয়ে Base64 করে (সার্ভারের সীমা: ৩–৫ MB)। */
fun encodeImage(ctx: Context, uri: Uri, maxDim: Int = 1600): String? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxDim * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bmp: Bitmap = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val orientation = ctx.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val scale = min(1f, maxDim.toFloat() / max(bmp.width, bmp.height))
        val m = Matrix().apply { postRotate(degrees); postScale(scale, scale) }
        bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        val out = ByteArrayOutputStream()
        var q = 85
        do { out.reset(); bmp.compress(Bitmap.CompressFormat.JPEG, q, out); q -= 10 } while (out.size() > 2_500_000 && q > 35)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) { null }
}

@Composable
fun PhotoPicker(label: String, onPicked: (String?) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var chosen by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val b64 = withContext(Dispatchers.IO) { encodeImage(ctx, uri) }
            if (b64 == null) toast(ctx, "ছবি পড়া যায়নি, অন্য ছবি দিন।") else { chosen = true; onPicked(b64) }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { launcher.launch("image/*") }) { Text(label) }
        if (chosen) {
            Text("ছবি নেওয়া হয়েছে ✓")
            TextButton(onClick = { chosen = false; onPicked(null) }) { Text("সরান") }
        }
    }
}

/** তারিখ (এবং চাইলে সময়) বাছাই। মান: yyyy-MM-dd অথবা yyyy-MM-ddTHH:mm */
@Composable
fun DateField(label: String, value: String, withTime: Boolean, onChange: (String) -> Unit) {
    val ctx = LocalContext.current
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value.replace('T', ' '), onValueChange = {}, readOnly = true, label = { Text(label) },
            modifier = Modifier.fillMaxWidth(), trailingIcon = { Icon(Icons.Default.DateRange, null) }
        )
        Box(Modifier.matchParentSize().clickable {
            val c = Calendar.getInstance()
            DatePickerDialog(ctx, { _, y, mo, d ->
                val date = "%04d-%02d-%02d".format(y, mo + 1, d)
                if (!withTime) onChange(date)
                else TimePickerDialog(ctx, { _, h, mi -> onChange("${date}T%02d:%02d".format(h, mi)) },
                    c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        })
    }
}
