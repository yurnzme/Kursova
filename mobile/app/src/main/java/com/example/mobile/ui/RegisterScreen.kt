package com.example.mobile.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobile.data.RegisterRequest
import com.example.mobile.data.RetrofitClient
import com.example.mobile.data.UserResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun RegisterScreen(onRegisterSuccess: () -> Unit, onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val api = remember { RetrofitClient(context).api }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Реєстрація", fontSize = 24.sp)

        Spacer(modifier = Modifier.height(16.dp))

        TextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (email.isBlank() || password.isBlank()) {
                    Toast.makeText(context, "Заповніть всі поля", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                isLoading = true
                val request = RegisterRequest(email, password)

                api.registerUser(request).enqueue(object : Callback<UserResponse> {
                    override fun onResponse(call: Call<UserResponse>, response: Response<UserResponse>) {
                        isLoading = false
                        if (response.isSuccessful) {
                            Toast.makeText(context, "Акаунт створено! Увійдіть.", Toast.LENGTH_LONG).show()
                            onRegisterSuccess()
                        } else {
                            Toast.makeText(context, "Помилка: можливо такий email вже існує", Toast.LENGTH_LONG).show()
                        }
                    }

                    override fun onFailure(call: Call<UserResponse>, t: Throwable) {
                        isLoading = false
                        Toast.makeText(context, "Помилка мережі", Toast.LENGTH_SHORT).show()
                    }
                })
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "Створення..." else "Зареєструватися")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Кнопка "Назад до входу"
        TextButton(onClick = onNavigateBack) {
            Text("Вже є акаунт? Увійти")
        }
    }
}