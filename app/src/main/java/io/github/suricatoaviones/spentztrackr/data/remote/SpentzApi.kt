package io.github.suricatoaviones.spentztrackr.data.remote

import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiAnalysisDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiChatReplyDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiChatRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiImportRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiImportResultDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiReceiptDraftDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiSettingDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiSettingsDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiSettingsRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AiStatementScanDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AnnualReportDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ApiEnvelope
import io.github.suricatoaviones.spentztrackr.data.remote.dto.AuthTokenData
import io.github.suricatoaviones.spentztrackr.data.remote.dto.CardPaymentRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.CategoriesListDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.CategoryRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.CreditCardDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.CreditCardRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.CreditCardsDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.DashboardDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ExpenseRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ExpensesListDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.IdDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.IncomeRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.IncomesListDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.LoginRequest
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ManualRateDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ManualRateRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ProfileRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.RatesDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.RecurringPaymentDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.RecurringPaymentRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.RecurringPaymentsDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.RegisterRequest
import io.github.suricatoaviones.spentztrackr.data.remote.dto.SavingsContributionRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.SavingsGoalDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.SavingsGoalRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.SavingsGoalsDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.SourceRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.SourcesListDataDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.StatementDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.StatementRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.UserDto
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Cliente de la API `/api/v1` del backend. La URL base es un placeholder:
 * [DynamicBaseUrlInterceptor] la reescribe con la que el usuario guardó en
 * settings (docs/05). Filtros según `CategoryController`/api-documentation.
 */
