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
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Calendar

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
    private const val KEY_WEIGHT_HISTORY = "weight_history"
    private const val KEY_STREAK_UPDATED = "streak_updated_today"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"
    private const val KEY_ONBOARDING_DONE = "onboarding_done"
    private const val DEFAULT_GOAL = 10_000

    fun getGoal(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_GOAL, DEFAULT_GOAL)
    fun setGoal(context: Context, goal: Int) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_GOAL, goal).apply()
    fun getWeight(context: Context): Float =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getFloat(KEY_WEIGHT, 0f)
    fun setWeight(context: Context, weight: Float) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_WEIGHT, weight).apply()
    fun getBaseline(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_BASELINE, -1)
    fun setBaseline(context: Context, baseline: Int) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_BASELINE, baseline).apply()
    fun getExtraCalories(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_EXTRA_CAL, 0)
    fun setExtraCalories(context: Context, cal: Int) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_EXTRA_CAL, cal).apply()
    fun getTodaySteps(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_TODAY_STEPS, 0)
    fun setTodaySteps(context: Context, steps: Int) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_TODAY_STEPS, steps).apply()
    fun getStreak(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_STREAK, 0)
    fun setStreak(context: Context, streak: Int) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_STREAK, streak).apply()
    fun getLastResetDate(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LAST_RESET, "") ?: ""
    fun setLastResetDate(context: Context, date: String) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_LAST_RESET, date).apply()
    fun getHistory(context: Context): List<Int> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY, "0,0,0,0,0,0,0") ?: "0,0,0,0,0,0,0"
        return raw.split(",").map { it.toIntOrNull() ?: 0 }
    }
    fun setHistory(context: Context, history: List<Int>) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_HISTORY, history.joinToString(",")).apply()
    fun getWeightHistory(context: Context): List<Float> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_WEIGHT_HISTORY, "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split(",").mapNotNull { it.toFloatOrNull() }
    }
    fun setWeightHistory(context: Context, history: List<Float>) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_WEIGHT_HISTORY, history.joinToString(",")).apply()
    fun isStreakUpdatedToday(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_STREAK_UPDATED, false)
    fun setStreakUpdatedToday(context: Context, updated: Boolean) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_STREAK_UPDATED, updated).apply()
    fun isReminderEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_REMINDER_ENABLED, false)
    fun setReminderEnabled(context: Context, enabled: Boolean) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_REMINDER_ENABLED, enabled).apply()
    fun isOnboardingDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ONBOARDING_DONE, false)
    fun setOnboardingDone(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
    fun clearAllData(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_WEIGHT).remove(KEY_BASELINE).remove(KEY_EXTRA_CAL)
            .remove(KEY_TODAY_STEPS).remove(KEY_STREAK).remove(KEY_LAST_RESET)
            .remove(KEY_HISTORY).remove(KEY_WEIGHT_HISTORY).remove(KEY_STREAK_UPDATED).apply()
    }
}

object ReminderHelper {
    private const val CHANNEL_ID = "step_reminder"
    private const val NOTIFICATION_ID = 1001
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Step Reminders", NotificationManager.IMPORTANCE_DEFAULT)
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
    fun scheduleReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, AlarmManager.INTERVAL_DAY, pending)
    }
    fun cancelReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(pending)
    }
    fun showNotification(context: Context) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Step Goal Reminder")
            .setContentText("Don't forget to reach your step goal today!")
            .setAutoCancel(true).build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }
}

class ReminderReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) = ReminderHelper.showNotification(context)
}

class StepViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {
    private val appContext = application.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    var dailyGoal by mutableIntStateOf(StepPrefs.getGoal(appContext)); private set
    var stepsToday by mutableIntStateOf(StepPrefs.getTodaySteps(appContext)); private set
    var currentWeight by mutableStateOf(StepPrefs.getWeight(appContext).takeIf { it > 0f }); private set
    var extraCalories by mutableIntStateOf(StepPrefs.getExtraCalories(appContext)); private set
    var streak by mutableIntStateOf(StepPrefs.getStreak(appContext)); private set
    var weeklyHistory by mutableStateOf(StepPrefs.getHistory(appContext)); private set
    var weightHistory by mutableStateOf(StepPrefs.getWeightHistory(appContext)); private set
    var reminderEnabled by mutableStateOf(StepPrefs.isReminderEnabled(appContext)); private set
    var goalReachedToday by mutableStateOf(false); private set

