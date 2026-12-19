package com.medical.dosely.ui.screens.scanner

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medical.dosely.BuildConfig
import com.medical.dosely.data.mapper.toEnumOrDefault
import com.medical.dosely.data.remote.*
import com.medical.dosely.data.repository.HomeRepository
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyTextField
import com.medical.dosely.ui.components.PillIcon
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.theme.DoselyColors
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private val Ink = DoselyColors.PrimaryText
private val Cream = DoselyColors.Neutral
private val FieldFill = Color(0xFFFFF8EE)
private val Pill = RoundedCornerShape(28.dp)
private val pillColors = mapOf("blue" to Color(0xFF7FA8D9), "red" to Color(0xFFF87472),
    "green" to Color(0xFF9BBD62), "yellow" to Color(0xFFE8C45A))

@Composable
fun ScanScreen(onSaved: () -> Unit) {
    var draft by remember { mutableStateOf<LabelScan?>(null) }
    val current = draft
    if (current == null) StartView { draft = it }
    else {
        BackHandler { draft = null }
        ResultSheet(current, onSaved)
    }
}

@Composable
private fun StartView(onResult: (LabelScan) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Point at the pharmacy label") }
    var busy by remember { mutableStateOf(false) }
    fun read(uri: Uri) {
        scope.launch {
            busy = true
            message = "Reading label..."
            try {
                val scan = LabelScanner.scan(context, uri)
                if (scan.name == null) message = "No medicine label found. Try another photo."
                else onResult(scan)
            } catch (e: Exception) {
                Log.e("LabelScan", "Failed", e)
                message = "Couldn't scan right now. Please try again."
            }
            busy = false
            if (uri.scheme == "file") uri.path?.let { File(it).delete() }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) read(uri)
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF55463C)).statusBarsPadding().imePadding()) {
        CameraView(message, busy, modifier = Modifier.weight(1f).fillMaxWidth(), onPhoto = { read(it) },
            onAlbum = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
        Column(
            Modifier.fillMaxWidth().background(Cream, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Or search for it", Modifier.align(Alignment.CenterHorizontally), fontWeight = FontWeight.Bold)
            DoselyTextField(search, { search = it }, "Medicine Name", "Medicine Name", Modifier.fillMaxWidth())
            if (search.isNotBlank()) DoselyButton("CONTINUE", enabled = !busy, type = DoselyButtonType.Ping,
                onClick = { onResult(LabelScan(name = search.trim())) })
        }
    }
}

@Composable
private fun ResultSheet(scan: LabelScan, onSaved: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(scan.name.orEmpty()) }
    var strength by remember { mutableStateOf(scan.strength.orEmpty()) }
    var form by remember { mutableStateOf(scan.form.orEmpty()) }
    var instructions by remember { mutableStateOf(scan.instructions.orEmpty()) }
    var shape by remember { mutableStateOf("tablet") }
    var color by remember { mutableStateOf("blue") }
    var menu by remember { mutableStateOf(false) }
    var days by remember { mutableStateOf((1..7).toSet()) }
    var times by remember { mutableStateOf(listOf<LocalTime>()) }
    var end by remember { mutableStateOf<LocalDate?>(null) }
    var expiry by remember { mutableStateOf<LocalDate?>(null) }
    var stock by remember { mutableIntStateOf(scan.quantity ?: 0) }
    var perDose by remember { mutableStateOf("1") }
    var alert by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun pickDate(onPick: (LocalDate) -> Unit) {
        val now = LocalDate.now()
        DatePickerDialog(context, { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d)) },
            now.year, now.monthValue - 1, now.dayOfMonth).show()
    }

    fun save() {
        val amount = perDose.toDoubleOrNull()
        if (name.isBlank() || days.isEmpty() || times.isEmpty() || amount == null || amount <= 0) {
            error = "Add a name, at least one day and time, and a valid amount."
            return
        }
        saving = true
        scope.launch {
            try {
                val supabase = SupabaseClientProvider.client
                val repository = HomeRepository(provideSupabaseApi(
                    BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY
                ) { supabase.auth.currentAccessTokenOrNull() })
                val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
                val profileId = repository.getProfileIdForUser(userId) ?: error("No profile")
                repository.addMedication(
                    MedicationInsert(profileId, name.trim(), strength.trim(), shape, color,
                        instructions.trim(), form.trim(), stock, amount,
                        expiry?.toString(), if (alert) 7 else null),
                    days.sorted(), times, end)
                runCatching { repository.generateDoses(profileId, LocalDate.now(), ZoneId.systemDefault()) }
                onSaved()
            } catch (e: Exception) {
                Log.e("SaveMedicine", "Failed", e)
                error = if (e is IllegalStateException) e.message.orEmpty() else "Couldn't save. Check your connection and try again."
                saving = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Cream).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp)
            .background(DoselyColors.SecondaryText, Pill))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box {
                PillIcon(
                    shape.toEnumOrDefault(PillShape.TABLET),
                    color.toEnumOrDefault(PillColor.BLUE),
                    Modifier.clickable { menu = true }
                )
                DropdownMenu(menu, { menu = false }) {
                    listOf("tablet", "capsule", "lozenge").forEach {
                        DropdownMenuItem({ Text(it) }, { shape = it; menu = false })
                    }
                    HorizontalDivider()
                    pillColors.keys.forEach {
                        DropdownMenuItem({ Text(it) }, { color = it; menu = false })
                    }
                }
            }
            Field("MEDICINE NAME", name, Modifier.weight(1f)) { name = it }
        }
        scan.instructions?.let {
            Card(FieldFill) {
                Label("READ FROM LABEL, PLEASE CHECK")
                Text("“$it”", fontSize = 14.sp)
            }
        }
        Card {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("STRENGTH", strength, Modifier.weight(1f)) { strength = it }
                Field("FORM", form, Modifier.weight(1f)) { form = it }
            }
            Field("INSTRUCTIONS", instructions) { instructions = it }
        }
        Card {
            Label(if (days.size == 7) "SCHEDULE · EVERY DAY" else "SCHEDULE")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                "MTWTFSS".forEachIndexed { i, letter ->
                    val on = i + 1 in days
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape)
                        .background(if (on) Ink else FieldFill)
                        .clickable { days = if (on) days - (i + 1) else days + (i + 1) },
                        contentAlignment = Alignment.Center) {
                        Text("$letter", color = if (on) Color.White else Ink, fontWeight = FontWeight.Bold)
                    }
                }
            }
            scan.timesPerDay?.let { Text("Label suggests $it time(s) a day", fontSize = 12.sp) }
            times.forEachIndexed { i, t ->
                Picker("TIME ${i + 1} (tap to remove)", "$t") { times = times - t }
            }
            DoselyButton("+ ADD TIME", type = DoselyButtonType.Outline, onClick = {
                TimePickerDialog(context, { _, h, m ->
                    times = (times + LocalTime.of(h, m)).distinct().sorted()
                }, 8, 0, false).show()
            })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Picker("START", "Today", Modifier.weight(1f)) {}
                Picker("END (OPTIONAL)", end?.toString() ?: "None", Modifier.weight(1f)) { pickDate { end = it } }
            }
        }
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Label("STOCK TO ADD")
                    val perDay = (perDose.toDoubleOrNull() ?: 0.0) * times.size * days.size / 7
                    if (perDay > 0) Text("~${(stock / perDay).toInt()} days supply", fontSize = 13.sp)
                }
                Row(Modifier.border(1.5.dp, Ink, Pill), verticalAlignment = Alignment.CenterVertically) {
                    Step("−") { if (stock > 0) stock-- }
                    Text("$stock", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Step("+") { stock++ }
                }
            }
            Field("AMOUNT PER DOSE", perDose) { perDose = it }
            Picker("EXPIRY (OPTIONAL)", expiry?.toString() ?: "Not set") { pickDate { expiry = it } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Alert me when 7 days left", Modifier.weight(1f), fontSize = 13.sp)
                Switch(alert, { alert = it }, colors = SwitchDefaults.colors(
                    checkedTrackColor = DoselyColors.PingDark, checkedThumbColor = Cream))
            }
        }
        FoodSafetyCard(name)
        if (error.isNotEmpty()) Text(error, color = DoselyColors.TertiaryDark)
        DoselyButton("SET REMINDER & ADD TO STOCK", type = DoselyButtonType.Ping, enabled = !saving,
            onClick = { save() })
        Text("AI can misread labels. Not a substitute for medical advice.",
            Modifier.fillMaxWidth(), fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FoodSafetyCard(medicine: String) {
    var lines by remember { mutableStateOf(listOf("Checking...")) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(medicine, retry) {
        failed = false
        lines = listOf("Checking...")
        if (medicine.isBlank()) {
            lines = listOf("Enter a medicine name to check.")
            return@LaunchedEffect
        }
        delay(1200)

        for (attempt in 1..3) {
            try {
                val result = LabelScanner.checkFood(medicine.trim())
                lines = when {
                    !result.known -> listOf("Couldn't check this medicine.")
                    result.warnings.isEmpty() -> listOf("AI found no common food or drink interactions.")
                    else -> result.warnings
                }
                return@LaunchedEffect
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("FoodCheck", "Attempt $attempt failed", e)
                if (attempt < 3) {
                    lines = listOf("AI is busy. Retrying...")
                    delay(attempt * 3000L)
                }
            }
        }
        lines = listOf("Couldn't check right now.")
        failed = true
    }

    Card {
        Text("AI safety check · food and drink", fontWeight = FontWeight.Bold)
        lines.forEach { Text("• $it", fontSize = 13.sp) }
        if (failed) TextButton(onClick = { retry++ }) {
            Text("Try again", color = DoselyColors.PrimaryText, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = Color(0xFFC9A48C))
        Text("Warning: AI can be inaccurate. Confirm with your pharmacist.",
            fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Card(fill: Color = DoselyColors.SecondaryText, content: @Composable ColumnScope.() -> Unit) =
    Surface(color = fill, shape = RoundedCornerShape(16.dp), shadowElevation = 3.dp) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content)
    }

@Composable
private fun Label(text: String) = Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold)

private val box = Modifier.fillMaxWidth().height(44.dp)
    .background(FieldFill, RoundedCornerShape(10.dp))
    .border(1.dp, Color(0xFF8A7568), RoundedCornerShape(10.dp))

@Composable
private fun Field(label: String, value: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Label(label)
        BasicTextField(value, onChange, singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
            decorationBox = { inner ->
                Box(box.padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) { inner() }
            })
    }

@Composable
private fun Picker(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Label(label)
        Box(box.clickable(onClick = onClick).padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart) { Text(value, fontSize = 15.sp) }
    }

@Composable
private fun Step(symbol: String, onClick: () -> Unit) =
    TextButton(onClick, Modifier.width(44.dp), contentPadding = PaddingValues(0.dp)) {
        Text(symbol, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
