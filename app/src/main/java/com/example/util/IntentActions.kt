package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.model.AgencyInfo
import com.example.model.PaymentMethod
import java.text.NumberFormat
import java.util.Locale

fun dialApplyNumber(context: Context) {
  val intent = Intent(Intent.ACTION_DIAL).apply {
    data = Uri.parse("tel:${AgencyInfo.CONTACT_PHONE}")
  }
  try {
    context.startActivity(intent)
  } catch (_: Exception) {
    copyToClipboard(context, "Villa Travel Expert Phone", AgencyInfo.CONTACT_PHONE)
  }
}

fun openWhatsApp(
  context: Context,
  message: String = "Hello Villa Travel Expert, I would like to apply for a work visa sponsorship & loan package.",
) {
  val encoded = Uri.encode(message)
  val uri = Uri.parse("https://wa.me/${AgencyInfo.WHATSAPP_NUMBER}?text=$encoded")
  val intent = Intent(Intent.ACTION_VIEW, uri)
  try {
    context.startActivity(intent)
  } catch (_: Exception) {
    copyToClipboard(context, "WhatsApp Number", AgencyInfo.CONTACT_PHONE)
    Toast.makeText(
      context,
      "WhatsApp not found. Number copied: ${AgencyInfo.CONTACT_PHONE}",
      Toast.LENGTH_LONG,
    ).show()
  }
}

fun copyToClipboard(context: Context, label: String, text: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
  clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
  Toast.makeText(context, "$label copied: $text", Toast.LENGTH_SHORT).show()
}

fun launchMobileMoneyUssd(
  context: Context,
  method: PaymentMethod,
  amountUgx: Long,
) {
  val ussdCode = "${method.ussdPrefix}*$amountUgx#"
  val uri = Uri.parse("tel:${Uri.encode(ussdCode)}")
  val intent = Intent(Intent.ACTION_DIAL, uri)
  try {
    context.startActivity(intent)
  } catch (_: Exception) {
    copyToClipboard(context, "${method.shortLabel} USSD", ussdCode)
    Toast.makeText(
      context,
      "Dial $ussdCode to send payment to ${AgencyInfo.PAYMENT_ACCOUNT_NAME}",
      Toast.LENGTH_LONG,
    ).show()
  }
}

fun formatUgx(amount: Long): String {
  val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount)
  return "$formatted UGX"
}
