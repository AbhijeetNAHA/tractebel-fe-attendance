package com.tractebel.feattendance

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showLoginScreen()
    }

    private fun createLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(40, 60, 40, 40)
        }
    }

    private fun showLoginScreen() {

        val layout = createLayout()

        val title = TextView(this).apply {
            text = "TRACTEBEL FE ATTENDANCE"
            textSize = 24f
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Field Engineer Attendance System"
            textSize = 16f
            gravity = Gravity.CENTER
        }

        val projectCode = EditText(this).apply {
            hint = "Enter Project Code"
            inputType = InputType.TYPE_CLASS_TEXT
        }

        val projectPassword = EditText(this).apply {
            hint = "Enter Project Password"
            inputType =
                InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val loginButton = Button(this).apply {
            text = "CONTINUE"
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(projectCode)
        layout.addView(projectPassword)
        layout.addView(loginButton)

        setContentView(layout)

        loginButton.setOnClickListener {

            val code = projectCode.text.toString().trim()
            val password = projectPassword.text.toString()

            if (code.isEmpty() || password.isEmpty()) {
                Toast.makeText(
                    this,
                    "Enter Project Code and Password",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Demo only: project not authenticated",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
