package com.example.stepgoal

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.stepgoal.ui.theme.CyanAccent
import com.example.stepgoal.ui.theme.DarkBackground
import com.example.stepgoal.ui.theme.DarkSurface
import com.example.stepgoal.ui.theme.TextPrimary
import com.example.stepgoal.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Calendar

// prefs helper so we don't keep writing the same key everywhere
object StepPrefs {
    private const val PREFS_NAME = "step_prefs"
    private const val KEY_GOAL = "daily_goal"
    private const val KEY_WEIGHT = "current_weight"
    private const val KEY_BASELINE = "step_baseline"
    private const val KEY_EXTRA_CAL = "extra_calories"
    private const val KEY_TODAY_STEPS = "today_steps"
    private const val KEY_STREAK = "current_streak"
    private const val KEY_LAST_RESET = "last_reset_date"
    private const val KEY_HISTORY = "step_history"
    private const val KEY_STREAK_UPDATED = "streak_updated_today"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"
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

    fun getWeight(context: Context): Float =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getFloat(KEY_WEIGHT, 0f)

    fun setWeight(context: Context, weight: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_WEIGHT, weight)
            .apply()
    }

    fun getBaseline(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_BASELINE, -1)

    fun setBaseline(context: Context, baseline: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_BASELINE, baseline)
            .apply()
    }

    fun getExtraCalories(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_EXTRA_CAL, 0)

    fun setExtraCalories(context: Context, cal: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_EXTRA_CAL, cal)
            .apply()
    }

    fun getTodaySteps(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_TODAY_STEPS, 0)

    fun setTodaySteps(context: Context, steps: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_TODAY_STEPS, steps)
            .apply()
    }

    fun getStreak(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_STREAK, 0)

    fun setStreak(context: Context, streak: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_STREAK, streak)
            .apply()
    }

    fun getLastResetDate(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_RESET, "") ?: ""

    fun setLastResetDate(context: Context, date: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_RESET, date)
            .apply()
    }

    fun getHistory(context: Context): List<Int> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY, "0,0,0,0,0,0,0") ?: "0,0,0,0,0,0,0"
        return raw.split(",").map { it.toIntOrNull() ?: 0 }
    }

    fun setHistory(context: Context, history: List<Int>) {
        val raw = history.joinToString(",")
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HISTORY, raw)
            .apply()
    }

    fun isStreakUpdatedToday(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_STREAK_UPDATED, false)

    fun setStreakUpdatedToday(context: Context, updated: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_STREAK_UPDATED, updated)
            .apply()
    }

    fun isReminderEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REMINDER_ENABLED, false)

    fun setReminderEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REMINDER_ENABLED, enabled)
            .apply()
    }

    // clear everything except the goal
    fun clearAllData(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_WEIGHT)
            .remove(KEY_BASELINE)
            .remove(KEY_EXTRA_CAL)
            .remove(KEY_TODAY_STEPS)
            .remove(KEY_STREAK)
            .remove(KEY_LAST_RESET)
            .remove(KEY_HISTORY)
            .remove(KEY_STREAK_UPDATED)
            .apply()
    }
}

// simple reminder helper
object ReminderHelper {
    private const val CHANNEL_ID = "step_reminder"
    private const val NOTIFICATION_ID = 1001

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Step Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily step goal reminders"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // set for 8 PM every day
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun showNotification(context: Context) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Step Goal Reminder")
            .setContentText("Don't forget to reach your step goal today!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }
}

// dummy receiver – you'll need to register this in the Manifest
class ReminderReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        ReminderHelper.showNotification(context)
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

    var currentWeight by mutableStateOf(StepPrefs.getWeight(appContext).takeIf { it > 0f })
        private set

    var extraCalories by mutableIntStateOf(StepPrefs.getExtraCalories(appContext))
        private set

    var streak by mutableIntStateOf(StepPrefs.getStreak(appContext))
        private set

    var weeklyHistory by mutableStateOf(StepPrefs.getHistory(appContext))
        private set

    var reminderEnabled by mutableStateOf(StepPrefs.isReminderEnabled(appContext))
        private set

    private var baseline = StepPrefs.getBaseline(appContext)
    private var streakAlreadyUpdated = StepPrefs.isStreakUpdatedToday(appContext)

    init {
        // check if we need a new day reset when the app starts
        checkAndResetIfNewDay()
        ReminderHelper.createChannel(appContext)
    }

