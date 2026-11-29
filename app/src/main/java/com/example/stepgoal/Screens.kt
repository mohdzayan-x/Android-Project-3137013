package com.example.stepgoal

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.stepgoal.ui.theme.CyanAccent
import com.example.stepgoal.ui.theme.DarkBackground
import com.example.stepgoal.ui.theme.DarkSurface
import com.example.stepgoal.ui.theme.TextPrimary
import com.example.stepgoal.ui.theme.TextSecondary
import kotlinx.coroutines.delay

// prefs helper so we don't keep writing the same key everywhere
object StepPrefs {
    private const val PREFS_NAME = "step_prefs"
    private const val KEY_GOAL = "daily_goal"
    private const val KEY_WEIGHT = "current_weight"
    private const val KEY_BASELINE = "step_baseline"
    private const val KEY_EXTRA_CAL = "extra_calories"
    private const val KEY_TODAY_STEPS = "today_steps"
    private const val KEY_STREAK = "current_streak"
    private const val DEFAULT_GOAL = 10_000

    fun getGoal(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_GOAL, DEFAULT_GOAL)

    fun setGoal(context: Context, goal: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_GOAL, goal)
            .apply()
    }

    fun getWeight(context: Context): Float {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getFloat(KEY_WEIGHT, 0f)
    }

    fun setWeight(context: Context, weight: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_WEIGHT, weight)
            .apply()
    }

    fun getBaseline(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_BASELINE, -1)
    }

    fun setBaseline(context: Context, baseline: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_BASELINE, baseline)
            .apply()
    }

    fun getExtraCalories(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_EXTRA_CAL, 0)
    }

    fun setExtraCalories(context: Context, cal: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_EXTRA_CAL, cal)
            .apply()
    }

    fun getTodaySteps(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_TODAY_STEPS, 0)
    }

    fun setTodaySteps(context: Context, steps: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_TODAY_STEPS, steps)
            .apply()
    }

    fun getStreak(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_STREAK, 0)
    }

    fun setStreak(context: Context, streak: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_STREAK, streak)
            .apply()
    }
}

// viewmodel so the goal and steps stay in one place
class StepViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {
    private val appContext = application.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    var dailyGoal by mutableIntStateOf(StepPrefs.getGoal(appContext))
        private set

    var stepsToday by mutableIntStateOf(StepPrefs.getTodaySteps(appContext))
        private set

    // load saved weight on start
    var currentWeight by mutableStateOf(
        StepPrefs.getWeight(appContext).takeIf { it > 0f }
    )
        private set

    var extraCalories by mutableIntStateOf(StepPrefs.getExtraCalories(appContext))
        private set

    var streak by mutableIntStateOf(StepPrefs.getStreak(appContext))
        private set

    private var baseline = StepPrefs.getBaseline(appContext)

