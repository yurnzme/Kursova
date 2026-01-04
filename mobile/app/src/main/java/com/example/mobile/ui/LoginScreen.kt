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
import com.example.mobile.data.RetrofitClient
import com.example.mobile.data.TokenResponse
import com.example.mobile.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, onNavigateToRegister: () -> Unit) {
    val context = LocalContext.current
    val api = remember { RetrofitClient(context).api }
    val sessionManager = remember { SessionManager(context) }

    var email by remember { mutableStateOf("test@example.com") }
    var password by remember { mutableStateOf("password123") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Вхід в систему", fontSize = 24.sp)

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

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                isLoading = true
                api.loginUser(email, password).enqueue(object : Callback<TokenResponse> {
                    override fun onResponse(call: Call<TokenResponse>, response: Response<TokenResponse>) {
                        isLoading = false
                        if (response.isSuccessful) {
                            val token = response.body()?.accessToken
                            if (token != null) {
                                sessionManager.saveAuthToken(token)
                                Toast.makeText(context, "Успішно!", Toast.LENGTH_SHORT).show()
                                onLoginSuccess()
                            }
                        } else {
                            Toast.makeText(context, "Невірний логін або пароль", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: Call<TokenResponse>, t: Throwable) {
                        isLoading = false
                        Toast.makeText(context, "Помилка мережі: ${t.message}", Toast.LENGTH_LONG).show()
                    }
                })
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "Завантаження..." else "Увійти")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // НОВА КНОПКА
        TextButton(onClick = onNavigateToRegister) {
            Text("Немає акаунту? Зареєструватися")
        }
    }
}