    private var baseline = StepPrefs.getBaseline(appContext)
    private var streakAlreadyUpdated = StepPrefs.isStreakUpdatedToday(appContext)

    init {
        checkAndResetIfNewDay()
        ReminderHelper.createChannel(appContext)
    }

    fun startListening() {
        stepSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val totalSteps = it.values[0].toInt()
                if (baseline == -1) {
                    baseline = totalSteps
                    StepPrefs.setBaseline(appContext, baseline)
                }
                val daily = (totalSteps - baseline).coerceAtLeast(0)
                stepsToday = daily
                StepPrefs.setTodaySteps(appContext, daily)
                if (daily >= dailyGoal && !streakAlreadyUpdated) {
                    streak += 1
                    StepPrefs.setStreak(appContext, streak)
                    streakAlreadyUpdated = true
                    StepPrefs.setStreakUpdatedToday(appContext, true)
                    goalReachedToday = true
                    vibrate()
                }
            }
        }
    }

    private fun vibrate() {
        val vibrator = appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
        } else @Suppress("DEPRECATION") vibrator.vibrate(180)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    fun updateGoal(newGoal: Int) {
        dailyGoal = newGoal.coerceIn(1_000, 50_000)
        StepPrefs.setGoal(appContext, dailyGoal)
    }
    fun logWeight(weight: Float) {
        currentWeight = weight
        StepPrefs.setWeight(appContext, weight)
        val list = weightHistory.toMutableList().apply { add(weight); if (size > 7) removeAt(0) }
        weightHistory = list
        StepPrefs.setWeightHistory(appContext, list)
    }
    fun addCalories(cal: Int) {
        extraCalories += cal
        StepPrefs.setExtraCalories(appContext, extraCalories)
    }
    fun setReminder(enabled: Boolean) {
        reminderEnabled = enabled
        StepPrefs.setReminderEnabled(appContext, enabled)
        if (enabled) ReminderHelper.scheduleReminder(appContext) else ReminderHelper.cancelReminder(appContext)
    }
    fun resetDay() {
        val old = weeklyHistory.toMutableList()
        if (old.size >= 7) old.removeAt(0)
        old.add(stepsToday)
        while (old.size < 7) old.add(0, 0)
        weeklyHistory = old
        StepPrefs.setHistory(appContext, weeklyHistory)
        baseline = -1; StepPrefs.setBaseline(appContext, -1)
        stepsToday = 0; StepPrefs.setTodaySteps(appContext, 0)
        extraCalories = 0; StepPrefs.setExtraCalories(appContext, 0)
        streakAlreadyUpdated = false; StepPrefs.setStreakUpdatedToday(appContext, false)
        goalReachedToday = false
        StepPrefs.setLastResetDate(appContext, LocalDate.now().toString())
    }
    fun clearAllData() {
        StepPrefs.clearAllData(appContext)
        stepsToday = 0; currentWeight = null; extraCalories = 0; streak = 0
        weeklyHistory = listOf(0,0,0,0,0,0,0); weightHistory = emptyList()
        baseline = -1; streakAlreadyUpdated = false; goalReachedToday = false
    }
    fun markOnboardingDone() = StepPrefs.setOnboardingDone(appContext)
    private fun checkAndResetIfNewDay() {
        val today = LocalDate.now().toString()
        val last = StepPrefs.getLastResetDate(appContext)
        if (last.isEmpty() || last != today) resetDay()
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
    var showOnboarding by remember { mutableStateOf(!StepPrefs.isOnboardingDone(context)) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val stepLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) viewModel.startListening() }

    LaunchedEffect(Unit) {
        val hasStep = ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        if (hasStep) viewModel.startListening() else stepLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (showOnboarding) OnboardingDialog { viewModel.markOnboardingDone(); showOnboarding = false }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = DarkSurface) {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.BarChart, null) }, label = { Text("Stats") })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.Person, null) }, label = { Text("Profile") })
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showMenu = true }, containerColor = CyanAccent, contentColor = DarkBackground) { Icon(Icons.Default.Add, null) }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> HomeScreen(viewModel)
                1 -> StatsScreen(viewModel)
                2 -> ProfileScreen(viewModel, { showGoalDialog = true }, { viewModel.resetDay() }, { showClearConfirm = true })
            }
            if (showMenu) AlertDialog(onDismissRequest = { showMenu = false }, title = { Text("Quick Actions", color = TextPrimary) },
                text = { Column { Button({ showMenu = false; showWorkout = true }, Modifier.fillMaxWidth()) { Text("Start Workout") }; Spacer(Modifier.height(8.dp)); Button({ showMenu = false; showWeightDialog = true }, Modifier.fillMaxWidth()) { Text("Log Weight") }; Spacer(Modifier.height(8.dp)); Button({ showMenu = false; showCalories = true }, Modifier.fillMaxWidth()) { Text("Track Calories") } } },
                confirmButton = { TextButton({ showMenu = false }) { Text("Close") } }, containerColor = DarkSurface)
            if (showWeightDialog) WeightDialog({ showWeightDialog = false }) { viewModel.logWeight(it); showWeightDialog = false }
            if (showWorkout) WorkoutTimer { showWorkout = false }
            if (showCalories) CaloriesDialog({ showCalories = false }) { viewModel.addCalories(it); showCalories = false }
            if (showGoalDialog) GoalsScreen(viewModel) { showGoalDialog = false }
            if (showClearConfirm) AlertDialog(onDismissRequest = { showClearConfirm = false }, title = { Text("Clear all data?", color = TextPrimary) },
                text = { Text("Resets steps, weight, streak and history. Goal stays.", color = TextSecondary) },
                confirmButton = { TextButton({ viewModel.clearAllData(); showClearConfirm = false }) { Text("Clear") } },
                dismissButton = { TextButton({ showClearConfirm = false }) { Text("Cancel") } }, containerColor = DarkSurface)
        }
    }
}