interface SpentzApi {
    // ---------- Auth ----------

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest,
    ): ApiEnvelope<AuthTokenData>

    @POST("auth/register")
    suspend fun register(
        @Body request: RegisterRequest,
    ): ApiEnvelope<AuthTokenData>

    @GET("auth/me")
    suspend fun me(): ApiEnvelope<UserDto>

    @DELETE("auth/logout")
    suspend fun logout(): ApiEnvelope<String?>

    /** Actualiza moneda de visualización y `tracking_type` (docs/05). */
    @PUT("user/profile")
    suspend fun updateProfile(
        @Body request: ProfileRequestDto,
    ): ApiEnvelope<String?>

    // ---------- Dashboard ----------

    @GET("dashboard")
    suspend fun getDashboard(): ApiEnvelope<DashboardDataDto>

    // ---------- Reportes ----------

    @GET("reports")
    suspend fun getAnnualReport(
        @Query("year") year: Int,
    ): ApiEnvelope<AnnualReportDto>

    @GET("reports/statement")
    suspend fun getStatement(
        @Query("from") from: String,
        @Query("to") to: String,
    ): ApiEnvelope<StatementDto>

    // ---------- Gastos ----------

    @GET("expenses")
    suspend fun listExpenses(
        @Query("search") search: String?,
        @Query("currency") currency: String?,
        @Query("category_id") categoryId: Long?,
        @Query("from") from: String?,
        @Query("to") to: String?,
    ): ApiEnvelope<ExpensesListDataDto>

    @POST("expenses")
    suspend fun createExpense(
        @Body request: ExpenseRequestDto,
    ): ApiEnvelope<IdDto>

    @GET("expenses/{id}")
    suspend fun getExpense(
        @Path("id") id: Long,
    ): ApiEnvelope<io.github.suricatoaviones.spentztrackr.data.remote.dto.ExpenseDto>

    @PUT("expenses/{id}")
    suspend fun updateExpense(
        @Path("id") id: Long,
        @Body request: ExpenseRequestDto,
    ): ApiEnvelope<IdDto>

    @DELETE("expenses/{id}")
    suspend fun deleteExpense(
        @Path("id") id: Long,
    ): ApiEnvelope<IdDto>

    // ---------- Ingresos ----------

    @GET("incomes")
    suspend fun listIncomes(
        @Query("search") search: String?,
        @Query("currency") currency: String?,
        @Query("category_id") categoryId: Long?,
        @Query("from") from: String?,
        @Query("to") to: String?,
    ): ApiEnvelope<IncomesListDataDto>

    @POST("incomes")
    suspend fun createIncome(
        @Body request: IncomeRequestDto,
    ): ApiEnvelope<IdDto>

    @GET("incomes/{id}")
    suspend fun getIncome(
        @Path("id") id: Long,
    ): ApiEnvelope<io.github.suricatoaviones.spentztrackr.data.remote.dto.IncomeDto>

    @PUT("incomes/{id}")
    suspend fun updateIncome(
        @Path("id") id: Long,
        @Body request: IncomeRequestDto,
    ): ApiEnvelope<IdDto>

    @DELETE("incomes/{id}")
    suspend fun deleteIncome(
        @Path("id") id: Long,
    ): ApiEnvelope<IdDto>

    // ---------- Categorías ----------

    @GET("categories")
    suspend fun listCategories(): ApiEnvelope<CategoriesListDataDto>

    @POST("categories")
    suspend fun createCategory(
        @Body request: CategoryRequestDto,
    ): ApiEnvelope<IdDto>

    @PUT("categories/{id}")
    suspend fun updateCategory(
        @Path("id") id: Long,
        @Body request: CategoryRequestDto,
    ): ApiEnvelope<IdDto>

    @DELETE("categories/{id}")
    suspend fun deleteCategory(
        @Path("id") id: Long,
    ): ApiEnvelope<IdDto>

    // ---------- Orígenes de pago ----------

    @GET("sources")
    suspend fun listSources(): ApiEnvelope<SourcesListDataDto>

    @POST("sources")
    suspend fun createSource(
        @Body request: SourceRequestDto,
    ): ApiEnvelope<IdDto>

    @PUT("sources/{id}")
    suspend fun updateSource(
        @Path("id") id: Long,
        @Body request: SourceRequestDto,
    ): ApiEnvelope<IdDto>

    @DELETE("sources/{id}")
    suspend fun deleteSource(
        @Path("id") id: Long,
    ): ApiEnvelope<IdDto>

    // ---------- Tasas ----------

    @GET("rates")
    suspend fun getRates(): ApiEnvelope<RatesDataDto>

    @PUT("rates")
    suspend fun saveManualRate(
        @Body request: ManualRateRequestDto,
    ): ApiEnvelope<ManualRateDataDto>

    @POST("rates/sync")
    suspend fun syncRates(): ApiEnvelope<String?>

    // ---------- Recurrentes (F11) ----------

    @GET("recurring-payments")
    suspend fun listRecurringPayments(
        @Query("active") active: Boolean? = null,
        @Query("due") due: Boolean? = null,
    ): ApiEnvelope<RecurringPaymentsDataDto>

    @GET("recurring-payments/{id}")
    suspend fun getRecurringPayment(
        @Path("id") id: Long,
    ): ApiEnvelope<RecurringPaymentDataDto>

    @POST("recurring-payments")
    suspend fun createRecurringPayment(
        @Body request: RecurringPaymentRequestDto,
    ): ApiEnvelope<IdDto>

    @PUT("recurring-payments/{id}")
    suspend fun updateRecurringPayment(
        @Path("id") id: Long,
        @Body request: RecurringPaymentRequestDto,
    ): ApiEnvelope<RecurringPaymentDataDto>

    @DELETE("recurring-payments/{id}")
    suspend fun deleteRecurringPayment(
        @Path("id") id: Long,
    ): ApiEnvelope<IdDto>

    @POST("recurring-payments/{id}/pay")
    suspend fun payRecurringPayment(
        @Path("id") id: Long,
    ): ApiEnvelope<RecurringPaymentDataDto>

    // ---------- Metas de ahorro (F11) ----------

    @GET("savings-goals")
    suspend fun listSavingsGoals(
        @Query("achieved") achieved: Boolean? = null,
    ): ApiEnvelope<SavingsGoalsDataDto>

    @GET("savings-goals/{id}")
    suspend fun getSavingsGoal(
        @Path("id") id: Long,
    ): ApiEnvelope<SavingsGoalDataDto>

    @POST("savings-goals")
    suspend fun createSavingsGoal(
        @Body request: SavingsGoalRequestDto,
    ): ApiEnvelope<IdDto>

    @PUT("savings-goals/{id}")
    suspend fun updateSavingsGoal(
        @Path("id") id: Long,
        @Body request: SavingsGoalRequestDto,
    ): ApiEnvelope<SavingsGoalDataDto>

    @DELETE("savings-goals/{id}")
    suspend fun deleteSavingsGoal(
        @Path("id") id: Long,
    ): ApiEnvelope<IdDto>

    @POST("savings-goals/{id}/contributions")
    suspend fun createSavingsContribution(
        @Path("id") id: Long,
        @Body request: SavingsContributionRequestDto,
    ): ApiEnvelope<IdDto>

    @DELETE("savings-goals/{goalId}/contributions/{contributionId}")
    suspend fun deleteSavingsContribution(
        @Path("goalId") goalId: Long,
        @Path("contributionId") contributionId: Long,
    ): ApiEnvelope<IdDto>

    // ---------- Tarjetas de crédito (F12) ----------

    @GET("credit-cards")
    suspend fun listCreditCards(
        @Query("active") active: Boolean? = null,
    ): ApiEnvelope<CreditCardsDataDto>

    @GET("credit-cards/{id}")
    suspend fun getCreditCard(
        @Path("id") id: Long,
    ): ApiEnvelope<CreditCardDataDto>

    @POST("credit-cards")
    suspend fun createCreditCard(
        @Body request: CreditCardRequestDto,
    ): ApiEnvelope<IdDto>

    @PUT("credit-cards/{id}")
    suspend fun updateCreditCard(
        @Path("id") id: Long,
        @Body request: CreditCardRequestDto,
    ): ApiEnvelope<CreditCardDataDto>

    @DELETE("credit-cards/{id}")
    suspend fun deleteCreditCard(
        @Path("id") id: Long,
    ): ApiEnvelope<IdDto>

    @POST("credit-cards/{id}/statements")
    suspend fun createCreditCardStatement(
        @Path("id") id: Long,
        @Body request: StatementRequestDto,
    ): ApiEnvelope<IdDto>

    @DELETE("credit-cards/{id}/statements/{statementId}")
    suspend fun deleteCreditCardStatement(
        @Path("id") id: Long,
        @Path("statementId") statementId: Long,
    ): ApiEnvelope<IdDto>

    @POST("credit-cards/{id}/payments")
    suspend fun createCreditCardPayment(
        @Path("id") id: Long,
        @Body request: CardPaymentRequestDto,
    ): ApiEnvelope<IdDto>

    @DELETE("credit-cards/{id}/payments/{paymentId}")
    suspend fun deleteCreditCardPayment(
        @Path("id") id: Long,
        @Path("paymentId") paymentId: Long,
    ): ApiEnvelope<IdDto>

    // ---------- Asistente de IA (F13) ----------

    @GET("ai/settings")
    suspend fun aiSettings(): ApiEnvelope<AiSettingsDataDto>

    @PUT("ai/settings")
    suspend fun updateAiSettings(
        @Body request: AiSettingsRequestDto,
    ): ApiEnvelope<AiSettingDto>

    @DELETE("ai/settings")
    suspend fun deleteAiSettings(): ApiEnvelope<Unit>

    @POST("ai/settings/test")
    suspend fun testAiSettings(): ApiEnvelope<AiSettingDto>

    @Multipart
    @POST("ai/receipts/scan")
    suspend fun scanAiReceipt(
        @Part file: MultipartBody.Part,
    ): ApiEnvelope<AiReceiptDraftDto>

    @POST("ai/chat")
    suspend fun askAi(
        @Body request: AiChatRequestDto,
    ): ApiEnvelope<AiChatReplyDto>

    @POST("ai/statement/analyze")
    suspend fun analyzeAiStatement(
        @Query("from") from: String,
        @Query("to") to: String,
    ): ApiEnvelope<AiAnalysisDto>

    @Multipart
    @POST("ai/statements/scan")
    suspend fun scanAiStatement(
        @Part files: List<MultipartBody.Part>,
    ): ApiEnvelope<AiStatementScanDto>

    @POST("ai/statements/import")
    suspend fun importAiStatement(
        @Body request: AiImportRequestDto,
    ): ApiEnvelope<AiImportResultDto>
}
