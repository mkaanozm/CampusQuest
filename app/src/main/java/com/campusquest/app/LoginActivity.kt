package com.campusquest.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText

    private lateinit var tilName: TextInputLayout
    private lateinit var tilConfirmPassword: TextInputLayout

    private lateinit var btnLogin: MaterialButton
    private lateinit var btnGoogleLogin: MaterialButton

    private lateinit var tvRegister: TextView
    private lateinit var tvForgotPassword: TextView

    private var isRegisterMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)

        tilName = findViewById(R.id.tilName)
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword)

        btnLogin = findViewById(R.id.btnLogin)
        btnGoogleLogin = findViewById(R.id.btnGoogleLogin)

        tvRegister = findViewById(R.id.tvRegister)
        tvForgotPassword = findViewById(R.id.tvForgotPassword)

        if (auth.currentUser != null) {
            openMainActivity()
            return
        }

        btnLogin.setOnClickListener {
            if (isRegisterMode) {
                registerWithEmail()
            } else {
                loginWithEmail()
            }
        }

        tvRegister.setOnClickListener {
            isRegisterMode = !isRegisterMode

            if (isRegisterMode) {
                btnLogin.text = "Hesap Oluştur"
                tvRegister.text = "Giriş Yap"

                tilName.visibility = View.VISIBLE
                tilConfirmPassword.visibility = View.VISIBLE
                tvForgotPassword.visibility = View.GONE

            } else {
                btnLogin.text = "Giriş Yap"
                tvRegister.text = "Kayıt Ol"

                tilName.visibility = View.GONE
                tilConfirmPassword.visibility = View.GONE
                tvForgotPassword.visibility = View.VISIBLE

                etName.text.clear()
                etConfirmPassword.text.clear()
            }
        }

        tvForgotPassword.setOnClickListener {
            resetPassword()
        }

        btnGoogleLogin.setOnClickListener {
            signInWithGoogle()
        }
    }

    private fun getName(): String =
        etName.text.toString().trim()

    private fun getEmail(): String =
        etEmail.text.toString().trim()

    private fun getPassword(): String =
        etPassword.text.toString()

    private fun validateInputs(): Boolean {

        val email = getEmail()
        val password = getPassword()

        if (isRegisterMode) {
            val name = getName()

            if (name.isEmpty()) {
                etName.error = "Ad ve soyadını gir."
                return false
            }

            if (name.length < 3) {
                etName.error = "Ad soyad en az 3 karakter olmalı."
                return false
            }
        }

        if (email.isEmpty()) {
            etEmail.error = "E-posta adresini gir."
            return false
        }

        if (password.isEmpty()) {
            etPassword.error = "Şifreni gir."
            return false
        }

        if (password.length < 6) {
            etPassword.error = "Şifre en az 6 karakter olmalı."
            return false
        }

        if (isRegisterMode) {

            val confirmPassword = etConfirmPassword.text.toString()

            if (confirmPassword.isEmpty()) {
                etConfirmPassword.error = "Şifreni tekrar gir."
                return false
            }

            if (password != confirmPassword) {
                etConfirmPassword.error = "Şifreler eşleşmiyor."
                return false
            }
        }

        return true
    }

    private fun loginWithEmail() {

        if (!validateInputs()) return

        setLoading(true)

        auth.signInWithEmailAndPassword(getEmail(), getPassword())
            .addOnCompleteListener { task ->

                setLoading(false)

                if (task.isSuccessful) {

                    Toast.makeText(
                        this,
                        "Giriş başarılı!",
                        Toast.LENGTH_SHORT
                    ).show()

                    openMainActivity()

                } else {

                    Toast.makeText(
                        this,
                        task.exception?.localizedMessage ?: "Giriş başarısız.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun registerWithEmail() {

        if (!validateInputs()) return

        setLoading(true)

        auth.createUserWithEmailAndPassword(getEmail(), getPassword())
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    val firebaseUser = auth.currentUser

                    if (firebaseUser == null) {
                        setLoading(false)
                        Toast.makeText(
                            this,
                            "Kullanıcı bilgileri alınamadı.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@addOnCompleteListener
                    }

                    val profileUpdates =
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(getName())
                            .build()

                    firebaseUser.updateProfile(profileUpdates)
                        .addOnCompleteListener { profileTask ->

                            setLoading(false)

                            if (profileTask.isSuccessful) {

                                Toast.makeText(
                                    this,
                                    "Hoş geldin, ${getName()}!",
                                    Toast.LENGTH_SHORT
                                ).show()

                                openMainActivity()

                            } else {

                                Toast.makeText(
                                    this,
                                    "Profil adı kaydedilemedi: ${profileTask.exception?.localizedMessage}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }

                } else {

                    setLoading(false)

                    Toast.makeText(
                        this,
                        task.exception?.localizedMessage ?: "Kayıt başarısız.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun resetPassword() {

        val email = getEmail()

        if (email.isEmpty()) {
            etEmail.error = "Önce e-posta adresini gir."
            return
        }

        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    Toast.makeText(
                        this,
                        "Şifre sıfırlama bağlantısı e-postana gönderildi.",
                        Toast.LENGTH_LONG
                    ).show()

                } else {

                    Toast.makeText(
                        this,
                        task.exception?.localizedMessage
                            ?: "Şifre sıfırlama başarısız.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun signInWithGoogle() {

        lifecycleScope.launch {

            try {

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(
                        getString(R.string.default_web_client_id)
                    )
                    .setAutoSelectEnabled(false)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val credentialManager =
                    CredentialManager.create(this@LoginActivity)

                val result = credentialManager.getCredential(
                    context = this@LoginActivity,
                    request = request
                )

                val credential = result.credential

                if (
                    credential is CustomCredential &&
                    credential.type ==
                    GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {

                    val googleCredential =
                        GoogleIdTokenCredential.createFrom(credential.data)

                    val firebaseCredential =
                        GoogleAuthProvider.getCredential(
                            googleCredential.idToken,
                            null
                        )

                    auth.signInWithCredential(firebaseCredential)
                        .addOnCompleteListener { task ->

                            if (task.isSuccessful) {

                                Toast.makeText(
                                    this@LoginActivity,
                                    "Google girişi başarılı!",
                                    Toast.LENGTH_SHORT
                                ).show()

                                openMainActivity()

                            } else {

                                Toast.makeText(
                                    this@LoginActivity,
                                    task.exception?.localizedMessage
                                        ?: "Google girişi başarısız.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }

                } else {

                    Toast.makeText(
                        this@LoginActivity,
                        "Google hesabı doğrulanamadı.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: GetCredentialException) {

                Toast.makeText(
                    this@LoginActivity,
                    "Google girişi başarısız: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {

                Toast.makeText(
                    this@LoginActivity,
                    "Bir hata oluştu: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun setLoading(loading: Boolean) {

        btnLogin.isEnabled = !loading
        btnGoogleLogin.isEnabled = !loading
        tvRegister.isEnabled = !loading

        btnLogin.text = if (loading) {
            "Lütfen bekle..."
        } else if (isRegisterMode) {
            "Hesap Oluştur"
        } else {
            "Giriş Yap"
        }
    }

    private fun openMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