@Composable
fun OnboardingDialog(onDone: () -> Unit) {
    AlertDialog(onDismissRequest = {}, title = { Text("Welcome to StepGoal", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = { Column { Text("Track steps, set goals, and see your progress.", color = TextSecondary); Spacer(Modifier.height(12.dp)); Text("• Daily step tracking", color = TextSecondary); Text("• Weight & calorie logging", color = TextSecondary); Text("• Weekly insights", color = TextSecondary) } },
        confirmButton = { TextButton(onClick = onDone) { Text("Get Started") } }, containerColor = DarkSurface)
}

@Composable
fun HomeScreen(viewModel: StepViewModel) {
    val context = LocalContext.current
    val steps = viewModel.stepsToday
    val goal = viewModel.dailyGoal
    val rawProgress = (steps.toFloat() / goal).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = rawProgress, animationSpec = tween(800), label = "progress")
    val weight = viewModel.currentWeight
    val extraCal = viewModel.extraCalories
    val streak = viewModel.streak
    val goalReached = viewModel.goalReachedToday
    val kcal = (steps * 0.045).toInt() + extraCal
    val km = String.format("%.1f", steps * 0.0008)
    val minutes = (steps / 100).coerceAtLeast(1)
    val weeklySteps = viewModel.weeklyHistory.dropLast(1) + steps
    val tips = listOf("A short walk can boost your energy.", "Consistency beats intensity.", "Take the stairs when you can.", "Walking after meals is great for you.")
    val tip = tips[LocalDate.now().dayOfYear % tips.size]

    Column(Modifier.fillMaxSize().background(DarkBackground).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(20.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
            CircularProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxSize(), color = if (goalReached) CyanAccent else CyanAccent, strokeWidth = 13.dp, trackColor = DarkSurface)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Today", color = TextSecondary, fontSize = 14.sp)
                Text("$steps", fontSize = 42.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text("of $goal", color = TextSecondary, fontSize = 14.sp)
                if (goalReached) Text("Goal reached!", color = CyanAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                else if (steps == 0) Text("Start walking!", color = CyanAccent, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        weight?.let { Text("Weight: ${String.format("%.1f", it)} kg", color = TextSecondary, fontSize = 15.sp) }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            StatItem("Streak", "$streak"); StatItem("kcal", "$kcal"); StatItem("km", km); StatItem("min", "$minutes")
        }
        Spacer(Modifier.height(14.dp))
        Text(tip, color = TextSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        Button(onClick = {
            val msg = "I've walked $steps steps today! (Goal: $goal)"
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, msg) }, "Share"))
        }, modifier = Modifier.fillMaxWidth(0.78f)) { Text("Share Progress") }
        Spacer(Modifier.height(20.dp))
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
    Column(Modifier.fillMaxSize().background(DarkBackground).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Stats", fontSize = 28.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            StatCard("Average", "$average"); StatCard("Total", "$total"); StatCard("Best Day", "$bestDay")
        }
        Spacer(Modifier.height(22.dp))
        WeeklyGraph(weeklySteps)
        if (viewModel.weightHistory.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Text("Weight History", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            WeightGraph(viewModel.weightHistory)
        }
        Spacer(Modifier.height(22.dp))
        Button(onClick = {
            val days = listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
            val csv = buildString { append("Day,Steps\n"); weeklySteps.forEachIndexed { i, s -> append("${days.getOrElse(i){"?"}},$s\n") } }
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, csv); putExtra(Intent.EXTRA_SUBJECT, "Weekly Steps") }, "Export"))
        }, modifier = Modifier.fillMaxWidth(0.85f)) { Text("Export Weekly CSV") }
    }
}

