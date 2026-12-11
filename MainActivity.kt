package com.example.gymtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val Bg = Color(0xFF0B0F14)
private val Panel = Color(0xFF151C25)
private val Blue = Color(0xFF4388FF)
private val Muted = Color(0xFF9AA8B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("gym_tracker", MODE_PRIVATE)
        setContent {
            var workouts by remember { mutableStateOf(loadWorkouts(prefs.getString("data", "[]") ?: "[]")) }
            var plans by remember { mutableStateOf(loadPlans(prefs.getString("plans", "[]") ?: "[]")) }
            var tab by remember { mutableStateOf(0) }
            var showAdd by remember { mutableStateOf(false) }
            MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Bg, surface = Panel)) {
                Surface(Modifier.fillMaxSize(), color = Bg) {
                    Column(Modifier.fillMaxSize()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("GYM TRACKER", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                Text(listOf("Dashboard", "Calendario", "Storico", "Schede")[tab], color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            }
                            Surface(color = Panel, shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.FitnessCenter, null, tint = Blue, modifier = Modifier.padding(12.dp)) }
                        }
                        when (tab) {
                            0 -> Dashboard(workouts, onAdd = { showAdd = true }, onCalendar = { tab = 1 })
                            1 -> CalendarScreen(workouts)
                            2 -> HistoryScreen(workouts)
                            else -> PlansScreen(plans, onSave = { updated -> plans = updated; prefs.edit().putString("plans", savePlans(updated)).apply() })
                        }
                        Spacer(Modifier.weight(1f))
                        NavigationBar(containerColor = Panel) {
                            NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
                            NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.CalendarMonth, null) }, label = { Text("Calendario") })
                            NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.History, null) }, label = { Text("Storico") })
                            NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.Bookmark, null) }, label = { Text("Schede") })
                        }
                    }
                    if (showAdd) AddWorkoutDialog(plans = plans, onDismiss = { showAdd = false }, onSave = { w ->
                        workouts = (workouts + w).sortedByDescending { it.date }
                        prefs.edit().putString("data", saveWorkouts(workouts)).apply()
                        showAdd = false
                    })
                }
            }
        }
    }
}

data class SetEntry(val reps: String = "10", val kg: String = "")
data class Exercise(val name: String, val sets: List<SetEntry>)
data class Workout(val date: String, val time: String, val duration: String, val place: String, val exercises: List<Exercise>)
data class WorkoutPlan(val name: String, val exercises: List<Exercise>)

@Composable
fun Dashboard(workouts: List<Workout>, onAdd: () -> Unit, onCalendar: () -> Unit) {
    val now = LocalDate.now().toString()
    val today = workouts.filter { it.date == now }
    val minutes = workouts.sumOf { it.duration.toIntOrNull() ?: 0 }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("ALLENAMENTI", workouts.size.toString(), Modifier.weight(1f))
            StatCard("TEMPO TOTALE", "${minutes / 60}h ${minutes % 60}m", Modifier.weight(1f))
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pronto ad allenarti?", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Registra esercizi, serie, ripetizioni e carichi.", color = Muted)
                Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Nuovo allenamento") }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Allenamenti recenti", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onCalendar) { Text("Calendario") }
        }
        if (workouts.isEmpty()) EmptyState("Ancora nessun allenamento", "Aggiungi il tuo primo allenamento per iniziare.")
        workouts.take(3).forEach { WorkoutCard(it) }
        if (today.isNotEmpty()) Text("Oggi hai registrato ${today.size} allenamento/i.", color = Muted)
    }
}

@Composable fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(17.dp)) { Column(Modifier.padding(16.dp)) { Text(label, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp)); Text(value, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold) } }
}

