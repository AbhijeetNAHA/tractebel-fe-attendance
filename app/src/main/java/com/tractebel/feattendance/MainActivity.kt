package com.tractebel.feattendance

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : ComponentActivity() {

    private var projectCode = ""
    private var selectedFE = ""
    private var demoCheckedIn = false
    private var pendingAction = ""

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

    // LOCATION PERMISSIONS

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
                openSelfieCamera()
            } else {
                pendingAction = ""
                showMessage("Location permission is required")
            }
        }

    // SELFIE CAMERA RESULT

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

            try {
                val photo = File(path).canonicalFile
                val cache = cacheDir.canonicalFile

                val valid =
                    photo.parentFile == cache &&
                    photo.name.startsWith("FE_SELFIE_") &&
                    photo.extension.equals("jpg", true) &&
                    photo.isFile &&
                    photo.length() > 0L

                if (!valid) {
                    pendingAction = ""
                    showMessage("Invalid selfie")
                    return@registerForActivityResult
                }

                // Demo only: photograph is not retained.
                photo.delete()

                when (pendingAction) {
                    "CHECK_IN" -> performCheckIn()
                    "CHECK_OUT" -> performCheckOut()
                }

                pendingAction = ""

            } catch (e: Exception) {
                pendingAction = ""
                showMessage("Selfie processing failed")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showLoginScreen()
    }

    // DESIGN HELPERS

    private fun dp(value: Int): Int {
        return AppStyle.dp(this, value)
    }

    private fun rounded(
        color: Int,
        radius: Int = 14
    ): GradientDrawable {
        return AppStyle.roundedBackground(
            this,
            color,
            radius
        )
    }

    private fun createLayout(): LinearLayout {

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(AppStyle.BACKGROUND)
            setPadding(dp(18), dp(16), dp(18), dp(28))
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

    private fun addHeader(
        layout: LinearLayout,
        heading: String,
        subtitle: String
    ) {

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(AppStyle.NAVY, 20)
            setPadding(
                dp(22),
                dp(25),
                dp(22),
                dp(25)
            )
        }

        val brand = TextView(this).apply {
            text = "TRACTEBEL"
            textSize = 14f
            letterSpacing = 0.15f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }

        val title = TextView(this).apply {
            text = heading
            textSize = 25f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(12), 0, dp(6))
        }

        val description = TextView(this).apply {
            text = subtitle
            textSize = 14f
            setTextColor(Color.rgb(210, 225, 245))
        }

        header.addView(brand)
        header.addView(title)
        header.addView(description)

        layout.addView(header)

        addSpace(layout, 18)
    }

    private fun addSpace(
        layout: LinearLayout,
        height: Int
    ) {
        layout.addView(
            View(this),
            LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        )
    }

    private fun createCard(): LinearLayout {

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, 18)
            elevation = dp(3).toFloat()
            setPadding(
                dp(18),
                dp(20),
                dp(18),
                dp(20)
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

    private fun label(text: String): TextView {

        return TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(AppStyle.MUTED)
            setPadding(0, dp(8), 0, dp(6))
        }
    }

    private fun value(text: String): TextView {

        return TextView(this).apply {
            this.text = text
            textSize = 17f
            setTextColor(AppStyle.TEXT)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(10))
        }
    }

    private fun styledButton(
        text: String,
        color: Int
    ): Button {

        return Button(this).apply {
            this.text = text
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

        params.bottomMargin = dp(12)

        layout.addView(button, params)
    }

    private fun styledInput(hintText: String): EditText {

        return EditText(this).apply {
            hint = hintText
            textSize = 16f
            setTextColor(AppStyle.TEXT)
            setHintTextColor(AppStyle.MUTED)
            setSingleLine(true)
            background = rounded(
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

        val note = TextView(this).apply {
            text = "DEMO MODE\nTest projects: DEMO001 / DEMO002"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(AppStyle.MUTED)
        }

        layout.addView(note)

        display(layout)

        continueButton.setOnClickListener {

            val code = projectInput.text
                .toString()
                .trim()
                .uppercase()

            val password = passwordInput.text.toString()

            if (code.isEmpty() || password.isEmpty()) {
                showMessage(
                    "Enter Project Code and Password"
                )
                return@setOnClickListener
            }

            if (!demoProjects.containsKey(code)) {
                showMessage("Unknown demo project")
                return@setOnClickListener
            }

            // Demo only: password is not authenticated.
            projectCode = code
            selectedFE = ""

            showFESelectionScreen()
        }
    }

    // FIELD ENGINEER SELECTION

    private fun showFESelectionScreen() {

        val layout = createLayout()

        addHeader(
            layout,
            "Select Engineer",
            "Choose your assigned Field Engineer profile"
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
                showMessage("Please select your name")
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

        // EMPLOYEE DETAILS

        val employeeCard = createCard()

        employeeCard.addView(
            value("Employee Information")
        )

        employeeCard.addView(label("FIELD ENGINEER"))
        employeeCard.addView(value(selectedFE))

        employeeCard.addView(label("PROJECT CODE"))
        employeeCard.addView(value(projectCode))

        addCard(layout, employeeCard)

        // ATTENDANCE STATUS

        val statusCard = createCard()

        statusCard.addView(
            value("Attendance Status")
        )

        val status = TextView(this).apply {

            text = if (demoCheckedIn) {
                "● DEMO CHECKED IN"
            } else {
                "● NOT CHECKED IN"
            }

            textSize = 18f

            typeface = Typeface.DEFAULT_BOLD

            setTextColor(
                if (demoCheckedIn) {
                    AppStyle.GREEN
                } else {
                    AppStyle.RED
                }
            )

            setPadding(0, dp(12), 0, dp(12))
        }

        statusCard.addView(status)

        statusCard.addView(
            label(
                if (demoCheckedIn) {
                    "GPS tracking start requested"
                } else {
                    "GPS tracking not started"
                }
            )
        )

        addCard(layout, statusCard)

        // ATTENDANCE ACTIONS

        val actionCard = createCard()

        actionCard.addView(
            value("Attendance Actions")
        )

        val checkInButton = styledButton(
            "CHECK-IN + SELFIE",
            AppStyle.GREEN
        ).apply {
            isEnabled = !demoCheckedIn
        }

        val checkOutButton = styledButton(
            "CHECK-OUT + SELFIE",
            AppStyle.RED
        ).apply {
            isEnabled = demoCheckedIn
        }

        addButton(actionCard, checkInButton)
        addButton(actionCard, checkOutButton)

        addCard(layout, actionCard)

        // GPS HISTORY - DEBUG ONLY

        val isDebugBuild =
            (applicationInfo.flags and
                ApplicationInfo.FLAG_DEBUGGABLE) != 0

        if (isDebugBuild) {

            val gpsCard = createCard()

            gpsCard.addView(
                value("GPS Testing")
            )

            gpsCard.addView(
                label(
                    "View locally recorded GPS coordinates"
                )
            )

            val gpsButton = styledButton(
                "VIEW GPS HISTORY",
                AppStyle.NAVY
            )

            addButton(gpsCard, gpsButton)

            gpsButton.setOnClickListener {
                showGPSHistory()
            }

            addCard(layout, gpsCard)
        }

        val logoutButton = styledButton(
            "BACK TO LOGIN",
            AppStyle.NAVY
        ).apply {
            isEnabled = !demoCheckedIn
        }

        addButton(layout, logoutButton)

        val note = TextView(this).apply {
            text = "DEMO MODE • No SharePoint upload"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(AppStyle.MUTED)
        }

        layout.addView(note)

        display(layout)

        checkInButton.setOnClickListener {

            pendingAction = "CHECK_IN"

            requestLocationAndOpenCamera()
        }

        checkOutButton.setOnClickListener {

            pendingAction = "CHECK_OUT"

            openSelfieCamera()
        }

        logoutButton.setOnClickListener {

            projectCode = ""
            selectedFE = ""

            showLoginScreen()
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

    // CAMERA

    private fun openSelfieCamera() {

        val intent = Intent(
            this,
            SelfieCameraActivity::class.java
        )

        selfieLauncher.launch(intent)
    }

    // CHECK-IN

    private fun performCheckIn() {

        if (!hasLocationPermission()) {
            showMessage("Location permission required")
            return
        }

        try {

            val intent = Intent(
                this,
                LocationTrackingService::class.java
            ).apply {
                action = LocationTrackingService.ACTION_START
            }

            ContextCompat.startForegroundService(
                this,
                intent
            )

            demoCheckedIn = true

            showMessage(
                "Demo Check-In: GPS start requested"
            )

            showAttendanceDashboard()

        } catch (e: Exception) {

            demoCheckedIn = false

            showMessage(
                "Unable to start GPS: ${e.message}"
            )
        }
    }

    // CHECK-OUT

    private fun performCheckOut() {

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

        demoCheckedIn = false

        showMessage("Demo Check-Out completed")

        showAttendanceDashboard()
    }

    // GPS HISTORY - TEST ONLY

    private fun showGPSHistory() {

        val file = File(
            filesDir,
            "fe_gps_history.csv"
        )

        if (!file.exists()) {

            AlertDialog.Builder(this)
                .setTitle("GPS History")
                .setMessage("No GPS records found yet.")
                .setPositiveButton("CLOSE", null)
                .show()

            return
        }

        try {

            val lines = file.readLines()
                .filter { it.isNotBlank() }

            val records = lines.drop(1)

            val total = records.size

            val latest = records.lastOrNull()

            val recent = records
                .takeLast(10)
                .asReversed()

            val message = buildString {

                appendLine("TOTAL GPS RECORDS: $total")
                appendLine()

                appendLine("LATEST GPS RECORD:")

                if (latest != null) {

                    val fields = latest.split(",")

                    if (fields.size >= 5) {

                        appendLine(
                            "Timestamp: ${fields[0]}"
                        )

                        appendLine(
                            "Latitude: ${fields[1]}"
                        )

                        appendLine(
                            "Longitude: ${fields[2]}"
                        )

                        appendLine(
                            "Accuracy: ${fields[3]} metres"
                        )

                        appendLine(
                            "Mock Location: ${fields[4]}"
                        )

                    } else {

                        appendLine(latest)
                    }

                } else {

                    appendLine("No records")
                }

                appendLine()
                appendLine("LAST 10 GPS RECORDS:")
                appendLine()

                recent.forEachIndexed { index, record ->

                    appendLine("${index + 1}. $record")
                    appendLine()
                }
            }

            val scroll = ScrollView(this)

            val textView = TextView(this).apply {

                text = message

                textSize = 14f

                setTextColor(AppStyle.TEXT)

                setPadding(
                    dp(20),
                    dp(15),
                    dp(20),
                    dp(15)
                )
            }

            scroll.addView(textView)

            AlertDialog.Builder(this)
                .setTitle("GPS HISTORY - TEST ONLY")
                .setView(scroll)
                .setPositiveButton("CLOSE", null)
                .show()

        } catch (e: Exception) {

            showMessage("Unable to read GPS history")
        }
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}