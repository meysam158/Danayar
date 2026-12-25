package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.AppStyle
import com.example.ui.theme.Style
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlossyPrimaryButton
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val USERNAME = Regex("^[a-z0-9_.]{4,30}$")

/** Username (or email) and password sign-in. The same pair restores progress on another phone. */
@Composable
fun PasswordAuthForm(isRegistration: Boolean, onAuthSuccess: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val id = name.trim().lowercase()
    val email = if ("@" in id) id else "$id@users.danayar.app"

    fun submit() {
        if ("@" !in id && !USERNAME.matches(id)) {
            message = "نام کاربری باید حداقل ۴ حرف انگلیسی یا عدد باشد."
            return
        }
        if (password.length < 6) {
            message = "رمز عبور باید حداقل ۶ نویسه باشد."
            return
        }
        busy = true
        message = ""
        scope.launch {
            try {
                if (isRegistration) Firebase.auth.createUserWithEmailAndPassword(email, password).await()
                else Firebase.auth.signInWithEmailAndPassword(email, password).await()
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = when (e) {
                    is FirebaseAuthUserCollisionException -> "این نام کاربری قبلاً ثبت شده است."
                    is FirebaseAuthInvalidUserException,
                    is FirebaseAuthInvalidCredentialsException -> "نام کاربری یا رمز عبور درست نیست."
                    is FirebaseNetworkException ->
                        "به سرور Firebase وصل نشدیم. اینترنت یا فیلترشکن را عوض کنید."
                    else -> {
                        // Show the real cause instead of blaming the connection.
                        val code = (e as? FirebaseAuthException)?.errorCode
                        if (code == "ERROR_OPERATION_NOT_ALLOWED") "ورود با رمز هنوز در Firebase فعال نشده است."
                        else "خطا: ${code ?: e.localizedMessage}"
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("نام کاربری یا ایمیل") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("رمز عبور") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        if (isRegistration) {
            Text("رنگ برنامه را انتخاب کن:")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Style.GIRL to "دخترانه", Style.BOY to "پسرانه", Style.SUNNY to "آفتابی").forEach { (style, label) ->
                    FilterChip(
                        selected = AppStyle.current == style,
                        onClick = { AppStyle.select(context, style) },
                        label = { Text(label) }
                    )
                }
            }
            Text(
                "برای بازیابی رمز فراموش‌شده، با ایمیل ثبت‌نام کنید.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        GlossyPrimaryButton(
            text = if (busy) "صبر کنید…" else if (isRegistration) "ساخت حساب" else "ورود",
            onClick = { submit() },
            enabled = !busy
        )
        if (!isRegistration) {
            TextButton(onClick = {
                if ("@" !in id) {
                    message = "بازیابی رمز فقط برای حسابی که با ایمیل ساخته شده ممکن است."
                } else {
                    scope.launch {
                        message = try {
                            Firebase.auth.sendPasswordResetEmail(id).await()
                            "اگر این ایمیل ثبت شده باشد، پیوند بازیابی برایش ارسال می‌شود."
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            "ارسال ایمیل بازیابی ناموفق بود."
                        }
                    }
                }
            }) { Text("رمز را فراموش کرده‌ام") }
        }
        if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.error)
    }
}