    fun startListening() {
        // start listening to the step sensor if the device has one
        stepSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val totalSteps = it.values[0].toInt()

                // set baseline the first time we get a reading today
                if (baseline == -1) {
                    baseline = totalSteps
                    StepPrefs.setBaseline(appContext, baseline)
                }

                // work out today's steps from the cumulative counter
                val daily = (totalSteps - baseline).coerceAtLeast(0)
                stepsToday = daily
                StepPrefs.setTodaySteps(appContext, daily) // save so it survives restart

                // only increase streak once per day when goal is reached
                if (daily >= dailyGoal && !streakAlreadyUpdated) {
                    streak += 1
                    StepPrefs.setStreak(appContext, streak)
                    streakAlreadyUpdated = true
                    StepPrefs.setStreakUpdatedToday(appContext, true)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // not needed for step counter
    }

    fun updateGoal(newGoal: Int) {
        // clamp so people can't put crazy numbers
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

    fun setReminder(enabled: Boolean) {
        reminderEnabled = enabled
        StepPrefs.setReminderEnabled(appContext, enabled)
        if (enabled) {
            ReminderHelper.scheduleReminder(appContext)
        } else {
            ReminderHelper.cancelReminder(appContext)
        }
    }

    // reset everything for a new day
    fun resetDay() {
        // shift history: drop the oldest day and add yesterday's steps
        val oldHistory = weeklyHistory.toMutableList()
        if (oldHistory.size >= 7) {
            oldHistory.removeAt(0)
        }
        oldHistory.add(stepsToday)
        // make sure we always have 7 values
        while (oldHistory.size < 7) {
            oldHistory.add(0, 0)
        }
        weeklyHistory = oldHistory
        StepPrefs.setHistory(appContext, weeklyHistory)

        baseline = -1
        StepPrefs.setBaseline(appContext, -1)
        stepsToday = 0
        StepPrefs.setTodaySteps(appContext, 0)
        extraCalories = 0
        StepPrefs.setExtraCalories(appContext, 0)

        // reset the streak flag for the new day
        streakAlreadyUpdated = false
        StepPrefs.setStreakUpdatedToday(appContext, false)

        // remember when we last reset
        StepPrefs.setLastResetDate(appContext, LocalDate.now().toString())
    }

    fun clearAllData() {
        StepPrefs.clearAllData(appContext)
        stepsToday = 0
        currentWeight = null
        extraCalories = 0
        streak = 0
        weeklyHistory = listOf(0, 0, 0, 0, 0, 0, 0)
        baseline = -1
        streakAlreadyUpdated = false
    }

    // checks if the date changed and resets if needed
    private fun checkAndResetIfNewDay() {
        val today = LocalDate.now().toString()
        val lastReset = StepPrefs.getLastResetDate(appContext)

        if (lastReset.isEmpty() || lastReset != today) {
            resetDay()
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.unregisterListener(this)
    }
}

@Composable
fun MainScreen(viewModel: StepViewModel = viewModel()) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showWorkout by remember { mutableStateOf(false) }
    var showCalories by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    // launcher for asking the activity recognition permission
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startListening()
    }

    // ask for permission when the screen first loads
    LaunchedEffect(Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) viewModel.startListening()
        else permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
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
                    onResetDay = { viewModel.resetDay() },
                    onClearData = { showClearConfirm = true }
                )
            }

            // quick actions menu
            if (showMenu) {
                AlertDialog(
                    onDismissRequest = { showMenu = false },
                    title = { Text("Quick Actions", color = TextPrimary) },
                    text = {
                        Column {
                            Button(onClick = { showMenu = false; showWorkout = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Start Workout")
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { showMenu = false; showWeightDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Log Weight")
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { showMenu = false; showCalories = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Track Calories")
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showMenu = false }) { Text("Close") } },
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

            if (showWorkout) WorkoutTimer(onClose = { showWorkout = false })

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
                GoalsScreen(viewModel = viewModel, onBack = { showGoalDialog = false })
            }

            if (showClearConfirm) {
                AlertDialog(
                    onDismissRequest = { showClearConfirm = false },
                    title = { Text("Clear all data?", color = TextPrimary) },
                    text = { Text("This will reset steps, weight, streak and history. Goal stays the same.", color = TextSecondary) },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.clearAllData()
                            showClearConfirm = false
                        }) { Text("Clear") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
                    },
                    containerColor = DarkSurface
                )
            }
        }
    }
}

