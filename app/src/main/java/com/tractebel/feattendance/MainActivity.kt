package com.tractebel.feattendance

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File

class MainActivity : ComponentActivity() {

    private var projectCode = ""
    private var selectedFE = ""
    private var demoCheckedIn = false

    // Fictional data for interface testing only.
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

    // Modern Activity Result API.
    private val selfieLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->

        if (result.resultCode == Activity.RESULT_OK) {

            val path = result.data
                ?.getStringExtra("selfie_path")

            if (path.isNullOrBlank()) {
                showMessage("Selfie not received")
                return@registerForActivityResult
            }

            try {
                val photo = File(path).canonicalFile
                val cache = cacheDir.canonicalFile

                val validPhoto =
                    photo.parentFile == cache &&
                    photo.name.startsWith("FE_SELFIE_") &&
                    photo.extension.equals("jpg", true) &&
                    photo.isFile &&
                    photo.length() > 0L

                if (!validPhoto) {
                    showMessage("Invalid selfie")
                    return@registerForActivityResult
                }

                // Demo only.
                // No actual attendance is recorded.
                demoCheckedIn = true

                // Remove temporary test photograph.
                photo.delete()

                showMessage("Selfie captured successfully")
                showAttendanceDashboard()

            } catch (e: Exception) {
                showMessage("Unable to process selfie")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showLoginScreen()
    }

    private fun createLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(40, 50, 40, 40)
        }
    }

    private fun display(layout: LinearLayout) {
        val scroll = ScrollView(this)
        scroll.addView(layout)
        setContentView(scroll)
    }

    private fun addTitle(
        layout: LinearLayout,
        title: String
    ) {
        layout.addView(TextView(this).apply {
            text = title
            textSize = 24f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 30)
        })
    }

    private fun addLabel(
        layout: LinearLayout,
        label: String
    ) {
        layout.addView(TextView(this).apply {
            text = label
            textSize = 17f
            setPadding(0, 15, 0, 15)
        })
    }

    // PROJECT LOGIN

    private fun showLoginScreen() {

        val layout = createLayout()

        addTitle(layout, "TRACTEBEL FE ATTENDANCE")

        addLabel(
            layout,
            "DEMO MODE - NOT FOR REAL ATTENDANCE"
        )

        val projectInput = EditText(this).apply {
            hint = "Enter Project Code"
            inputType = InputType.TYPE_CLASS_TEXT
        }

        val passwordInput = EditText(this).apply {
            hint = "Enter Project Password"
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val continueButton = Button(this).apply {
            text = "CONTINUE"
        }

        layout.addView(projectInput)
        layout.addView(passwordInput)
        layout.addView(continueButton)

        addLabel(
            layout,
            "Test codes: DEMO001 or DEMO002"
        )

        display(layout)

        continueButton.setOnClickListener {

            val code = projectInput.text
                .toString()
                .trim()
                .uppercase()

            val password = passwordInput.text.toString()

            if (code.isEmpty() || password.isEmpty()) {
                showMessage("Enter project code and password")
                return@setOnClickListener
            }

            if (!demoProjects.containsKey(code)) {
                showMessage("Unknown demo project")
                return@setOnClickListener
            }

            // Password is not authenticated in demo mode.
            projectCode = code
            selectedFE = ""
            demoCheckedIn = false

            showFESelectionScreen()
        }
    }

    // FE SELECTION

    private fun showFESelectionScreen() {

        val layout = createLayout()

        addTitle(layout, "SELECT FIELD ENGINEER")
        addLabel(layout, "Project: $projectCode")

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

        val continueButton = Button(this).apply {
            text = "CONTINUE"
        }

        val backButton = Button(this).apply {
            text = "BACK"
        }

        layout.addView(spinner)
        layout.addView(continueButton)
        layout.addView(backButton)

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

        addTitle(layout, "FE ATTENDANCE")

        addLabel(layout, "Project: $projectCode")
        addLabel(layout, "Employee: $selectedFE")

        val status = TextView(this).apply {

            text = if (demoCheckedIn) {
                "Status: SELFIE TEST COMPLETED"
            } else {
                "Status: NOT CHECKED IN"
            }

            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 30, 0, 30)
        }

        val checkInButton = Button(this).apply {
            text = "CHECK-IN - TAKE SELFIE"
            isEnabled = !demoCheckedIn
        }

        val checkOutButton = Button(this).apply {
            text = "CHECK-OUT"
            isEnabled = false
        }

        val logoutButton = Button(this).apply {
            text = "BACK TO LOGIN"
        }

        layout.addView(status)
        layout.addView(checkInButton)
        layout.addView(checkOutButton)
        layout.addView(logoutButton)

        addLabel(
            layout,
            "DEMO ONLY: No attendance or GPS is recorded."
        )

        display(layout)

        checkInButton.setOnClickListener {

            val intent = Intent(
                this,
                SelfieCameraActivity::class.java
            )

            selfieLauncher.launch(intent)
        }

        logoutButton.setOnClickListener {
            projectCode = ""
            selectedFE = ""
            demoCheckedIn = false

            showLoginScreen()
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