@Composable
fun WeightGraph(weights: List<Float>) {
    if (weights.isEmpty()) return
    val maxW = weights.maxOrNull() ?: 1f
    Row(Modifier.fillMaxWidth().height(70.dp), Arrangement.SpaceEvenly, Alignment.Bottom) {
        weights.forEach { w -> Box(Modifier.width(14.dp).height((w / maxW * 55).dp).clip(RoundedCornerShape(3.dp)).background(CyanAccent.copy(0.75f))) }
    }
}

@Composable
fun ProfileScreen(viewModel: StepViewModel, onSetGoal: () -> Unit, onResetDay: () -> Unit, onClearData: () -> Unit) {
    Column(Modifier.fillMaxSize().background(DarkBackground).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Profile & Settings", fontSize = 28.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(28.dp))
        Text("Daily Goal: ${viewModel.dailyGoal} steps", color = TextPrimary, fontSize = 17.sp)
        Spacer(Modifier.height(10.dp))
        viewModel.currentWeight?.let { Text("Weight: ${String.format("%.1f", it)} kg", color = TextPrimary, fontSize = 17.sp); Spacer(Modifier.height(10.dp)) }
        Text("Extra Calories: ${viewModel.extraCalories}", color = TextPrimary, fontSize = 17.sp)
        Spacer(Modifier.height(10.dp))
        Text("Current Streak: ${viewModel.streak} days", color = TextPrimary, fontSize = 17.sp)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Daily Reminder (8 PM)", color = TextPrimary, fontSize = 16.sp)
            Switch(checked = viewModel.reminderEnabled, onCheckedChange = { viewModel.setReminder(it) })
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = onSetGoal, Modifier.fillMaxWidth()) { Text("Change Goal") }
        Spacer(Modifier.height(10.dp))
        Button(onClick = onResetDay, Modifier.fillMaxWidth()) { Text("Reset Today") }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onClearData, Modifier.fillMaxWidth()) { Text("Clear All Data") }
    }
}

