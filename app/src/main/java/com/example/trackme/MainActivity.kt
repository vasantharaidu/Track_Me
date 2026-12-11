package com.example.trackme

import android.graphics.Color.parseColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.trackme.data.AppBackend
import com.example.trackme.model.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { TrackMeApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackMeApp() {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var config by remember { mutableStateOf(AppConfig()) }
    var budgets by remember { mutableStateOf<List<BudgetItem>>(emptyList()) }
    var expenses by remember { mutableStateOf<List<ExpenseItem>>(emptyList()) }
    var messages by remember {
        mutableStateOf(listOf(ChatMessage("ai", "Welcome to Track me! Command me to add expenses, set budgets, or change colors.")))
    }
    var input by remember { mutableStateOf("") }

    suspend fun refresh() {
        runCatching {
            config = AppBackend.getConfig()
            budgets = AppBackend.getBudgets()
            expenses = AppBackend.getExpenses()
        }
    }
    LaunchedEffect(Unit) { refresh() }

    val primary = remember(config.primaryColor) {
        runCatching { Color(parseColor(config.primaryColor)) }.getOrDefault(Color(0xFF0F766E))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(config.appTitle, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = primary, titleContentColor = Color.White)
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Text("📊") }, label = { Text("Budgets") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Text("🤖") }, label = { Text("AI Chat") })
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp)) {
            if (tab == 0) {
                Text("Budget vs. Actual", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(budgets) { b ->
                        val spent = expenses.filter { it.category.equals(b.category, true) }.sumOf { it.amount }
                        val ratio = if (b.limitAmount > 0) (spent / b.limitAmount).toFloat() else 0f
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(b.category, fontWeight = FontWeight.Bold)
                                    Text("${config.currencySymbol}${spent.toInt()} / ${config.currencySymbol}${b.limitAmount.toInt()}")
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp),
                                    color = if (ratio > 1f) Color.Red else primary
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(messages) { m ->
                        Surface(
                            color = if (m.sender == "user") primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(m.text, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("e.g. Spent 250 on Tea under Food") })
                    Button(
                        onClick = {
                            val cmd = input.trim()
                            if (cmd.isNotEmpty()) {
                                input = ""
                                messages = messages + ChatMessage("user", cmd)
                                scope.launch {
                                    val lower = cmd.lowercase()
                                    val reply = when {
                                        Regex("""(?:add|set)\s+([a-zA-Z]+)\s+budget\s+(?:to\s+)?(\d+)""").find(lower) != null -> {
                                            val m = Regex("""(?:add|set)\s+([a-zA-Z]+)\s+budget\s+(?:to\s+)?(\d+)""").find(lower)!!
                                            val cat = m.groupValues[1].replaceFirstChar { it.uppercase() }
                                            val amt = m.groupValues[2].toDouble()
                                            AppBackend.upsertBudget(BudgetItem(category = cat, limitAmount = amt))
                                            "Set $cat budget to ${config.currencySymbol}${amt.toInt()}."
                                        }
                                        Regex("""spent\s+(\d+)\s+on\s+([a-zA-Z0-9 ]+)\s+under\s+([a-zA-Z]+)""").find(lower) != null -> {
                                            val m = Regex("""spent\s+(\d+)\s+on\s+([a-zA-Z0-9 ]+)\s+under\s+([a-zA-Z]+)""").find(lower)!!
                                            val amt = m.groupValues[1].toDouble()
                                            val title = m.groupValues[2].trim().replaceFirstChar { it.uppercase() }
                                            val cat = m.groupValues[3].trim().replaceFirstChar { it.uppercase() }
                                            AppBackend.addExpense(ExpenseItem(title = title, category = cat, amount = amt))
                                            "Logged $title (${config.currencySymbol}${amt.toInt()}) under $cat."
                                        }
                                        lower.contains("blue") -> {
                                            AppBackend.saveConfig(config.copy(primaryColor = "#1D4ED8"))
                                            "Updated Track me theme to Blue."
                                        }
                                        else -> "Try: 'Set Food budget to 12000', 'Spent 250 on Lunch under Food', or 'Change theme to blue'."
                                    }
                                    messages = messages + ChatMessage("ai", reply)
                                    refresh()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primary)
                    ) { Text("Send") }
                }
            }
        }
    }
}
