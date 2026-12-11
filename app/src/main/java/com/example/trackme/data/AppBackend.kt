package com.example.trackme.data
import com.example.trackme.BuildConfig
import com.example.trackme.model.*
import io.supabase.createSupabaseClient
import io.supabase.postgrest.Postgrest
import io.supabase.postgrest.from

object AppBackend {
    val supabase = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) { install(Postgrest) }

    suspend fun getBudgets(): List<BudgetItem> = supabase.from("budgets").select().decodeList()
    suspend fun upsertBudget(item: BudgetItem) { supabase.from("budgets").upsert(item) }
    suspend fun deleteBudget(cat: String) { supabase.from("budgets").delete { filter { eq("category", cat) } } }
    suspend fun getExpenses(): List<ExpenseItem> = supabase.from("expenses").select().decodeList()
    suspend fun addExpense(item: ExpenseItem) { supabase.from("expenses").insert(item) }
    suspend fun getConfig(): AppConfig = runCatching {
        supabase.from("app_config").select().decodeSingle<AppConfig>()
    }.getOrDefault(AppConfig())
    suspend fun saveConfig(cfg: AppConfig) { supabase.from("app_config").upsert(cfg) }
}