@Composable
fun WeeklyGraph(steps: List<Int>) {
    val maxSteps = steps.maxOrNull()?.coerceAtLeast(1) ?: 1
    val days = listOf("M","T","W","T","F","S","S")
    Column(Modifier.fillMaxWidth().background(DarkSurface, RoundedCornerShape(16.dp)).padding(16.dp)) {
        Text("This week", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(130.dp), Arrangement.SpaceEvenly, Alignment.Bottom) {
            steps.forEachIndexed { i, s ->
                val h = (s.toFloat() / maxSteps * 100).dp
                val today = i == steps.lastIndex
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Box(Modifier.width(18.dp).height(h).clip(RoundedCornerShape(5.dp)).background(if (today) CyanAccent else CyanAccent.copy(0.5f)))
                    Spacer(Modifier.height(6.dp))
                    Text(days.getOrElse(i){""}, color = if (today) TextPrimary else TextSecondary, fontSize = 12.sp, fontWeight = if (today) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 18.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
        Text(label, fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
fun StatCard(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.background(DarkSurface, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(value, fontSize = 20.sp, color = CyanAccent, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
fun CaloriesDialog(onDismiss: () -> Unit, onAdd: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add Calories", color = TextPrimary) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Calories") }) },
        confirmButton = { TextButton({ text.toIntOrNull()?.let(onAdd) }) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }, containerColor = DarkSurface)
}

@Composable
fun WorkoutTimer(onClose: () -> Unit) {
    val context = LocalContext.current
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Walk") }
    val types = listOf("Walk", "Run", "Cycle", "Other")

    var routePoints by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
    }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    val newPoint = LatLng(location.latitude, location.longitude)
                    routePoints = routePoints + newPoint
                }
            }
        }
    }

    DisposableEffect(running, hasLocationPermission) {
        if (running && hasLocationPermission) {
            val request = LocationRequest.Builder(5000L).build()
            fusedLocationClient.requestLocationUpdates(request, locationCallback, context.mainLooper)
        }
        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    LaunchedEffect(running) {
        while (running) {
            delay(1000)
            seconds++
        }
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    val cameraPositionState = rememberCameraPositionState()

    LaunchedEffect(routePoints) {
        routePoints.lastOrNull()?.let { latest ->
            cameraPositionState.position = CameraPosition.fromLatLngZoom(latest, 16f)
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text("Workout", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                    types.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent,
                                selectedLabelColor = DarkBackground
                            )
                        )
                    }
                }

                Text(
                    text = "%02d:%02d".format(seconds / 60, seconds % 60),
                    fontSize = 48.sp,
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (running) "In progress" else "Paused",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    if (hasLocationPermission) {
                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraPositionState,
                            properties = MapProperties(isMyLocationEnabled = true),
                            uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false)
                        ) {
                            if (routePoints.size >= 2) {
                                Polyline(
                                    points = routePoints,
                                    color = CyanAccent,
                                    width = 10f
                                )
                            }
                        }
                    } else {
                        Box(Modifier.fillMaxSize().background(DarkSurface), contentAlignment = Alignment.Center) {
                            Text("Location permission needed", color = TextSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { seconds = 0; running = false; routePoints = emptyList() },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = { running = !running },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (running) "Pause" else "Start",
                            color = DarkBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Finish", color = CyanAccent) }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Close") }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun WeightDialog(onDismiss: () -> Unit, onSave: (Float) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Log Weight", color = TextPrimary) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Weight (kg)") }) },
        confirmButton = { TextButton({ text.toFloatOrNull()?.let(onSave) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }, containerColor = DarkSurface)
}

@Composable
fun GoalsScreen(viewModel: StepViewModel, onBack: () -> Unit) {
    var text by remember { mutableStateOf(viewModel.dailyGoal.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(DarkBackground).padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("Set Daily Goal", fontSize = 28.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = text, onValueChange = { text = it; error = null }, label = { Text("Steps") }, isError = error != null, supportingText = error?.let { { Text(it) } })
        Spacer(Modifier.height(20.dp))
        Button(onClick = {
            val p = text.toIntOrNull()
            when { p == null -> error = "Enter a number"; p < 1000 -> error = "Minimum 1,000"; p > 50000 -> error = "Maximum 50,000"; else -> { viewModel.updateGoal(p); onBack() } }
        }) { Text("Save Goal") }
        Spacer(Modifier.height(10.dp))
        Button(onClick = onBack) { Text("Cancel") }
    }
}