    fun startListening() {
        // only register if we have the sensor
        stepSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val totalSteps = it.values[0].toInt()

                // set baseline on first reading of the day
                if (baseline == -1) {
                    baseline = totalSteps
                    StepPrefs.setBaseline(appContext, baseline)
                }

                // daily steps = total - baseline
                val daily = (totalSteps - baseline).coerceAtLeast(0)
                stepsToday = daily
                StepPrefs.setTodaySteps(appContext, daily) // save so it survives restart

                // simple streak check (increases once when goal is reached)
                if (daily >= dailyGoal && streak == StepPrefs.getStreak(appContext)) {
                    // only bump once per day in this simple version
                    streak += 1
                    StepPrefs.setStreak(appContext, streak)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // not used for now
    }

    fun updateGoal(newGoal: Int) {
        // don't let people put crazy numbers
        val clamped = newGoal.coerceIn(1_000, 50_000)
        dailyGoal = clamped
        StepPrefs.setGoal(appContext, clamped)
    }

    fun logWeight(weight: Float) {
        currentWeight = weight
        StepPrefs.setWeight(appContext, weight)
    }

    fun addCalories(cal: Int) {
        extraCalories += cal
        StepPrefs.setExtraCalories(appContext, extraCalories)
    }

    // call this at midnight or when you want to reset the day
    fun resetDay() {
        baseline = -1
        StepPrefs.setBaseline(appContext, -1)
        stepsToday = 0
        StepPrefs.setTodaySteps(appContext, 0)
        extraCalories = 0
        StepPrefs.setExtraCalories(appContext, 0)
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.unregisterListener(this)
    }
}

// main screen with bottom nav + fab
@Composable
fun MainScreen(viewModel: StepViewModel = viewModel()) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showWorkout by remember { mutableStateOf(false) }
    var showCalories by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    // permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startListening()
        }
    }

    // ask for permission on first launch if needed
    LaunchedEffect(Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            viewModel.startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = DarkSurface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = "Stats") },
                    label = { Text("Stats") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile") }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showMenu = true },
                containerColor = CyanAccent,
                contentColor = DarkBackground
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> HomeScreen(viewModel)
                1 -> StatsScreen(viewModel)
                2 -> ProfileScreen(
                    viewModel = viewModel,
                    onSetGoal = { showGoalDialog = true },
                    onResetDay = { viewModel.resetDay() }
                )
            }

            if (showMenu) {
                AlertDialog(
                    onDismissRequest = { showMenu = false },
                    title = { Text("Quick Actions", color = TextPrimary) },
                    text = {
                        Column {
                            Button(
                                onClick = {
                                    showMenu = false
                                    showWorkout = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Start Workout") }

                            Spacer(Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    showMenu = false
                                    showWeightDialog = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Log Weight") }

                            Spacer(Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    showMenu = false
                                    showCalories = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Track Calories") }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showMenu = false }) {
                            Text("Close")
                        }
                    },
                    containerColor = DarkSurface
                )
            }

            if (showWeightDialog) {
                WeightDialog(
                    onDismiss = { showWeightDialog = false },
                    onSave = { weight ->
                        viewModel.logWeight(weight)
                        showWeightDialog = false
                    }
                )
            }

            if (showWorkout) {
                WorkoutTimer(onClose = { showWorkout = false })
            }

            if (showCalories) {
                CaloriesDialog(
                    onDismiss = { showCalories = false },
                    onAdd = { cal ->
                        viewModel.addCalories(cal)
                        showCalories = false
                    }
                )
            }

            if (showGoalDialog) {
                GoalsScreen(
                    viewModel = viewModel,
                    onBack = { showGoalDialog = false }
                )
            }
        }
    }
}

@Composable
fun StatsScreen(viewModel: StepViewModel) {
    val weeklySteps = listOf(8200, 9500, 6100, 7200, 8800, 5400, viewModel.stepsToday)
    val average = weeklySteps.average().toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Stats", fontSize = 28.sp, color = TextPrimary)
        Spacer(Modifier.height(24.dp))

        Text("Weekly Average: $average steps", color = TextPrimary, fontSize = 18.sp)
        Spacer(Modifier.height(24.dp))

        WeeklyGraph(weeklySteps)
    }
}

@Composable
fun ProfileScreen(
    viewModel: StepViewModel,
    onSetGoal: () -> Unit,
    onResetDay: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Profile", fontSize = 28.sp, color = TextPrimary)
        Spacer(Modifier.height(32.dp))

        Text("Daily Goal: ${viewModel.dailyGoal} steps", color = TextPrimary, fontSize = 18.sp)
        Spacer(Modifier.height(12.dp))

        viewModel.currentWeight?.let {
            Text("Weight: ${String.format("%.1f", it)} kg", color = TextPrimary, fontSize = 18.sp)
            Spacer(Modifier.height(12.dp))
        }

        Text("Extra Calories: ${viewModel.extraCalories}", color = TextPrimary, fontSize = 18.sp)
        Spacer(Modifier.height(12.dp))

        Text("Current Streak: ${viewModel.streak} days", color = TextPrimary, fontSize = 18.sp)
        Spacer(Modifier.height(32.dp))

        Button(onClick = onSetGoal) {
            Text("Change Goal")
        }

        Spacer(Modifier.height(12.dp))

        Button(onClick = onResetDay) {
            Text("Reset Today")
        }
    }
}

@Composable
fun CaloriesDialog(onDismiss: () -> Unit, onAdd: (Int) -> Unit) {
    var calText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Calories", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = calText,
                onValueChange = { calText = it },
                label = { Text("Calories") }
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val cal = calText.toIntOrNull()
                if (cal != null) onAdd(cal)
            }) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        containerColor = DarkSurface
    )
}

@Composable
fun WorkoutTimer(onClose: () -> Unit) {
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(running) {
        while (running) {
            delay(1000)
            seconds++
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Workout", color = TextPrimary) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "%02d:%02d".format(seconds / 60, seconds % 60),
                    fontSize = 48.sp,
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { running = !running }) {
                    Text(if (running) "Pause" else "Resume")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Finish") }
        },
        containerColor = DarkSurface
    )
}