@Composable fun WorkoutCard(w: Workout) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(w.date, color = Color.White, fontWeight = FontWeight.Bold); Text("${w.time} · ${w.duration} min", color = Blue, fontSize = 12.sp) }
            Text(w.place.ifBlank { "Luogo non specificato" }, color = Muted, fontSize = 12.sp)
            Text("${w.exercises.size} esercizi · ${w.exercises.sumOf { it.sets.size }} serie", color = Color.White)
            w.exercises.take(3).forEach { Text("• ${it.name}: ${it.sets.joinToString { s -> "${s.reps} rep${if (s.kg.isNotBlank()) " · ${s.kg} kg" else ""}" }}", color = Muted, fontSize = 12.sp) }
        }
    }
}

@Composable fun CalendarScreen(workouts: List<Workout>) {
    var month by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1)) }
    val days = month.lengthOfMonth()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹") }
                    Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = Color.White, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { month = month.plusMonths(1) }) { Text("›") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { listOf("L", "M", "M", "G", "V", "S", "D").forEach { Text(it, color = Muted, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
                val offset = month.dayOfWeek.value - 1
                val cells = (0 until offset).map { "" } + (1..days).map { it.toString() }
                cells.chunked(7).forEach { week -> Row(Modifier.fillMaxWidth()) { week.forEach { day ->
                    val key = if (day.isNotBlank()) month.withDayOfMonth(day.toInt()).toString() else ""
                    val has = workouts.any { it.date == key }
                    Box(Modifier.weight(1f).padding(3.dp).aspectRatio(1f).background(if (has) Blue.copy(alpha = .22f) else Color.Transparent, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(day, color = if (has) Color.White else Muted); if (has) Box(Modifier.size(5.dp).background(Blue, RoundedCornerShape(50))) } }
                } } }
            }
        }
        Text("Allenamenti del mese", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        val monthWorkouts = workouts.filter { it.date.startsWith(month.toString().take(7)) }
        if (monthWorkouts.isEmpty()) EmptyState("Nessun allenamento", "I tuoi allenamenti appariranno qui.") else monthWorkouts.forEach { WorkoutCard(it) }
    }
}

@Composable fun HistoryScreen(workouts: List<Workout>) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tutti i tuoi allenamenti", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (workouts.isEmpty()) EmptyState("Storico vuoto", "Gli allenamenti salvati compariranno qui.") else workouts.forEach { WorkoutCard(it) }
    }
}

@Composable fun EmptyState(title: String, subtitle: String) { Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(title, color = Color.White, fontWeight = FontWeight.Bold); Text(subtitle, color = Muted, fontSize = 12.sp) } } }

@Composable fun PlansScreen(plans: List<WorkoutPlan>, onSave: (List<WorkoutPlan>) -> Unit) {
    var showCreate by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Le tue schede", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Crea una routine una volta e riutilizzala in ogni allenamento.", color = Muted, fontSize = 13.sp)
        Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Crea nuova scheda") }
        if (plans.isEmpty()) EmptyState("Nessuna scheda salvata", "Crea una scheda da zero con i tuoi esercizi e le serie.")
        plans.forEachIndexed { index, plan ->
            Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(plan.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        TextButton(onClick = { onSave(plans.filterIndexed { i, _ -> i != index }) }) { Text("Elimina", color = Color(0xFFFF7777)) }
                    }
                    Text("${plan.exercises.size} esercizi · ${plan.exercises.sumOf { it.sets.size }} serie", color = Blue, fontSize = 12.sp)
                    plan.exercises.forEach { e -> Text("• ${e.name}: ${e.sets.joinToString { "${it.reps} rep${if (it.kg.isNotBlank()) " · ${it.kg} kg" else ""}" }}", color = Muted, fontSize = 12.sp) }
                }
            }
        }
    }
    if (showCreate) CreatePlanDialog(onDismiss = { showCreate = false }, onCreate = { plan -> onSave(plans + plan); showCreate = false })
}

