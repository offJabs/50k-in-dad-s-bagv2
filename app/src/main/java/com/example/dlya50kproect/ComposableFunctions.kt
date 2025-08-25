package com.example.dlya50kproect

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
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
                },
                onOpenFavorites = {
                    navController.navigate("favorites_screen")
                },
                onOpenHistory = { cryptoId ->
                    navController.navigate("history_screen/$cryptoId")
                }
            )
        }
        composable("favorites_screen") {
            FavoritesScreen(
                onBack = { navController.popBackStack() },
                onOpenHistory = { cryptoId ->
                    navController.navigate("history_screen/$cryptoId")
                }
            )
        }
        composable("history_screen/{cryptoId}") { backStackEntry ->
            val cryptoId = backStackEntry.arguments?.getString("cryptoId") ?: ""
            HistoryScreen(
                cryptoId = cryptoId,
                onBack = { navController.popBackStack() }
            )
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

    LaunchedEffect(Unit) {
        val cached = authManager.getCachedCredentials()
        if (cached != null) {
            username = cached.first
            password = cached.second
        }
    }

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
                        authManager.saveCredentials(username, password)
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

        TextButton(onClick = {
            isLogin = !isLogin
            errorMessage = null
            username = ""
            password = ""
        }) {
            Text(if (isLogin) "Нет аккаунта? Зарегистрируйтесь" else "Уже есть аккаунт? Войдите")
        }
    }
}

@Composable
fun MainScreenContent(
    onLogout: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHistory: (String) -> Unit,
    viewModel: CryptoViewModel = viewModel()
) {
    val cryptoData by viewModel.cryptoFlow.collectAsState(initial = emptyList())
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Крипта Трекер",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )

            Row {
                IconButton(onClick = onOpenFavorites) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Избранное",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Button(onClick = onLogout) {
                    Text("Выйти")
                }
            }
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            !errorMessage.isNullOrEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                        Button(
                            onClick = { viewModel.loadData() },
                            modifier = Modifier.padding(top = 16.dp)
                        ) {
                            Text("Попробовать снова")
                        }
                    }
                }
            }

            cryptoData.isNotEmpty() -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(cryptoData) { crypto ->
                            CryptoItem(
                                crypto = crypto,
                                viewModel = viewModel,
                                onOpenHistory = { onOpenHistory(crypto.name) }
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.loadData() },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Обновление...")
                        } else {
                            Text("Обновить курс")
                        }
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Данные не загружены",
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Button(
                            onClick = { viewModel.loadData() },
                            enabled = !isLoading
                        ) {
                            Text("Загрузить данные")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onOpenHistory: (String) -> Unit,
    viewModel: CryptoViewModel = viewModel()
) {
    val cryptoData by viewModel.cryptoFlow.collectAsState(initial = emptyList())
    val favoritesState by viewModel.favorites.collectAsState()

    val favorites = cryptoData.filter { crypto ->
        favoritesState.contains(crypto.name)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Избранное") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, "Назад")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("Нет избранных криптовалют")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(favorites) { crypto ->
                    CryptoItem(
                        crypto = crypto,
                        viewModel = viewModel,
                        onOpenHistory = { onOpenHistory(crypto.name) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    cryptoId: String,
    onBack: () -> Unit,
    viewModel: CryptoViewModel = viewModel()
) {
    val priceHistory by viewModel.getPriceHistory(cryptoId).collectAsState(initial = emptyList())
    val openHistory by viewModel.getOpenHistory(cryptoId).collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("История: $cryptoId") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, "Назад")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(modifier = Modifier.padding(paddingValues)) {
            item {
                Text("История цен:", style = MaterialTheme.typography.headlineSmall)
            }
            items(priceHistory) { record ->
                HistoryItem(
                    type = "Цена",
                    value = "${record.price} USD",
                    timestamp = record.timestamp
                )
            }

            item {
                Text("История открытий:", style = MaterialTheme.typography.headlineSmall)
            }
            items(openHistory) { record ->
                HistoryItem(
                    type = "Открытие",
                    value = "Просмотр",
                    timestamp = record.timestamp
                )
            }
        }
    }
}

@Composable
fun CryptoItem(
    crypto: CryptoCurrency,
    viewModel: CryptoViewModel,
    onOpenHistory: () -> Unit
) {
    val isFavorite by viewModel.favorites.collectAsState()
    val currentIsFavorite = isFavorite.contains(crypto.name)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable {
                viewModel.recordOpenHistory(crypto.name)
                onOpenHistory()
            },
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(crypto.name, style = MaterialTheme.typography.bodyLarge)
                Text("24h: ${crypto.change24h}", style = MaterialTheme.typography.bodySmall)
            }

            Text(
                "$${crypto.price}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            IconButton(
                onClick = {
                    viewModel.toggleFavorite(crypto.name, !currentIsFavorite)
                }
            ) {
                Icon(
                    imageVector = if (currentIsFavorite) Icons.Filled.Favorite else Icons.Outlined.Favorite,
                    contentDescription = "Add to favorites",
                    tint = if (currentIsFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun HistoryItem(type: String, value: String, timestamp: Long) {
    val date = remember(timestamp) {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("$type: $value", style = MaterialTheme.typography.bodyLarge)
                Text(date, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}