@Composable
fun WeightDialog(onDismiss: () -> Unit, onSave: (Float) -> Unit) {
    var weightText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Weight", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it },
                label = { Text("Weight (kg)") }
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val weight = weightText.toFloatOrNull()
                if (weight != null) onSave(weight)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        containerColor = DarkSurface
    )
}

@Composable
fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentAlignment = Alignment.Center
    ) {
        Text(title, fontSize = 24.sp, color = TextPrimary)
    }
}

@Composable
fun HomeScreen(viewModel: StepViewModel = viewModel()) {
    val context = LocalContext.current
    val steps = viewModel.stepsToday
    val goal = viewModel.dailyGoal
    val progress = (steps.toFloat() / goal).coerceIn(0f, 1f)
    val weight = viewModel.currentWeight
    val extraCal = viewModel.extraCalories
    val streak = viewModel.streak

    // rough estimates from steps + extra logged
    val kcal = (steps * 0.045).toInt() + extraCal
    val km = String.format("%.1f", steps * 0.0008)
    val minutes = (steps / 100).coerceAtLeast(1)

    // fake weekly data for now
    val weeklySteps = listOf(8200, 9500, 6100, 7200, 8800, 5400, steps)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // big circular progress for today's steps
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(220.dp)
        ) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = CyanAccent,
                strokeWidth = 14.dp,
                trackColor = DarkSurface
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Today", color = TextSecondary, fontSize = 14.sp)
                Text(
                    text = "$steps",
                    fontSize = 40.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "of $goal steps",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // show last weight if logged
        weight?.let {
            Text("Weight: ${String.format("%.1f", it)} kg", color = TextSecondary)
        }

        Spacer(Modifier.height(16.dp))

        // stats calculated from steps
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem("Streak", "$streak")
            StatItem("kcal", "$kcal")
            StatItem("km", km)
            StatItem("min", "$minutes")
        }

        Spacer(Modifier.height(24.dp))

        // share button
        Button(onClick = {
            val message = "I've walked $steps steps today! (Goal: $goal)"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share via"))
        }) {
            Text("Share Progress")
        }

        Spacer(Modifier.height(24.dp))

        // simple weekly bars
        WeeklyGraph(weeklySteps)
    }
}

@Composable
fun WeeklyGraph(steps: List<Int>) {
    val maxSteps = steps.maxOrNull() ?: 1
    val days = listOf("M", "T", "W", "T", "F", "S", "S")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkSurface, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text("This week", color = TextPrimary, fontSize = 16.sp)
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            steps.forEachIndexed { index, daySteps ->
                val barHeight = (daySteps.toFloat() / maxSteps * 100).dp
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(4.dp))
                            .background(CyanAccent)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(days[index], color = TextSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 18.sp, color = TextPrimary)
        Text(label, fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
fun GoalsScreen(
    viewModel: StepViewModel = viewModel(),
    onBack: () -> Unit
) {
    var goalText by remember { mutableStateOf(viewModel.dailyGoal.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Set Daily Goal", fontSize = 28.sp, color = TextPrimary)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = goalText,
            onValueChange = {
                goalText = it
                error = null // clear the error when they start typing again
            },
            label = { Text("Steps") },
            isError = error != null,
            supportingText = error?.let { { Text(it) } }
        )

        Spacer(Modifier.height(24.dp))

        Button(onClick = {
            val parsed = goalText.toIntOrNull()
            when {
                parsed == null -> error = "Enter a number"
                parsed < 1_000 -> error = "Minimum is 1,000 steps"
                parsed > 50_000 -> error = "Maximum is 50,000 steps"
                else -> {
                    viewModel.updateGoal(parsed)
                    onBack()
                }
            }
        }) {
            Text("Save Goal")
        }

        Spacer(Modifier.height(12.dp))
        Button(onClick = onBack) { Text("Cancel") }
    }
}

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    // just hard coded for now, will make it real later
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("History", fontSize = 28.sp, color = TextPrimary)
        Spacer(Modifier.height(16.dp))
        Text("Mon: 8,200 steps", fontSize = 18.sp, color = TextSecondary)
        Text("Tue: 9,500 steps", fontSize = 18.sp, color = TextSecondary)
        Text("Wed: 6,100 steps", fontSize = 18.sp, color = TextSecondary)
        Spacer(Modifier.height(32.dp))
        Button(onClick = onBack) { Text("Back to Home") }
    }
}