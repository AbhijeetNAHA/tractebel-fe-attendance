package com.tractebel.feattendance

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.*

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.UUID

class MainActivity : ComponentActivity() {

    private var projectCode = ""
    private var selectedFE = ""

    private var activeAttendance: AttendanceEntity? = null

    private var pendingAction = ""
    private var busy = false

    private val database by lazy {
        AttendanceDatabase.getDatabase(this)
    }

    // DEMO DATA ONLY

    private val demoProjects = mapOf(
        "DEMO001" to listOf(
            "Select Field Engineer",
            "Demo Engineer 1",
            "Demo Engineer 2",
            "Demo Engineer 3"
        ),
        "DEMO002" to listOf(
            "Select Field Engineer",
            "Demo Engineer 4",
            "Demo Engineer 5"
        )
    )

    // LOCATION PERMISSION

    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val fine = permissions[
                Manifest.permission.ACCESS_FINE_LOCATION
            ] == true

            val coarse = permissions[
                Manifest.permission.ACCESS_COARSE_LOCATION
            ] == true

            if (fine || coarse) {
                if (pendingAction == "CHECK_IN") {
                    openSelfieCamera()
                }
            } else {
                pendingAction = ""
                showMessage("Location permission required")
            }
        }

    // SELFIE RESULT

    private val selfieLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode != Activity.RESULT_OK) {
                pendingAction = ""
                showMessage("Selfie cancelled")
                return@registerForActivityResult
            }

            val path = result.data
                ?.getStringExtra("selfie_path")

            if (path.isNullOrBlank()) {
                pendingAction = ""
                showMessage("Selfie not received")
                return@registerForActivityResult
            }

            if (busy) return@registerForActivityResult

            val action = pendingAction
            pendingAction = ""
            busy = true

            lifecycleScope.launch {

                try {

                    val savedPath = withContext(Dispatchers.IO) {
                        preserveSelfie(path)
                    }

                    when (action) {

                        "CHECK_IN" -> performCheckIn(savedPath)

                        "CHECK_OUT" -> performCheckOut(savedPath)

                        else -> {
                            withContext(Dispatchers.IO) {
                                File(savedPath).delete()
                            }
                        }
                    }

                } catch (e: Exception) {

                    showMessage(
                        "Attendance error: ${e.message}"
                    )

                } finally {
                    busy = false
                }
            }
        }

    // APPLICATION START

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoreAttendance()
    }

    // RESTORE ATTENDANCE

    private fun restoreAttendance() {

        lifecycleScope.launch {

            try {

                val attendance = withContext(Dispatchers.IO) {
                    database.attendanceDao()
                        .getActiveAttendance()
                }

                activeAttendance = attendance

                if (attendance != null) {

                    projectCode = attendance.projectCode
                    selectedFE = attendance.feName

                    showAttendanceDashboard()

                } else {
                    showLoginScreen()
                }

            } catch (e: Exception) {

                showMessage("Unable to restore attendance")
                showLoginScreen()
            }
        }
    }

    // UI HELPERS

    private fun dp(value: Int): Int {
        return AppStyle.dp(this, value)
    }

    private fun createLayout(): LinearLayout {

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(AppStyle.BACKGROUND)

            setPadding(
                dp(18),
                dp(16),
                dp(18),
                dp(28)
            )
        }
    }

    private fun display(layout: LinearLayout) {

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(AppStyle.BACKGROUND)
        }

        scroll.addView(layout)
        setContentView(scroll)
    }

    private fun addSpace(
        layout: LinearLayout,
        height: Int = 14
    ) {

        layout.addView(
            View(this),
            LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        )
    }

    private fun addHeader(
        layout: LinearLayout,
        heading: String,
        subtitle: String
    ) {

        val header = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            background = AppStyle.roundedBackground(
                this@MainActivity,
                AppStyle.NAVY,
                20
            )

            setPadding(
                dp(22),
                dp(24),
                dp(22),
                dp(24)
            )
        }

        header.addView(TextView(this).apply {
            text = "TRACTEBEL"
            textSize = 14f
            letterSpacing = 0.15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })

        header.addView(TextView(this).apply {
            text = heading
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, dp(10), 0, dp(6))
        })

        header.addView(TextView(this).apply {
            text = subtitle
            textSize = 14f
            setTextColor(Color.rgb(210, 225, 245))
        })

        layout.addView(header)
        addSpace(layout, 18)
    }

    private fun createCard(): LinearLayout {

        return LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            background = AppStyle.roundedBackground(
                this@MainActivity,
                Color.WHITE,
                18
            )

            elevation = dp(3).toFloat()

            setPadding(
                dp(18),
                dp(18),
                dp(18),
                dp(18)
            )
        }
    }

    private fun addCard(
        layout: LinearLayout,
        card: LinearLayout
    ) {

        layout.addView(
            card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        addSpace(layout, 16)
    }

    private fun label(textValue: String): TextView {

        return TextView(this).apply {
            text = textValue
            textSize = 14f
            setTextColor(AppStyle.MUTED)
            setPadding(0, dp(7), 0, dp(5))
        }
    }

    private fun value(textValue: String): TextView {

        return TextView(this).apply {
            text = textValue
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(AppStyle.TEXT)
            setPadding(0, 0, 0, dp(9))
        }
    }

    private fun styledButton(
        title: String,
        color: Int
    ): Button {

        return Button(this).apply {
            text = title
            AppStyle.styleButton(this, color)
        }
    }

    private fun addButton(
        layout: LinearLayout,
        button: Button
    ) {

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(56)
        )

        params.bottomMargin = dp(10)

        layout.addView(button, params)
    }

    private fun styledInput(
        hintText: String
    ): EditText {

        return EditText(this).apply {

            hint = hintText
            textSize = 16f
            setSingleLine(true)

            setTextColor(AppStyle.TEXT)
            setHintTextColor(AppStyle.MUTED)

            background = AppStyle.roundedBackground(
                this@MainActivity,
                Color.rgb(242, 246, 251),
                12
            )

            setPadding(
                dp(15),
                dp(12),
                dp(15),
                dp(12)
            )
        }
    }

    // PROJECT LOGIN

    private fun showLoginScreen() {

        val layout = createLayout()

        addHeader(
            layout,
            "FE Attendance",
            "Field Engineer Attendance & GPS"
        )

        val card = createCard()

        card.addView(value("Project Verification"))
        card.addView(label("PROJECT CODE"))

        val projectInput = styledInput(
            "Enter Project Code"
        )

        card.addView(projectInput)

        card.addView(label("PROJECT PASSWORD"))

        val passwordInput = styledInput(
            "Enter Project Password"
        ).apply {
            inputType =
                InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        card.addView(passwordInput)

        addSpace(card, 20)

        val continueButton = styledButton(
            "CONTINUE",
            AppStyle.NAVY
        )

        addButton(card, continueButton)
        addCard(layout, card)

        layout.addView(
            label("DEMO MODE: DEMO001 or DEMO002")
        )

        display(layout)

        continueButton.setOnClickListener {

            val code = projectInput.text
                .toString()
                .trim()
                .uppercase()

            val password = passwordInput.text.toString()

            if (code.isEmpty() || password.isEmpty()) {
                showMessage("Enter project credentials")
                return@setOnClickListener
            }

            if (!demoProjects.containsKey(code)) {
                showMessage("Unknown demo project")
                return@setOnClickListener
            }

            // Demo password is not authenticated.

            projectCode = code
            selectedFE = ""

            showFESelectionScreen()
        }
    }

    // FE SELECTION

    private fun showFESelectionScreen() {

        val layout = createLayout()

        addHeader(
            layout,
            "Select Engineer",
            "Choose your Field Engineer profile"
        )

        val card = createCard()

        card.addView(label("PROJECT CODE"))
        card.addView(value(projectCode))
        card.addView(label("FIELD ENGINEER"))

        val names = demoProjects[projectCode] ?: return

        val spinner = Spinner(this)

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            names
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinner.adapter = adapter
        card.addView(spinner)

        addSpace(card, 24)

        val continueButton = styledButton(
            "CONTINUE",
            AppStyle.GREEN
        )

        addButton(card, continueButton)

        val backButton = styledButton(
            "BACK",
            AppStyle.NAVY
        )

        addButton(card, backButton)
        addCard(layout, card)

        display(layout)

        continueButton.setOnClickListener {

            if (spinner.selectedItemPosition == 0) {
                showMessage("Select your name")
                return@setOnClickListener
            }

            selectedFE = spinner.selectedItem.toString()
            showAttendanceDashboard()
        }

        backButton.setOnClickListener {
            showLoginScreen()
        }
    }

    // ATTENDANCE DASHBOARD

    private fun showAttendanceDashboard() {

        val layout = createLayout()

        addHeader(
            layout,
            "Attendance",
            "Field Engineer Dashboard"
        )

        val employeeCard = createCard()

        employeeCard.addView(value("Employee Information"))

        employeeCard.addView(label("FIELD ENGINEER"))
        employeeCard.addView(value(selectedFE))

        employeeCard.addView(label("PROJECT CODE"))
        employeeCard.addView(value(projectCode))

        addCard(layout, employeeCard)

        val checkedIn = activeAttendance != null

        // ATTENDANCE STATUS

        val statusCard = createCard()

        statusCard.addView(value("Attendance Status"))

        val status = TextView(this).apply {

            text = if (checkedIn) {
                "● CHECKED IN"
            } else {
                "● NOT CHECKED IN"
            }

            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD

            setTextColor(
                if (checkedIn) {
                    AppStyle.GREEN
                } else {
                    AppStyle.RED
                }
            )
        }

        statusCard.addView(status)

        if (checkedIn) {

            val attendance = activeAttendance!!

            val time = DateFormat.getDateTimeInstance()
                .format(Date(attendance.checkInTime))

            statusCard.addView(
                label("Check-In: $time")
            )

            statusCard.addView(
                label(
                    "Attendance saved locally. GPS service status is not independently verified."
                )
            )
        }

        addCard(layout, statusCard)

        // OFFLINE SYNCHRONIZATION STATUS

        val syncCard = createCard()

        syncCard.addView(
            value("Cloud Synchronization")
        )

        val syncStatus = label(
            "Checking pending records..."
        )

        syncCard.addView(syncStatus)

        syncCard.addView(
            label(
                "Cloud upload is not configured. " +
                "Records remain on this device."
            )
        )

        val refreshButton = styledButton(
            "REFRESH SYNC STATUS",
            AppStyle.NAVY
        )

        addButton(syncCard, refreshButton)

        addCard(layout, syncCard)

        refreshButton.setOnClickListener {
            loadSyncStatus(syncStatus)
        }

        loadSyncStatus(syncStatus)

        // ATTENDANCE ACTIONS

        val actionCard = createCard()

        actionCard.addView(value("Attendance Actions"))

        val checkInButton = styledButton(
            "CHECK-IN + SELFIE",
            AppStyle.GREEN
        ).apply {
            isEnabled = !checkedIn
        }

        val checkOutButton = styledButton(
            "CHECK-OUT + SELFIE",
            AppStyle.RED
        ).apply {
            isEnabled = checkedIn
        }

        addButton(actionCard, checkInButton)
        addButton(actionCard, checkOutButton)

        addCard(layout, actionCard)

        // GPS HISTORY - DEBUG ONLY

        val isDebugBuild =
            (applicationInfo.flags and
                ApplicationInfo.FLAG_DEBUGGABLE) != 0

        if (isDebugBuild && checkedIn) {

            val gpsCard = createCard()

            gpsCard.addView(value("GPS Testing"))

            val gpsButton = styledButton(
                "VIEW SESSION GPS HISTORY",
                AppStyle.NAVY
            )

            addButton(gpsCard, gpsButton)

            gpsButton.setOnClickListener {
                showGPSHistory()
            }

            addCard(layout, gpsCard)
        }

        if (!checkedIn) {

            val backButton = styledButton(
                "BACK TO LOGIN",
                AppStyle.NAVY
            )

            addButton(layout, backButton)

            backButton.setOnClickListener {
                projectCode = ""
                selectedFE = ""
                showLoginScreen()
            }
        }

        layout.addView(
            label("DEMO MODE: No SharePoint upload.")
        )

        display(layout)

        checkInButton.setOnClickListener {

            if (busy || activeAttendance != null) {
                return@setOnClickListener
            }

            pendingAction = "CHECK_IN"

            requestLocationAndOpenCamera()
        }

        checkOutButton.setOnClickListener {

            if (busy || activeAttendance == null) {
                return@setOnClickListener
            }

            pendingAction = "CHECK_OUT"

            openSelfieCamera()
        }
    }

    // READ PENDING SYNC COUNTS

    private fun loadSyncStatus(statusView: TextView) {

        lifecycleScope.launch {

            try {

                val counts = withContext(Dispatchers.IO) {

                    val attendanceCount =
                        database.attendanceDao()
                            .getPendingAttendance()
                            .size

                    val gpsCount =
                        database.gpsLocationDao()
                            .getPendingLocations()
                            .size

                    Pair(attendanceCount, gpsCount)
                }

                statusView.text =
                    "Status: PENDING / CLOUD NOT CONFIGURED\n" +
                    "Attendance records: ${counts.first}\n" +
                    "GPS records: ${counts.second}"

            } catch (e: Exception) {

                statusView.text =
                    "Unable to read synchronization status"
            }
        }
    }

    // LOCATION PERMISSION

    private fun hasLocationPermission(): Boolean {

        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    private fun requestLocationAndOpenCamera() {

        if (hasLocationPermission()) {

            openSelfieCamera()

        } else {

            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // SELFIE CAMERA

    private fun openSelfieCamera() {

        selfieLauncher.launch(
            Intent(
                this,
                SelfieCameraActivity::class.java
            )
        )
    }

    // PRESERVE SELFIE

    private fun preserveSelfie(path: String): String {

        val source = File(path).canonicalFile
        val cache = cacheDir.canonicalFile

        require(
            source.parentFile == cache &&
            source.name.startsWith("FE_SELFIE_") &&
            source.extension.equals("jpg", true) &&
            source.isFile &&
            source.length() > 0L
        ) {
            "Invalid selfie file"
        }

        val photoDirectory = File(
            filesDir,
            "attendance_photos"
        )

        check(
            photoDirectory.isDirectory ||
            photoDirectory.mkdirs()
        ) {
            "Unable to create photo directory"
        }

        val destination = File(
            photoDirectory,
            "${UUID.randomUUID()}.jpg"
        )

        source.copyTo(destination)
        source.delete()

        return destination.absolutePath
    }

    // CHECK-IN

    private suspend fun performCheckIn(
        selfiePath: String
    ) {

        if (!hasLocationPermission()) {

            withContext(Dispatchers.IO) {
                File(selfiePath).delete()
            }

            showMessage("Location permission required")
            return
        }

        val existing = withContext(Dispatchers.IO) {
            database.attendanceDao()
                .getActiveAttendance()
        }

        if (existing != null) {

            withContext(Dispatchers.IO) {
                File(selfiePath).delete()
            }

            activeAttendance = existing
            projectCode = existing.projectCode
            selectedFE = existing.feName

            showMessage("Attendance already active")
            showAttendanceDashboard()
            return
        }

        val attendance = AttendanceEntity(

            attendanceId = UUID.randomUUID().toString(),

            projectCode = projectCode,

            feName = selectedFE,

            checkInTime = System.currentTimeMillis(),

            checkInSelfiePath = selfiePath
        )

        withContext(Dispatchers.IO) {

            database.attendanceDao()
                .insertAttendance(attendance)
        }

        activeAttendance = attendance

        // SCHEDULE OFFLINE SYNCHRONIZATION

        OfflineSyncManager.scheduleSync(this)

        // START GPS

        val intent = Intent(
            this,
            LocationTrackingService::class.java
        ).apply {

            action = LocationTrackingService.ACTION_START

            putExtra(
                LocationTrackingService.EXTRA_ATTENDANCE_ID,
                attendance.attendanceId
            )
        }

        try {

            ContextCompat.startForegroundService(
                this,
                intent
            )

            showMessage(
                "Check-In saved. GPS start requested."
            )

        } catch (e: Exception) {

            showMessage(
                "Check-In saved, GPS start failed: ${e.message}"
            )
        }

        showAttendanceDashboard()
    }

    // CHECK-OUT

    private suspend fun performCheckOut(
        selfiePath: String
    ) {

        val attendance = activeAttendance

        if (attendance == null) {

            withContext(Dispatchers.IO) {
                File(selfiePath).delete()
            }

            showMessage("No active attendance")
            return
        }

        val updated = withContext(Dispatchers.IO) {

            database.attendanceDao()
                .completeAttendance(
                    attendanceId = attendance.attendanceId,
                    checkOutTime = System.currentTimeMillis(),
                    selfiePath = selfiePath
                )
        }

        if (updated == 0) {

            withContext(Dispatchers.IO) {
                File(selfiePath).delete()
            }

            showMessage("Unable to complete attendance")
            return
        }

        // SCHEDULE OFFLINE SYNCHRONIZATION

        OfflineSyncManager.scheduleSync(this)

        // STOP GPS

        val intent = Intent(
            this,
            LocationTrackingService::class.java
        ).apply {
            action = LocationTrackingService.ACTION_STOP
        }

        try {

            startService(intent)

        } catch (e: Exception) {

            stopService(
                Intent(
                    this,
                    LocationTrackingService::class.java
                )
            )
        }

        activeAttendance = null

        showMessage("Check-Out saved locally")

        showAttendanceDashboard()
    }

    // GPS HISTORY - TEST ONLY

    private fun showGPSHistory() {

        val attendance = activeAttendance ?: return

        lifecycleScope.launch {

            try {

                val records = withContext(Dispatchers.IO) {

                    database.gpsLocationDao()
                        .getLocationsForAttendance(
                            attendance.attendanceId
                        )
                }

                val latest = records.lastOrNull()

                val message = buildString {

                    appendLine(
                        "Total GPS Records: ${records.size}"
                    )

                    appendLine()

                    if (latest != null) {

                        val time = DateFormat.getDateTimeInstance()
                            .format(Date(latest.timestamp))

                        appendLine("Latest Timestamp: $time")

                        appendLine(
                            "Latitude: ${latest.latitude}"
                        )

                        appendLine(
                            "Longitude: ${latest.longitude}"
                        )

                        appendLine(
                            "Accuracy: ${latest.accuracy} metres"
                        )

                        appendLine(
                            "Mock Location: ${latest.isMockLocation}"
                        )

                    } else {

                        appendLine("No GPS records yet.")
                    }

                    appendLine()
                    appendLine("LAST 10 GPS RECORDS")
                    appendLine()

                    records.takeLast(10)
                        .asReversed()
                        .forEach { location ->

                            val time = DateFormat.getTimeInstance()
                                .format(Date(location.timestamp))

                            appendLine(
                                "$time: ${location.latitude}, " +
                                "${location.longitude}"
                            )

                            appendLine()
                        }
                }

                AlertDialog.Builder(this@MainActivity)
                    .setTitle("GPS HISTORY - TEST ONLY")
                    .setMessage(message)
                    .setPositiveButton("CLOSE", null)
                    .show()

            } catch (e: Exception) {

                showMessage("Unable to load GPS history")
            }
        }
    }

    // MESSAGE

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}