@Composable
fun HomeScreen(viewModel: StepViewModel) {
    val context = LocalContext.current
    val steps = viewModel.stepsToday
    val goal = viewModel.dailyGoal
    val progress = (steps.toFloat() / goal).coerceIn(0f, 1f)
    val weight = viewModel.currentWeight
    val extraCal = viewModel.extraCalories
    val streak = viewModel.streak

    // rough estimates from steps + any extra calories logged
    val kcal = (steps * 0.045).toInt() + extraCal
    val km = String.format("%.1f", steps * 0.0008)
    val minutes = (steps / 100).coerceAtLeast(1)

    // use real history (last entry is today)
    val weeklySteps = viewModel.weeklyHistory.dropLast(1) + steps

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))

        // big circular progress for today's steps
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = CyanAccent,
                strokeWidth = 12.dp,
                trackColor = DarkSurface
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Today", color = TextSecondary, fontSize = 13.sp)
                Text(
                    text = "$steps",
                    fontSize = 38.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "of $goal",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                if (steps == 0) {
                    Text(
                        text = "Start walking!",
                        color = CyanAccent,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // show weight if the user has logged one
        weight?.let {
            Text(
                text = "Weight: ${String.format("%.1f", it)} kg",
                color = TextSecondary,
                fontSize = 15.sp
            )
        }

        Spacer(Modifier.height(18.dp))

        // small stats row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem("Streak", "$streak")
            StatItem("kcal", "$kcal")
            StatItem("km", km)
            StatItem("min", "$minutes")
        }

        Spacer(Modifier.height(18.dp))

        // share today's progress
        Button(
            onClick = {
                val message = "I've walked $steps steps today! (Goal: $goal)"
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share via"))
            },
            modifier = Modifier.fillMaxWidth(0.75f)
        ) {
            Text("Share Progress")
        }

        Spacer(Modifier.height(18.dp))

        WeeklyGraph(weeklySteps)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun StatsScreen(viewModel: StepViewModel) {
    val context = LocalContext.current
    val weeklySteps = viewModel.weeklyHistory.dropLast(1) + viewModel.stepsToday
    val average = weeklySteps.average().toInt()
    val total = weeklySteps.sum()
    val bestDay = weeklySteps.maxOrNull() ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Stats", fontSize = 26.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))

        // stats cards row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatCard("Average", "$average")
            StatCard("Total", "$total")
            StatCard("Best Day", "$bestDay")
        }

        Spacer(Modifier.height(20.dp))
        WeeklyGraph(weeklySteps)

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                val summary = buildString {
                    append("My weekly step summary:\n\n")
                    weeklySteps.forEachIndexed { index, steps ->
                        append("${days.getOrElse(index) { "?" }}: $steps steps\n")
                    }
                    append("\nAverage: $average steps")
                    append("\nTotal: $total steps")
                    append("\nBest day: $bestDay steps")
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, summary)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share weekly summary"))
            },
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            Text("Share Weekly Summary")
        }
    }
}

@Composable
fun StatCard(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(DarkSurface, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(value, fontSize = 18.sp, color = CyanAccent, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
fun ProfileScreen(
    viewModel: StepViewModel,
    onSetGoal: () -> Unit,
    onResetDay: () -> Unit,
    onClearData: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Profile & Settings", fontSize = 26.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(28.dp))

        Text("Daily Goal: ${viewModel.dailyGoal} steps", color = TextPrimary, fontSize = 17.sp)
        Spacer(Modifier.height(10.dp))

        viewModel.currentWeight?.let {
            Text("Weight: ${String.format("%.1f", it)} kg", color = TextPrimary, fontSize = 17.sp)
            Spacer(Modifier.height(10.dp))
        }

        Text("Extra Calories: ${viewModel.extraCalories}", color = TextPrimary, fontSize = 17.sp)
        Spacer(Modifier.height(10.dp))
        Text("Current Streak: ${viewModel.streak} days", color = TextPrimary, fontSize = 17.sp)
        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Daily Reminder (8 PM)", color = TextPrimary, fontSize = 16.sp)
            Switch(
                checked = viewModel.reminderEnabled,
                onCheckedChange = { viewModel.setReminder(it) }
            )
        }

        Spacer(Modifier.height(20.dp))

        Button(onClick = onSetGoal, modifier = Modifier.fillMaxWidth()) {
            Text("Change Goal")
        }
        Spacer(Modifier.height(10.dp))

        Button(onClick = onResetDay, modifier = Modifier.fillMaxWidth()) {
            Text("Reset Today")
        }
        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onClearData,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
        ) {
            Text("Clear All Data")
        }
    }
}

@Composable
fun WeeklyGraph(steps: List<Int>) {
    val maxSteps = steps.maxOrNull()?.coerceAtLeast(1) ?: 1
    // simple day labels – today is the last bar
    val days = listOf("M", "T", "W", "T", "F", "S", "S")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkSurface, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text("This week", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))

        // simple bar chart for the week
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            steps.forEachIndexed { index, daySteps ->
                val barHeight = (daySteps.toFloat() / maxSteps * 100).dp
                val isToday = index == steps.lastIndex

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isToday) CyanAccent else CyanAccent.copy(alpha = 0.55f))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = days.getOrElse(index) { "" },
                        color = if (isToday) TextPrimary else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 17.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
        Text(label, fontSize = 11.sp, color = TextSecondary)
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
                calText.toIntOrNull()?.let { onAdd(it) }
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = DarkSurface
    )
}

@Composable
fun WorkoutTimer(onClose: () -> Unit) {
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(true) }

    // simple timer that counts up while running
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
        confirmButton = { TextButton(onClick = onClose) { Text("Finish") } },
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
                weightText.toFloatOrNull()?.let { onSave(it) }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = DarkSurface
    )
}

@Composable
fun GoalsScreen(viewModel: StepViewModel, onBack: () -> Unit) {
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
        Text("Set Daily Goal", fontSize = 26.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = goalText,
            onValueChange = { goalText = it; error = null }, // clear error when they type
            label = { Text("Steps") },
            isError = error != null,
            supportingText = error?.let { { Text(it) } }
        )

        Spacer(Modifier.height(20.dp))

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
        }) { Text("Save Goal") }

        Spacer(Modifier.height(10.dp))
        Button(onClick = onBack) { Text("Cancel") }
    }
}