@Composable fun CreatePlanDialog(onDismiss: () -> Unit, onCreate: (WorkoutPlan) -> Unit) {
    var planName by remember { mutableStateOf("") }
    var exerciseName by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("10") }
    var kg by remember { mutableStateOf("") }
    var setCount by remember { mutableStateOf("3") }
    var exercises by remember { mutableStateOf(listOf<Exercise>()) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Panel, title = { Text("Crea scheda", color = Color.White) }, text = {
        Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Field("Nome scheda", planName, { planName = it }, placeholder = "Es. Full Body A")
            HorizontalDivider(color = Color.DarkGray)
            Text("ESERCIZI DELLA SCHEDA", color = Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            exercises.forEachIndexed { i, e ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${e.name} · ${e.sets.size}×${e.sets.firstOrNull()?.reps ?: "10"} · ${e.sets.firstOrNull()?.kg ?: "-"} kg", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { exercises = exercises.filterIndexed { j, _ -> j != i } }) { Text("×") }
                }
            }
            Field("Nome esercizio", exerciseName, { exerciseName = it }, placeholder = "Es. Chest press")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Serie", setCount, { setCount = it }, Modifier.weight(1f), true)
                Field("Ripetizioni", reps, { reps = it }, Modifier.weight(1f), true)
                Field("Kg", kg, { kg = it }, Modifier.weight(1f), true)
            }
            OutlinedButton(onClick = { val n = setCount.toIntOrNull() ?: 0; if (exerciseName.isNotBlank() && n in 1..20) { exercises = exercises + Exercise(exerciseName.trim(), List(n) { SetEntry(reps, kg) }); exerciseName = "" } }, modifier = Modifier.fillMaxWidth()) { Text("+ Aggiungi esercizio alla scheda") }
        }
    }, confirmButton = { Button(onClick = { if (planName.isNotBlank() && exercises.isNotEmpty()) onCreate(WorkoutPlan(planName.trim(), exercises)) }, enabled = planName.isNotBlank() && exercises.isNotEmpty()) { Text("Salva scheda") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } })
}

