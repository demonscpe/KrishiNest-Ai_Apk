package com.krishinest_ai.ui.farmer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krishinest_ai.R
import com.krishinest_ai.backend.FarmerBackendService.DemoPaymentAttempt
import com.krishinest_ai.backend.FarmerBackendService.DemoPaymentAuthResult
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.security.SecureScreenEffect
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.batches.QrMatrixCanvas
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

private val DEMO_BANKS = listOf("SBI", "HDFC", "ICICI", "Axis", "Canara", "Union Bank", "Other")
private val UPI_APPS = listOf("GPay", "PhonePe", "Paytm", "BHIM")
private val UPI_ID_REGEX = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9]{2,32}$")

private fun formatCardNumber(raw: String): String =
    raw.filter(Char::isDigit).take(19).chunked(4).joinToString(" ")

private fun luhnValid(raw: String): Boolean {
    val digits = raw.filter(Char::isDigit)
    if (digits.length !in 13..19) return false
    var sum = 0
    for (i in digits.indices) {
        var n = digits[digits.length - 1 - i].digitToInt()
        if (i % 2 == 1) {
            n *= 2
            if (n > 9) n -= 9
        }
        sum += n
    }
    return sum % 10 == 0
}

private fun isFutureExpiry(mmYy: String): Boolean {
    val m = Regex("^(0[1-9]|1[0-2])/(\\d{2})$").matchEntire(mmYy.trim()) ?: return false
    val month = m.groupValues[1].toInt()
    val year = 2000 + m.groupValues[2].toInt()
    val ym = YearMonth.of(year, month)
    return !ym.isBefore(YearMonth.now())
}

/**
 * Full web-parity Demo Payment Modal matching frontend/src/features/orders/demo-payment-modal.jsx:
 * - Tabs: UPI QR | UPI ID | Net Banking | Card
 * - Auth: 4-digit MPIN with keypad (1234), Bank login (demo123), 4-digit OTP (1234)
 * - Failed state (retry / switch method)
 * - Success state with ReqId copy, transaction ref, and immediate Payment Receipt PDF download/print!
 * - Switch to Pay at nursery option for open orders.
 */
