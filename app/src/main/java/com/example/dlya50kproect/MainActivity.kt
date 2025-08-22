package com.example.dlya50kproect

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET


// 1. Модели данных для Retrofit
data class CryptoResponse(
    @SerializedName("data") val data: List<CryptoData>
)

data class CryptoData(
    @SerializedName("instId") val instId: String,
    @SerializedName("last") val last: String,
    @SerializedName("change24h") val change24h: String? = "N/A"
)

data class CryptoCurrency(
    val name: String,
    val price: String,
    val change24h: String
)

// 2. Retrofit сервис
interface OkxApiService {
    @GET("market/tickers?instType=SPOT")
    suspend fun getTickers(): Response<CryptoResponse>
}

object RetrofitInstance {
    private const val BASE_URL = "https://www.okx.com/api/v5/"
    private const val OKX_API_KEY = "32b4780d-1caa-47b0-93e9-3f391aedb862"
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("OK-ACCESS-KEY", OKX_API_KEY)
                .build()
            chain.proceed(request)
        }
        .build()

    val api: OkxApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OkxApiService::class.java)
    }
}

// 3. Репозиторий с Retrofit
class CryptoRepository {
    suspend fun getCryptoData(): List<CryptoCurrency> {
        return try {
            val response = RetrofitInstance.api.getTickers()
            if (response.isSuccessful) {
                response.body()?.data?.map { cryptoData ->
                    CryptoCurrency(
                        name = cryptoData.instId,
                        price = cryptoData.last,
                        change24h = cryptoData.change24h ?: "N/A"
                    )
                }?.take(10) ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

// 4. ViewModel для корутин и состояния
class CryptoViewModel : ViewModel() {
    private val repository = CryptoRepository()
    private val _cryptoData = MutableStateFlow(emptyList<CryptoCurrency>())
    val cryptoData: StateFlow<List<CryptoCurrency>> = _cryptoData

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                _cryptoData.value = repository.getCryptoData()
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка загрузки: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}

// 5. Безопасное хранение с EncryptedSharedPreferences
class AuthManager(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPref = EncryptedSharedPreferences.create(
        context,
        "encrypted_auth",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun register(username: String, password: String): Boolean {
        if (!username.matches(Regex("^[a-zA-Z0-9]+\$"))) return false
        if (sharedPref.contains("user_$username")) return false

        sharedPref.edit().putString("user_$username", password).apply()
        return true
    }

    fun login(username: String, password: String): Boolean {
        val savedPassword = sharedPref.getString("user_$username", null)
        return if (savedPassword == password) {
            sharedPref.edit().putString("current_user", username).apply()
            true
        } else {
            false
        }
    }

    fun isLoggedIn(): Boolean = sharedPref.getString("current_user", null) != null
    fun logout() = sharedPref.edit().remove("current_user").apply()
}

// 6. Composable функции
@Composable
fun CryptoItem(crypto: CryptoCurrency) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(crypto.name, style = MaterialTheme.typography.bodyLarge)
                Text("24h: ${crypto.change24h}", style = MaterialTheme.typography.bodySmall)
            }
            Text("$${crypto.price}", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun AuthScreen(
    onLoginSuccess: () -> Unit,
    authManager: AuthManager = AuthManager(LocalContext.current)
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLogin by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            if (isLogin) "Вход" else "Регистрация",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Логин (только буквы и цифры)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = { passwordVisible = !passwordVisible }) {
                Text(if (passwordVisible) "Скрыть пароль" else "Показать пароль")
            }
        }

        errorMessage?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (username.isBlank() || password.isBlank()) {
                    errorMessage = "Заполните все поля"
                    return@Button
                }

                isLoading = true
                errorMessage = null

                scope.launch {
                    val success = withContext(Dispatchers.IO) {
                        if (isLogin) {
                            authManager.login(username, password)
                        } else {
                            authManager.register(username, password)
                        }
                    }
                    if (success) {
                        onLoginSuccess()
                    } else {
                        errorMessage = if (isLogin) {
                            "Неверный логин или пароль"
                        } else {
                            "Пользователь уже существует или неверный формат логина"
                        }
                    }
                    isLoading = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
            } else {
                Text(if (isLogin) "Войти" else "Зарегистрироваться")
            }
        }

        TextButton(onClick = { isLogin = !isLogin; errorMessage = null }) {
            Text(if (isLogin) "Нет аккаунта? Зарегистрируйтесь" else "Уже есть аккаунт? Войдите")
        }
    }
}

@Composable
fun MainScreenContent(
    onLogout: () -> Unit,
    viewModel: CryptoViewModel = viewModel()
) {
    val cryptoData by viewModel.cryptoData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    LaunchedEffect(Unit) {
        if (cryptoData.isEmpty()) {
            viewModel.loadData()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(onClick = onLogout) {
                Text("Выйти")
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Крипта Трекер", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 16.dp))

            when {
                isLoading -> CircularProgressIndicator()
                !errorMessage.isNullOrEmpty() -> Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                cryptoData.isNotEmpty() -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(cryptoData) { crypto ->
                            CryptoItem(crypto = crypto)
                        }
                    }
                }
                else -> Text("Нажмите 'Обновить курс' для загрузки данных")
            }

            Button(
                onClick = { viewModel.loadData() },
                enabled = !isLoading,
                modifier = Modifier.padding(16.dp)
            ) {
                Text("Обновить курс")
            }
        }
    }
}

// 7. Главное приложение
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CryptoTrackerApp()
        }
    }
}

@Composable
fun CryptoTrackerApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val authManager = remember { AuthManager(context) }
    var isLoggedIn by remember { mutableStateOf(authManager.isLoggedIn()) }

    NavHost(
        navController = navController,
        startDestination = if (isLoggedIn) "main_screen" else "auth_screen"
    ) {
        composable("auth_screen") {
            AuthScreen(
                onLoginSuccess = {
                    isLoggedIn = true
                    navController.navigate("main_screen") { popUpTo("auth_screen") { inclusive = true } }
                }
            )
        }
        composable("main_screen") {
            MainScreenContent(
                onLogout = {
                    authManager.logout()
                    isLoggedIn = false
                    navController.navigate("auth_screen") { popUpTo("main_screen") { inclusive = true } }
                }
            )
        }
    }
}