@Composable fun AddWorkoutDialog(plans: List<WorkoutPlan>, onDismiss: () -> Unit, onSave: (Workout) -> Unit) {
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var time by remember { mutableStateOf(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))) }
    var duration by remember { mutableStateOf("60") }
    var place by remember { mutableStateOf("") }
    var exerciseName by remember { mutableStateOf("") }
    var exercises by remember { mutableStateOf(listOf<Exercise>()) }
    var reps by remember { mutableStateOf("10") }
    var kg by remember { mutableStateOf("") }
    var sets by remember { mutableStateOf(listOf(SetEntry())) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Panel, title = { Text("Nuovo allenamento", color = Color.White) }, text = {
        Column(Modifier.heightIn(max = 570.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Field("Data (AAAA-MM-GG)", date, { date = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Field("Ora", time, { time = it }, Modifier.weight(1f)); Field("Durata (min)", duration, { duration = it }, Modifier.weight(1f), true) }
            Field("Luogo", place, { place = it }, placeholder = "Es. Palestra")
            HorizontalDivider(color = Color.DarkGray)
            if (plans.isNotEmpty()) {
                Text("USA UNA SCHEDA SALVATA", color = Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                plans.forEach { plan -> OutlinedButton(onClick = { exercises = plan.exercises.map { e -> e.copy(sets = e.sets.map { it.copy() }) } }, modifier = Modifier.fillMaxWidth()) { Text("${plan.name} · ${plan.exercises.size} esercizi") } }
            }
            Text("ESERCIZI", color = Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            exercises.forEach { Text("✓ ${it.name} · ${it.sets.size} serie", color = Color.White, fontSize = 13.sp) }
            Field("Nome esercizio", exerciseName, { exerciseName = it }, placeholder = "Es. Chest press")
            Text("Serie", color = Muted, fontSize = 12.sp)
            sets.forEachIndexed { index, set ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${index + 1}.", color = Muted)
                    OutlinedTextField(set.reps, { v -> sets = sets.toMutableList().also { it[index] = it[index].copy(reps = v) } }, modifier = Modifier.weight(1f), label = { Text("Rip.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(set.kg, { v -> sets = sets.toMutableList().also { it[index] = it[index].copy(kg = v) } }, modifier = Modifier.weight(1f), label = { Text("Kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    TextButton(onClick = { if (sets.size > 1) sets = sets.filterIndexed { i, _ -> i != index } }) { Text("×") }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { sets = sets + SetEntry() }, modifier = Modifier.weight(1f)) { Text("+ Serie") }
                Button(onClick = { if (exerciseName.isNotBlank()) { exercises = exercises + Exercise(exerciseName.trim(), sets); exerciseName = ""; sets = listOf(SetEntry()) } }, modifier = Modifier.weight(1f)) { Text("Aggiungi esercizio") }
            }
        }
    }, confirmButton = { Button(onClick = { if (exercises.isNotEmpty() && runCatching { LocalDate.parse(date) }.isSuccess && runCatching { LocalTime.parse(time) }.isSuccess) onSave(Workout(date, time, duration, place, exercises)) }, enabled = exercises.isNotEmpty()) { Text("Salva") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } })
}

@Composable fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), numeric: Boolean = false, placeholder: String = "") {
    OutlinedTextField(value, onChange, modifier = modifier, label = { Text(label) }, placeholder = { if (placeholder.isNotBlank()) Text(placeholder) }, singleLine = true, keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default)
}

fun saveWorkouts(items: List<Workout>): String {
    val arr = JSONArray()
    items.forEach { w ->
        val obj = JSONObject().put("date", w.date).put("time", w.time).put("duration", w.duration).put("place", w.place)
        val ex = JSONArray(); w.exercises.forEach { e -> val eo = JSONObject().put("name", e.name); val ss = JSONArray(); e.sets.forEach { ss.put(JSONObject().put("reps", it.reps).put("kg", it.kg)) }; eo.put("sets", ss); ex.put(eo) }; obj.put("exercises", ex); arr.put(obj)
    }
    return arr.toString()
}
fun loadWorkouts(raw: String): List<Workout> = runCatching {
    val arr = JSONArray(raw); (0 until arr.length()).map { i -> val o = arr.getJSONObject(i); val ex = o.getJSONArray("exercises"); Workout(o.getString("date"), o.getString("time"), o.getString("duration"), o.optString("place"), (0 until ex.length()).map { j -> val e = ex.getJSONObject(j); val ss = e.getJSONArray("sets"); Exercise(e.getString("name"), (0 until ss.length()).map { k -> val s = ss.getJSONObject(k); SetEntry(s.getString("reps"), s.getString("kg")) }) }) }
}.getOrDefault(emptyList())


fun savePlans(items: List<WorkoutPlan>): String {
    val arr = JSONArray()
    items.forEach { p ->
        val obj = JSONObject().put("name", p.name)
        val ex = JSONArray()
        p.exercises.forEach { e ->
            val eo = JSONObject().put("name", e.name)
            val ss = JSONArray(); e.sets.forEach { ss.put(JSONObject().put("reps", it.reps).put("kg", it.kg)) }
            eo.put("sets", ss); ex.put(eo)
        }
        obj.put("exercises", ex); arr.put(obj)
    }
    return arr.toString()
}

fun loadPlans(raw: String): List<WorkoutPlan> = runCatching {
    val arr = JSONArray(raw)
    (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i); val ex = o.getJSONArray("exercises")
        WorkoutPlan(o.getString("name"), (0 until ex.length()).map { j ->
            val e = ex.getJSONObject(j); val ss = e.getJSONArray("sets")
            Exercise(e.getString("name"), (0 until ss.length()).map { k -> val set = ss.getJSONObject(k); SetEntry(set.getString("reps"), set.getString("kg")) })
        })
    }
}.getOrDefault(emptyList())