@Composable
fun FarmerDemoPaymentDialog(
    order: MarketplaceOrder,
    onStartPayment: suspend (orderId: String, method: String, instrument: JSONObject) -> ApiResult<DemoPaymentAttempt>,
    onAuthorizePayment: suspend (
        orderId: String,
        attemptId: String,
        step: String,
        value: String,
        userId: String,
        password: String,
    ) -> ApiResult<DemoPaymentAuthResult>,
    onSwitchToPayAtNursery: suspend (orderId: String) -> ApiResult<Unit>,
    onDownloadReceipt: suspend (orderId: String) -> ApiResult<ByteArray>,
    onDismiss: () -> Unit,
    onViewRequests: () -> Unit = onDismiss,
) {
    // Hardware screen capture & recents thumbnail protection (Section 7.6)
    SecureScreenEffect(enabled = true)

    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf("upi_qr") } // upi_qr | upi_id | netbanking | card
    var phase by remember { mutableStateOf("instrument") } // instrument | auth | success | failed
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf<DemoPaymentAttempt?>(null) }
    var nextStep by remember { mutableStateOf("mpin") }

    // UPI state
    var upiApp by remember { mutableStateOf("GPay") }
    var upiId by remember { mutableStateOf("") }
    var mpin by remember { mutableStateOf("") }

    // Net Banking state
    var bankName by remember { mutableStateOf("SBI") }
    var bankUserId by remember { mutableStateOf("") }
    var bankPassword by remember { mutableStateOf("") }

    // Card state
    var cardNumber by remember { mutableStateOf("") }
    var cardHolder by remember { mutableStateOf(order.farmerName) }
    var expiry by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }

    // Shared OTP
    var otp by remember { mutableStateOf("") }

    // Receipt / Success state
    var receiptRef by remember { mutableStateOf("") }
    var receiptMethod by remember { mutableStateOf("") }
    var receiptTime by remember { mutableStateOf("") }
    var switchedToNursery by remember { mutableStateOf(false) }
    var copiedReq by remember { mutableStateOf(false) }
    var pdfBusy by remember { mutableStateOf(false) }
    var pdfNotice by remember { mutableStateOf<String?>(null) }

    val reqTag = order.requestCode.ifBlank { order.id.take(8) }
    val amountText = "₹${"%.2f".format(order.totalAmount)}"
    val upiQrPayload = remember(order, reqTag) {
        "upi://pay?pa=demo@krishinest&pn=${Uri.encode(order.nurseryName.ifBlank { "KrishiNest Nursery" })}&am=${"%.2f".format(order.totalAmount)}&cu=INR&tn=${Uri.encode(reqTag)}"
    }

    fun resetToMethod(nextTab: String = tab) {
        tab = nextTab
        phase = "instrument"
        error = null
        attempt = null
        mpin = ""
        otp = ""
        bankPassword = ""
        cvv = ""
    }

    fun startUpi(useQr: Boolean) {
        if (!useQr && !UPI_ID_REGEX.matches(upiId.trim())) {
            error = "Enter a valid UPI ID in name@bank format (e.g. farmer@okaxis)."
            return
        }
        scope.launch {
            busy = true
            error = null
            val inst = if (useQr) {
                JSONObject().put("qr", true).put("app", "UPI QR")
            } else {
                JSONObject().put("upi_id", upiId.trim()).put("app", upiApp).put("qr", false)
            }
            when (val res = onStartPayment(order.id, "upi", inst)) {
                is ApiResult.Success -> {
                    attempt = res.data
                    nextStep = res.data.nextStep.ifBlank { "mpin" }
                    mpin = ""
                    phase = "auth"
                }
                is ApiResult.Error -> error = res.message
            }
            busy = false
        }
    }

    fun startNetBanking() {
        scope.launch {
            busy = true
            error = null
            val inst = JSONObject().put("bank_name", bankName)
            when (val res = onStartPayment(order.id, "netbanking", inst)) {
                is ApiResult.Success -> {
                    attempt = res.data
                    nextStep = res.data.nextStep.ifBlank { "bank_login" }
                    bankUserId = ""
                    bankPassword = ""
                    otp = ""
                    phase = "auth"
                }
                is ApiResult.Error -> error = res.message
            }
            busy = false
        }
    }

    fun startCard() {
        val digits = cardNumber.filter(Char::isDigit)
        when {
            !luhnValid(digits) -> { error = "Enter a valid card number (Luhn check failed)."; return }
            cardHolder.trim().length < 2 -> { error = "Enter cardholder name."; return }
            !isFutureExpiry(expiry) -> { error = "Enter a valid future expiry in MM/YY format."; return }
            !cvv.trim().matches(Regex("^\\d{3,4}$")) -> { error = "Enter a valid 3 or 4 digit CVV."; return }
        }
        scope.launch {
            busy = true
            error = null
            val inst = JSONObject()
                .put("card_number", digits)
                .put("card_holder", cardHolder.trim())
                .put("expiry", expiry.trim())
                .put("cvv", cvv.trim())
            when (val res = onStartPayment(order.id, "card", inst)) {
                is ApiResult.Success -> {
                    attempt = res.data
                    nextStep = res.data.nextStep.ifBlank { "otp" }
                    otp = ""
                    cvv = ""
                    phase = "auth"
                }
                is ApiResult.Error -> error = res.message
            }
            busy = false
        }
    }

    fun authorizeStep() {
        val att = attempt ?: return
        if (nextStep == "mpin" && !mpin.matches(Regex("^\\d{4}$"))) {
            error = "Enter your 4-digit UPI MPIN."
            return
        }
        if (nextStep == "bank_login" && (bankUserId.isBlank() || bankPassword.isBlank())) {
            error = "Enter Bank User ID and demo password (demo123)."
            return
        }
        if (nextStep == "otp" && !otp.matches(Regex("^\\d{4}$"))) {
            error = "Enter the 4-digit Demo OTP (1234)."
            return
        }
        scope.launch {
            busy = true
            error = null
            val res = when (nextStep) {
                "mpin" -> onAuthorizePayment(order.id, att.attemptId, "mpin", mpin, "", "")
                "bank_login" -> onAuthorizePayment(order.id, att.attemptId, "bank_login", "", bankUserId, bankPassword)
                else -> onAuthorizePayment(order.id, att.attemptId, "otp", otp, "", "")
            }
            when (res) {
                is ApiResult.Success -> {
                    if (res.data.completed) {
                        receiptRef = res.data.paymentReference.ifBlank { res.data.attempt.transactionId }
                        receiptMethod = res.data.paymentMethod.ifBlank { tab }.uppercase()
                        receiptTime = res.data.paidAt.take(19).replace("T", " ").ifBlank { LocalDate.now().toString() }
                        switchedToNursery = false
                        phase = "success"
                    } else {
                        attempt = res.data.attempt
                        nextStep = res.data.nextStep.ifBlank { "otp" }
                        bankPassword = ""
                        otp = ""
                    }
                }
                is ApiResult.Error -> {
                    error = res.message
                    val lc = res.message.lowercase()
                    if (lc.contains("locked") || lc.contains("declined") || res.code == "payment_locked" || res.code == "payment_declined") {
                        phase = "failed"
                    }
                }
            }
            busy = false
        }
    }

    fun handleSwitchToNursery() {
        scope.launch {
            busy = true
            error = null
            when (val res = onSwitchToPayAtNursery(order.id)) {
                is ApiResult.Success -> {
                    receiptRef = "Pay at nursery"
                    receiptMethod = "PAY AT NURSERY"
                    receiptTime = LocalDate.now().toString()
                    switchedToNursery = true
                    phase = "success"
                }
                is ApiResult.Error -> error = res.message
            }
            busy = false
        }
    }

    fun handleReceiptPdf(printDirect: Boolean) {
        scope.launch {
            pdfBusy = true
            pdfNotice = null
            when (val res = onDownloadReceipt(order.id)) {
                is ApiResult.Success -> {
                    val fileName = "receipt-$reqTag.pdf"
                    val label = "Payment Receipt $reqTag"
                    if (printDirect) PrintAndShareHelper.printPdfBytes(context, label, res.data)
                    else PrintAndShareHelper.shareBytes(context, fileName, "application/pdf", res.data, label)
                    pdfNotice = "Receipt ready (${res.data.size / 1024} KB)."
                }
                is ApiResult.Error -> pdfNotice = res.message
            }
            pdfBusy = false
        }
    }

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                // Amber Demo Banner (matches web)
                Surface(color = Sun.copy(alpha = 0.22f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.WarningAmber, null, tint = Color(0xFF92400E), modifier = Modifier.size(16.dp))
                        Text(
                            stringResource(R.string.dp_banner),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF78350F),
                        )
                    }
                }

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "$reqTag · ${order.nurseryName.ifBlank { "KrishiNest Nursery" }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary,
                        )
                        Text(stringResource(R.string.dp_pay_title, amountText), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                        Text(
                            "${order.crop} (${order.quantity} ${order.unit} · ${order.plants} plants)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    IconButton(enabled = !busy, onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider(color = colors.outlineVariant)

                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    error?.let {
                        Surface(color = colors.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(it, color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }

                    when (phase) {
                        // ── PHASE 1: PAYMENT INSTRUMENT SELECTION ──
                        "instrument" -> {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = tab == "upi_qr", onClick = { tab = "upi_qr"; error = null }, leadingIcon = { Icon(Icons.Filled.QrCode2, null, Modifier.size(15.dp)) }, label = { Text(stringResource(R.string.dp_tab_qr)) })
                                FilterChip(selected = tab == "upi_id", onClick = { tab = "upi_id"; error = null }, leadingIcon = { Icon(Icons.Filled.Smartphone, null, Modifier.size(15.dp)) }, label = { Text(stringResource(R.string.dp_tab_upi)) })
                                FilterChip(selected = tab == "netbanking", onClick = { tab = "netbanking"; error = null }, leadingIcon = { Icon(Icons.Filled.AccountBalance, null, Modifier.size(15.dp)) }, label = { Text(stringResource(R.string.dp_tab_bank)) })
                                FilterChip(selected = tab == "card", onClick = { tab == "card"; error = null }, leadingIcon = { Icon(Icons.Filled.CreditCard, null, Modifier.size(15.dp)) }, label = { Text(stringResource(R.string.dp_tab_card)) })
                            }

                            when (tab) {
                                "upi_qr" -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.primaryContainer.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, colors.outlineVariant),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Surface(color = Color.White, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, colors.outlineVariant)) {
                                                QrMatrixCanvas(payload = upiQrPayload, modifier = Modifier.padding(10.dp).size(156.dp))
                                            }
                                            Text(
                                                "${order.nurseryName.ifBlank { "KrishiNest Nursery" }} · $amountText",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            )
                                            Text(
                                                "Display QR only. Tap below to enter Demo MPIN 1234.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                            Button(
                                                enabled = !busy,
                                                onClick = { startUpi(useQr = true) },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                            ) {
                                                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                                else Text(stringResource(R.string.dp_scanned_continue), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                "upi_id" -> {
                                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        UPI_APPS.forEach { app ->
                                            FilterChip(selected = upiApp == app, onClick = { upiApp = app }, label = { Text(app) })
                                        }
                                    }
                                    AppTextField(value = upiId, onValueChange = { upiId = it; error = null }, label = "UPI ID ($upiApp, e.g. farmer@okaxis)")
                                    Button(
                                        enabled = !busy,
                                        onClick = { startUpi(useQr = false) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) {
                                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                        else Text("Continue to MPIN ($amountText)", fontWeight = FontWeight.Bold)
                                    }
                                }

                                "netbanking" -> {
                                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        DEMO_BANKS.forEach { bank ->
                                            FilterChip(selected = bankName == bank, onClick = { bankName = bank }, label = { Text(bank) })
                                        }
                                    }
                                    Surface(color = colors.primaryContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            "Demo bank login: any User ID, password demo123, OTP 1234.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmeraldPrimary,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                    Button(
                                        enabled = !busy,
                                        onClick = ::startNetBanking,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) {
                                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                        else Text("Proceed to $bankName", fontWeight = FontWeight.Bold)
                                    }
                                }

                                else -> {
                                    AppTextField(
                                        value = cardNumber,
                                        onValueChange = { cardNumber = formatCardNumber(it); error = null },
                                        label = "Card number",
                                        keyboardType = KeyboardType.Number,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { cardNumber = "4111 1111 1111 1111"; expiry = "12/29"; cvv = "123"; error = null },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f),
                                        ) { Text("Fill success card", style = MaterialTheme.typography.labelSmall) }
                                        OutlinedButton(
                                            onClick = { cardNumber = "4000 0000 0000 0002"; expiry = "12/29"; cvv = "123"; error = null },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f),
                                        ) { Text("Fill decline card", color = ErrorLight, style = MaterialTheme.typography.labelSmall) }
                                    }
                                    AppTextField(value = cardHolder, onValueChange = { cardHolder = it; error = null }, label = "Cardholder name")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AppTextField(value = expiry, onValueChange = { expiry = it.take(5); error = null }, label = "Expiry (MM/YY)", modifier = Modifier.weight(1f))
                                        AppTextField(value = cvv, onValueChange = { cvv = it.filter(Char::isDigit).take(4); error = null }, label = "CVV", isPassword = true, keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                                    }
                                    Button(
                                        enabled = !busy,
                                        onClick = ::startCard,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) {
                                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                        else Text("Continue to OTP ($amountText)", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (order.status in setOf("requested", "confirmed") && order.paymentStatus != "pay_at_nursery") {
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                                TextButton(
                                    enabled = !busy,
                                    onClick = ::handleSwitchToNursery,
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                ) {
                                    Text(stringResource(R.string.dp_switch_link), color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // ── PHASE 2: AUTH STEP (MPIN + KEYPAD / BANK LOGIN / OTP) ──
                        "auth" -> {
                            Surface(
                                color = colors.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Lock, null, tint = EmeraldPrimary, modifier = Modifier.size(15.dp))
                                        Text(stringResource(R.string.dp_approve_payment), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                    }
                                    Text("Amount: $amountText · $reqTag", style = MaterialTheme.typography.bodySmall)
                                    attempt?.maskedInstrument?.takeIf { it.isNotBlank() }?.let {
                                        Text("Instrument: $it", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    }
                                }
                            }

                            when (nextStep) {
                                "mpin" -> {
                                    Text(stringResource(R.string.dp_mpin_prompt), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, EmeraldPrimary),
                                        color = colors.background,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = List(4) { i -> if (i < mpin.length) "●" else "○" }.joinToString("   "),
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace, letterSpacing = 4.sp),
                                            textAlign = TextAlign.Center,
                                            color = EmeraldPrimary,
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                        )
                                    }
                                    // 3x4 PIN Keypad matching web
                                    val keypad = listOf(
                                        listOf("1", "2", "3"),
                                        listOf("4", "5", "6"),
                                        listOf("7", "8", "9"),
                                        listOf("Clear", "0", "⌫"),
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        keypad.forEach { row ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                row.forEach { key ->
                                                    OutlinedButton(
                                                        onClick = {
                                                            error = null
                                                            when (key) {
                                                                "Clear" -> mpin = ""
                                                                "⌫" -> if (mpin.isNotEmpty()) mpin = mpin.dropLast(1)
                                                                else -> if (mpin.length < 4) mpin += key
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.weight(1f).height(46.dp),
                                                    ) {
                                                        Text(key, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                "bank_login" -> {
                                    AppTextField(value = bankUserId, onValueChange = { bankUserId = it; error = null }, label = "Bank User ID (any value)")
                                    AppTextField(value = bankPassword, onValueChange = { bankPassword = it; error = null }, label = "Demo Password (use demo123)", isPassword = true)
                                }

                                else -> {
                                    AppTextField(
                                        value = otp,
                                        onValueChange = { otp = it.filter(Char::isDigit).take(4); error = null },
                                        label = "4-digit Demo OTP (use 1234)",
                                        isPassword = true,
                                        keyboardType = KeyboardType.Number,
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(enabled = !busy, onClick = { resetToMethod(tab) }, shape = RoundedCornerShape(12.dp)) {
                                    Text(stringResource(R.string.back))
                                }
                                Button(
                                    enabled = !busy,
                                    onClick = ::authorizeStep,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                    else Text(stringResource(R.string.dp_submit), fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // ── PHASE 3: FAILED ──
                        "failed" -> {
                            Surface(color = colors.errorContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Payment unsuccessful", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ErrorLight)
                                    Text(error ?: "Transaction declined or locked after 3 failed attempts.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { resetToMethod(tab) }, shape = RoundedCornerShape(10.dp)) { Text("Retry") }
                                        OutlinedButton(onClick = { resetToMethod(if (tab == "upi_qr") "upi_id" else "upi_qr") }, shape = RoundedCornerShape(10.dp)) {
                                            Text("Another method")
                                        }
                                    }
                                }
                            }
                        }

                        // ── PHASE 4: SUCCESS + IMMEDIATE PAYMENT RECEIPT PDF DOWNLOAD ──
                        "success" -> {
                            Surface(
                                color = AccentGreen.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = AccentGreen, modifier = Modifier.size(46.dp))
                                    Text(
                                        text = if (switchedToNursery) stringResource(R.string.dp_switched_title) else stringResource(R.string.dp_success_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = EmeraldPrimary,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        "${order.crop} (${order.quantity} ${order.unit}) · $amountText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Surface(color = colors.surface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text("ReqId: $reqTag", style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                                TextButton(onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(ClipData.newPlainText("ReqId", reqTag))
                                                    copiedReq = true
                                                }) {
                                                    Icon(if (copiedReq) Icons.Filled.Check else Icons.Filled.ContentCopy, null, Modifier.size(14.dp))
                                                    Text(if (copiedReq) " Copied" else " Copy", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            Text("Nursery: ${order.nurseryName.ifBlank { "Registered Nursery" }}", style = MaterialTheme.typography.bodySmall)
                                            Text("Method: $receiptMethod", style = MaterialTheme.typography.bodySmall)
                                            Text("Ref: $receiptRef", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                            Text("Time: $receiptTime", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    pdfNotice?.let {
                                        Text(it, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                    }
                                    if (!switchedToNursery) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                enabled = !pdfBusy,
                                                onClick = { handleReceiptPdf(printDirect = false) },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                if (pdfBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                                else Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(stringResource(R.string.dp_receipt_pdf), style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                enabled = !pdfBusy,
                                                onClick = { handleReceiptPdf(printDirect = true) },
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Icon(Icons.Filled.Print, null, Modifier.size(16.dp))
                                                Text(" " + stringResource(R.string.fo_btn_print))
                                            }
                                        }
                                    }
                                    OutlinedButton(onClick = onViewRequests, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(stringResource(R.string.fm_btn_view_requests))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
