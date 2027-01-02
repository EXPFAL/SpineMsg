package com.expfal.yunayu.ui.screen.quickadd

import com.expfal.yunayu.domain.model.Account
import com.expfal.yunayu.domain.model.AccountBalance
import com.expfal.yunayu.domain.model.AccountDeleteImpact
import com.expfal.yunayu.domain.model.AccountFilter
import com.expfal.yunayu.domain.model.CategoryExpense
import com.expfal.yunayu.domain.model.MonthlyBudgetSnapshot
import com.expfal.yunayu.domain.model.QuickAddTemplate
import com.expfal.yunayu.domain.model.RecentTransaction
import com.expfal.yunayu.domain.model.Tag
import com.expfal.yunayu.domain.model.TagDeleteImpact
import com.expfal.yunayu.domain.model.Transaction
import com.expfal.yunayu.domain.model.TransactionType
import com.expfal.yunayu.domain.model.Transfer
import com.expfal.yunayu.domain.model.WindowTotals
import com.expfal.yunayu.domain.repository.AccountRepository
import com.expfal.yunayu.domain.repository.QuickAddTemplateRepository
import com.expfal.yunayu.domain.repository.TagRepository
import com.expfal.yunayu.domain.repository.TransactionRepository
import com.expfal.yunayu.domain.repository.TransferRepository
import com.expfal.yunayu.domain.usecase.AddTransactionUseCase
import com.expfal.yunayu.domain.usecase.GetRecentCategoriesUseCase
import com.expfal.yunayu.domain.usecase.MonthlyBudgetEngine
import com.expfal.yunayu.domain.usecase.RecordTransferUseCase
import com.expfal.yunayu.ui.screen.stream.ComposerPrefillRequest
import com.expfal.yunayu.ui.util.parseAmountToCents
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class QuickAddViewModelTest {

    @JvmField
    @RegisterExtension
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `digit delete and clear update amountText cleanly`() = runTest {
        val vm = viewModel()
        runCurrent()

        vm.onDigit('1')
        vm.onDigit('2')
        vm.onDigit('.')
        vm.onDigit('5')
        assertEquals("12.5", vm.uiState.value.amountText)
        assertEquals(1_250L, parseAmountToCents(vm.uiState.value.amountText))

        vm.onDelete()
        assertEquals("12.", vm.uiState.value.amountText)

        vm.onClear()
        assertEquals("", vm.uiState.value.amountText)
    }

    @Test
    fun `applyTemplate drops missing tag and account and reloads tags when type changes`() = runTest {
        val tagRepo = FakeTagRepository().apply {
            rootTags = listOf(tag(1L, "生活"), tag(8L, "收入"))
            childrenByParent = mapOf(
                1L to listOf(tag(2L, "餐饮", parentId = 1L)),
                8L to listOf(tag(9L, "兼职", parentId = 8L)),
            )
        }
        val accountRepo = FakeAccountRepository().apply {
            accounts = listOf(Account(id = 5L, name = "微信"))
        }
        val vm = viewModel(tagRepo = tagRepo, accountRepo = accountRepo)
        runCurrent()

        vm.applyTemplate(
            QuickAddTemplate(1L, "午饭", 1_200L, TransactionType.EXPENSE, 2L, 5L, "午饭"),
        )
        runCurrent()
        assertEquals(TransactionType.EXPENSE, vm.uiState.value.transactionType)
        assertEquals(2L, vm.uiState.value.selectedTagId)
        assertEquals(5L, vm.uiState.value.selectedAccountId)

        vm.applyTemplate(
            QuickAddTemplate(2L, "兼职", 5_000L, TransactionType.INCOME, 99L, 77L, "兼职"),
        )
        runCurrent()
        assertEquals(TransactionType.INCOME, vm.uiState.value.transactionType)
        assertEquals(9L, vm.uiState.value.selectedTagId)
        assertNull(vm.uiState.value.selectedAccountId)
    }

    @Test
    fun `save persists transaction remembers account and emits Saved`() = runTest {
        val txRepo = FakeTransactionRepository()
        val accountRepo = FakeAccountRepository().apply {
            accounts = listOf(Account(id = 5L, name = "微信"))
        }
        val vm = viewModel(txRepo = txRepo, accountRepo = accountRepo)
        runCurrent()

        val events = mutableListOf<QuickAddEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.events.collect { events += it }
        }

        vm.onDigit('2')
        vm.onDigit('8')
        vm.onSelectAccount(5L)
        vm.onManualNoteChange("午饭")
        vm.onSave()
        runCurrent()

        assertEquals(1, txRepo.added.size)
        assertEquals(2_800L, txRepo.added.single().amountCents)
        assertEquals(5L, txRepo.added.single().accountId)
        assertEquals("午饭", txRepo.added.single().note)
        assertEquals(5L, accountRepo.savedLastUsed)
        assertEquals(1, events.size)
        assertTrue(events.single() is QuickAddEvent.Saved)
    }

    @Test
    fun `amount above threshold requests confirm before saving`() = runTest {
        val txRepo = FakeTransactionRepository()
        val vm = viewModel(txRepo = txRepo)
        runCurrent()

        vm.onDigit('2')
        vm.onDigit('0')
        vm.onDigit('0')
        vm.onSave()
        runCurrent()

        assertTrue(vm.uiState.value.confirmRequested)
        assertTrue(txRepo.added.isEmpty())

        vm.onConfirmNecessary()
        runCurrent()

        assertFalse(vm.uiState.value.confirmRequested)
        assertEquals(1, txRepo.added.size)
        assertEquals(20_000L, txRepo.added.single().amountCents)
    }

    @Test
    fun `transfer validates distinct accounts and persists`() = runTest {
        val transferRepo = FakeTransferRepository()
        val vm = viewModel(transferRepo = transferRepo)
        runCurrent()

        vm.setTransferMode()
        vm.onDigit('5')
        vm.onDigit('0')
        vm.onSelectFromAccount(1L)
        vm.onSelectToAccount(1L)
        vm.onSave()
        runCurrent()
        assertEquals("转出与转入账户不能相同", vm.uiState.value.transferError)
        assertTrue(transferRepo.inserted.isEmpty())

        vm.onSelectToAccount(2L)
        vm.onSave()
        runCurrent()
        assertEquals(1, transferRepo.inserted.size)
        assertEquals(5_000L, transferRepo.inserted.single().amountCents)
    }

    @Test
    fun `saveCurrentAsTemplate and deleteTemplate update templates list`() = runTest {
        val templateRepo = FakeQuickAddTemplateRepository()
        val vm = viewModel(templateRepo = templateRepo)
        runCurrent()

        vm.onDigit('7')
        vm.onManualNoteChange("早餐")
        vm.saveCurrentAsTemplate()
        runCurrent()

        assertEquals(1, vm.uiState.value.templates.size)
        assertEquals("早餐", vm.uiState.value.templates.single().name)

        vm.deleteTemplate(vm.uiState.value.templates.single().id)
        runCurrent()
        assertTrue(vm.uiState.value.templates.isEmpty())
    }

    @Test
    fun `saves arithmetic expression directly and evaluates on equals`() = runTest {
        val txRepo = FakeTransactionRepository()
        val vm = viewModel(txRepo = txRepo)
        runCurrent()

        "12".forEach(vm::onDigit)
        vm.onOperator('+')
        "8".forEach(vm::onDigit)
        vm.onSave()
        runCurrent()

        assertEquals(2_000L, txRepo.added.single().amountCents)

        "30".forEach(vm::onDigit)
        vm.onOperator('÷')
        "2".forEach(vm::onDigit)
        vm.onEvaluate()
        assertEquals("15", vm.uiState.value.amountText)
        vm.onSave()
        runCurrent()

        assertEquals(listOf(2_000L, 1_500L), txRepo.added.map { it.amountCents })
    }

    @Test
    fun `saveCurrentAsTemplate emits TemplateSaved supports custom name and falls back when blank`() = runTest {
        val templateRepo = FakeQuickAddTemplateRepository()
        val vm = viewModel(templateRepo = templateRepo)
        runCurrent()

        val events = mutableListOf<QuickAddEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.events.collect { events += it }
        }

        vm.onDigit('7')
        vm.onManualNoteChange("早餐")
        vm.saveCurrentAsTemplate("  早点  ")
        runCurrent()

        assertFalse(vm.uiState.value.templateBusy)
        assertEquals("早点", vm.uiState.value.templates.single().name)
        assertEquals(QuickAddEvent.TemplateSaved("早点"), events.last())

        vm.saveCurrentAsTemplate("   ")
        runCurrent()

        assertFalse(vm.uiState.value.templateBusy)
        assertEquals(2, vm.uiState.value.templates.size)
        assertEquals("早餐", vm.uiState.value.templates.last().name)
        assertEquals(QuickAddEvent.TemplateSaved("早餐"), events.last())
    }

    @Test
    fun `saveCurrentAsTemplate and deleteTemplate emit failures and reset templateBusy`() = runTest {
        val templateRepo = FakeQuickAddTemplateRepository().apply {
            failOnUpsert = true
            failOnDelete = true
        }
        val vm = viewModel(templateRepo = templateRepo)
        runCurrent()

        val events = mutableListOf<QuickAddEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.events.collect { events += it }
        }

        vm.onDigit('8')
        vm.saveCurrentAsTemplate("咖啡")
        runCurrent()

        assertFalse(vm.uiState.value.templateBusy)
        assertEquals(QuickAddEvent.TemplateSaveFailed, events.last())

        vm.deleteTemplate(1L)
        runCurrent()

        assertFalse(vm.uiState.value.templateBusy)
        assertEquals(QuickAddEvent.TemplateDeleteFailed, events.last())
    }

    @Test
    fun `deleteTemplate emits TemplateDeleted and transfer mode ignores saveCurrentAsTemplate`() = runTest {
        val templateRepo = FakeQuickAddTemplateRepository()
        val vm = viewModel(templateRepo = templateRepo)
        runCurrent()

        val events = mutableListOf<QuickAddEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.events.collect { events += it }
        }

        vm.onDigit('9')
        vm.saveCurrentAsTemplate("夜宵")
        runCurrent()
        val savedId = vm.uiState.value.templates.single().id

        vm.setTransferMode()
        vm.saveCurrentAsTemplate("x")
        runCurrent()
        assertEquals(1, vm.uiState.value.templates.size)

        vm.deleteTemplate(savedId)
        runCurrent()
        assertFalse(vm.uiState.value.templateBusy)
        assertTrue(vm.uiState.value.templates.isEmpty())
        assertEquals(QuickAddEvent.TemplateDeleted, events.last())
    }

    @Test
    fun `applyTemplate emits TemplateApplied after state update`() = runTest {
        val vm = viewModel()
        runCurrent()

        val events = mutableListOf<QuickAddEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.events.collect { events += it }
        }

        val template = QuickAddTemplate(42L, "午饭", 1_500L, TransactionType.EXPENSE, null, null, "午饭")
        vm.applyTemplate(template)
        runCurrent()

        assertEquals("15", vm.uiState.value.amountText)
        assertEquals(QuickAddEvent.TemplateApplied(42L), events.last())
    }

    @Test
    fun `custom occurredAt is persisted for expense and transfer then reset`() = runTest {
        val txRepo = FakeTransactionRepository()
        val transferRepo = FakeTransferRepository()
        val accountRepo = FakeAccountRepository().apply {
            accounts = listOf(Account(1L, "微信"), Account(2L, "支付宝"))
        }
        val vm = viewModel(txRepo = txRepo, accountRepo = accountRepo, transferRepo = transferRepo)
        runCurrent()

        val customTime = 1_735_000_000_000L
        vm.onOccurredAtChange(customTime)
        "10".forEach(vm::onDigit)
        vm.onSave()
        runCurrent()

        assertEquals(customTime, txRepo.added.single().occurredAt)
        assertEquals(null, vm.uiState.value.occurredAt)

        val transferTime = 1_734_000_000_000L
        vm.setTransferMode()
        vm.onSelectFromAccount(1L)
        vm.onSelectToAccount(2L)
        vm.onOccurredAtChange(transferTime)
        "20".forEach(vm::onDigit)
        vm.onSave()
        runCurrent()

        assertEquals(transferTime, transferRepo.inserted.single().occurredAt)
        assertEquals(null, vm.uiState.value.occurredAt)
    }

    @Test
    fun `resetForOpen null restores defaults with suggested tag and last used account`() = runTest {
        val tagRepo = FakeTagRepository().apply {
            rootTags = listOf(tag(1L, "生活"))
            childrenByParent = mapOf(1L to listOf(tag(2L, "餐饮", parentId = 1L), tag(3L, "通勤", parentId = 1L)))
            recentTagsByType = mapOf(TransactionType.EXPENSE to listOf(tag(2L, "餐饮", parentId = 1L)))
        }
        val accountRepo = FakeAccountRepository().apply {
            accounts = listOf(Account(5L, "微信"), Account(6L, "银行卡"))
            lastUsed = 5L
        }
        val vm = viewModel(tagRepo = tagRepo, accountRepo = accountRepo)
        runCurrent()

        vm.onDigit('9')
        vm.onManualNoteChange("旧备注")
        vm.onSelectAccount(6L)
        vm.onSelectTag(3L)

        vm.resetForOpen(null)
        runCurrent()

        val state = vm.uiState.value
        assertEquals("", state.amountText)
        assertEquals("", state.manualNote)
        assertEquals(TransactionType.EXPENSE, state.transactionType)
        assertFalse(state.transferMode)
        assertEquals(2L, state.selectedTagId)
        assertEquals(5L, state.selectedAccountId)
        assertNull(state.occurredAt)
    }

    @Test
    fun `resetForOpen prefills expense fields and leaves occurredAt null`() = runTest {
        val tagRepo = FakeTagRepository().apply {
            rootTags = listOf(tag(1L, "生活"))
            childrenByParent = mapOf(1L to listOf(tag(2L, "餐饮", parentId = 1L)))
        }
        val accountRepo = FakeAccountRepository().apply {
            accounts = listOf(Account(5L, "微信"), Account(6L, "支付宝"))
            lastUsed = 6L
        }
        val vm = viewModel(tagRepo = tagRepo, accountRepo = accountRepo)
        runCurrent()

        vm.resetForOpen(
            ComposerPrefillRequest(
                requestId = 100L,
                isTransfer = false,
                type = TransactionType.EXPENSE,
                amountCents = 1_850L,
                tagId = 2L,
                accountId = 5L,
                note = "食堂黄焖鸡",
            ),
        )
        runCurrent()

        val state = vm.uiState.value
        assertFalse(state.transferMode)
        assertEquals(TransactionType.EXPENSE, state.transactionType)
        assertEquals("18.5", state.amountText)
        assertEquals(2L, state.selectedTagId)
        assertEquals(5L, state.selectedAccountId)
        assertEquals("食堂黄焖鸡", state.manualNote)
        assertNull(state.occurredAt)
    }

    @Test
    fun `resetForOpen with null tagId is not overwritten by async suggested tags`() = runTest {
        val tagsGate = CompletableDeferred<Unit>()
        val tagRepo = FakeTagRepository().apply {
            rootTags = listOf(tag(1L, "生活"))
            childrenByParent = mapOf(1L to listOf(tag(2L, "餐饮", parentId = 1L)))
            recentTagsByType = mapOf(TransactionType.EXPENSE to listOf(tag(2L, "餐饮", parentId = 1L)))
            recentTagsGate = tagsGate
        }
        val vm = viewModel(tagRepo = tagRepo)
        tagsGate.complete(Unit)
        runCurrent()

        val nextGate = CompletableDeferred<Unit>()
        tagRepo.recentTagsGate = nextGate
        vm.resetForOpen(
            ComposerPrefillRequest(
                requestId = 101L,
                isTransfer = false,
                type = TransactionType.EXPENSE,
                amountCents = 1_000L,
                tagId = null,
                accountId = null,
                note = "未分类记一笔",
            ),
        )
        runCurrent()
        assertNull(vm.uiState.value.selectedTagId)

        nextGate.complete(Unit)
        runCurrent()
        assertNull(vm.uiState.value.selectedTagId)
        assertTrue(vm.uiState.value.suggestedTags.isNotEmpty())
    }

    @Test
    fun `resetForOpen with null accountId is not overwritten by async reloadAccounts`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val accountRepo = FakeAccountRepository().apply {
            accounts = listOf(Account(5L, "微信"))
            lastUsed = 5L
            accountsGate = gate
        }
        val vm = viewModel(accountRepo = accountRepo)
        gate.complete(Unit)
        runCurrent()

        val reloadGate = CompletableDeferred<Unit>()
        accountRepo.accountsGate = reloadGate
        vm.resetForOpen(
            ComposerPrefillRequest(
                requestId = 102L,
                isTransfer = false,
                type = TransactionType.EXPENSE,
                amountCents = 2_000L,
                tagId = null,
                accountId = null,
                note = null,
            ),
        )
        runCurrent()
        assertNull(vm.uiState.value.selectedAccountId)

        reloadGate.complete(Unit)
        runCurrent()
        assertNull(vm.uiState.value.selectedAccountId)
    }

    @Test
    fun `resetForOpen prefills income without clearing tagId via setType`() = runTest {
        val tagRepo = FakeTagRepository().apply {
            rootTags = listOf(tag(8L, "收入"))
            childrenByParent = mapOf(8L to listOf(tag(9L, "兼职", parentId = 8L)))
            recentTagsByType = mapOf(TransactionType.INCOME to listOf(tag(10L, "奖金", parentId = 8L)))
        }
        val vm = viewModel(tagRepo = tagRepo)
        runCurrent()

        vm.resetForOpen(
            ComposerPrefillRequest(
                requestId = 103L,
                isTransfer = false,
                type = TransactionType.INCOME,
                amountCents = 12_000L,
                tagId = 9L,
                accountId = null,
                note = "海报设计",
            ),
        )
        runCurrent()

        val state = vm.uiState.value
        assertEquals(TransactionType.INCOME, state.transactionType)
        assertEquals(9L, state.selectedTagId)
        assertEquals("120", state.amountText)
        assertEquals("海报设计", state.manualNote)
    }

    @Test
    fun `resetForOpen prefills transfer mode and both accounts`() = runTest {
        val accountRepo = FakeAccountRepository().apply {
            accounts = listOf(Account(1L, "微信"), Account(2L, "银行卡"))
        }
        val vm = viewModel(accountRepo = accountRepo)
        runCurrent()

        vm.resetForOpen(
            ComposerPrefillRequest(
                requestId = 104L,
                isTransfer = true,
                amountCents = 50_000L,
                fromAccountId = 2L,
                toAccountId = 1L,
                note = "提现",
            ),
        )
        runCurrent()

        val state = vm.uiState.value
        assertTrue(state.transferMode)
        assertEquals("500", state.amountText)
        assertEquals(2L, state.fromAccountId)
        assertEquals(1L, state.toAccountId)
        assertEquals("提现", state.transferNote)
        assertNull(state.occurredAt)
    }

    @Test
    fun `resetForOpen loads allTagsByRoot when prefilled tag is outside suggested tags`() = runTest {
        val root = tag(1L, "生活")
        val suggested = tag(2L, "餐饮", parentId = 1L)
        val nonSuggested = tag(3L, "书本", parentId = 1L)
        val tagRepo = FakeTagRepository().apply {
            rootTags = listOf(root)
            childrenByParent = mapOf(1L to listOf(suggested, nonSuggested))
            recentTagsByType = mapOf(TransactionType.EXPENSE to listOf(suggested))
        }
        val vm = viewModel(tagRepo = tagRepo)
        runCurrent()

        vm.resetForOpen(
            ComposerPrefillRequest(
                requestId = 105L,
                isTransfer = false,
                type = TransactionType.EXPENSE,
                amountCents = 3_500L,
                tagId = 3L,
                accountId = null,
                note = "买书",
            ),
        )
        runCurrent()

        val state = vm.uiState.value
        assertEquals(3L, state.selectedTagId)
        assertTrue(state.allTagsByRoot[root].orEmpty().any { it.id == 3L })
    }

    private fun tag(id: Long, name: String, parentId: Long? = null) =
        Tag(id = id, name = name, parentId = parentId)

    private fun viewModel(
        tagRepo: TagRepository = FakeTagRepository(),
        txRepo: TransactionRepository = FakeTransactionRepository(),
        accountRepo: AccountRepository = FakeAccountRepository(),
        transferRepo: TransferRepository = FakeTransferRepository(),
        templateRepo: QuickAddTemplateRepository = FakeQuickAddTemplateRepository(),
    ): QuickAddViewModel {
        val vm = QuickAddViewModel(
            accountRepository = accountRepo,
            tagRepository = tagRepo,
            getRecentCategoriesUseCase = GetRecentCategoriesUseCase(tagRepo),
            addTransactionUseCase = AddTransactionUseCase(txRepo),
            recordTransferUseCase = RecordTransferUseCase(transferRepo),
            monthlyBudgetEngine = FakeBudgetEngine(),
            templateRepository = templateRepo,
        )
        vm.resetForOpen()
        return vm
    }

    private class FakeBudgetEngine : MonthlyBudgetEngine {
        override fun observeSnapshot(today: LocalDate): Flow<MonthlyBudgetSnapshot> =
            flowOf(MonthlyBudgetSnapshot(100_000L, 20_000L, 80_000L, 10, 25_000L, 5_000L, 20_000L, 0L))
    }

    private class FakeAccountRepository : AccountRepository {
        var accounts: List<Account> = emptyList()
        var lastUsed: Long? = null
        var savedLastUsed: Long? = null
        var accountsGate: CompletableDeferred<Unit>? = null
        override fun observeAccounts(): Flow<List<Account>> = flowOf(accounts)
        override suspend fun getAccounts(): List<Account> {
            accountsGate?.await()
            return accounts
        }
        override fun observeBalances(): Flow<List<AccountBalance>> = flowOf(emptyList())
        override suspend fun addAccount(name: String): Long = 0L
        override suspend fun addAccount(name: String, initialBalanceCents: Long): Long = 0L
        override suspend fun renameAccount(id: Long, newName: String) = Unit
        override suspend fun updateAccount(id: Long, newName: String, initialBalanceCents: Long) = Unit
        override suspend fun getDeleteImpact(id: Long): AccountDeleteImpact = AccountDeleteImpact(0)
        override suspend fun deleteAccount(id: Long) = Unit
        override fun observeLastUsedAccountId(): Flow<Long?> = flowOf(lastUsed)
        override suspend fun saveLastUsedAccountId(id: Long?) {
            savedLastUsed = id
        }
        override suspend fun updateInitialBalance(accountId: Long, cents: Long) = Unit
    }

    private class FakeTagRepository : TagRepository {
        var rootTags: List<Tag> = listOf(Tag(1L, "生活", null))
        var childrenByParent: Map<Long, List<Tag>> = mapOf(1L to listOf(Tag(2L, "餐饮", 1L)))
        var recentTagsByType: Map<TransactionType, List<Tag>> = emptyMap()
        var recentTagsGate: CompletableDeferred<Unit>? = null
        override fun observeAll(): Flow<List<Tag>> = flowOf(rootTags + childrenByParent.values.flatten())
        override fun observeChildren(parentId: Long?): Flow<List<Tag>> = flowOf(emptyList())
        override suspend fun getChildren(parentId: Long?): List<Tag> =
            if (parentId == null) rootTags else childrenByParent[parentId].orEmpty()
        override suspend fun getRecentUsedTags(sinceEpochMillis: Long, type: TransactionType, limit: Int): List<Tag> {
            recentTagsGate?.await()
            return recentTagsByType[type].orEmpty()
        }
        override suspend fun updateSortOrder(tags: List<Tag>) = Unit
        override suspend fun addSubTag(parentId: Long, name: String, icon: String?): Long = 100L
        override suspend fun addRootTag(name: String, icon: String?): Long = 0L
        override suspend fun renameTag(tagId: Long, newName: String) = Unit
        override suspend fun getDeleteImpact(tagId: Long): TagDeleteImpact = TagDeleteImpact(0, 0, emptyList())
        override suspend fun deleteTag(tagId: Long) = Unit
    }

    private class FakeTransactionRepository : TransactionRepository {
        val added = mutableListOf<Transaction>()
        override suspend fun add(transaction: Transaction): Long {
            added += transaction
            return added.size.toLong()
        }
        override suspend fun delete(transactionId: Long) = Unit
        override fun observeExpenseSumBetween(startInclusiveMs: Long, endExclusiveMs: Long): Flow<Long> = flowOf(0L)
        override fun observeIncomeSumExcludingTagBetween(
            startInclusiveMs: Long,
            endExclusiveMs: Long,
            excludedTagName: String,
        ): Flow<Long> = flowOf(0L)
        override fun observeRecent(limit: Int): Flow<List<RecentTransaction>> = flowOf(emptyList())
        override fun observeHeldCents(): Flow<Long> = flowOf(0L)
        override suspend fun getWindowTotals(startInclusiveMs: Long, endExclusiveMs: Long): WindowTotals =
            WindowTotals(0L, 0L)
        override suspend fun getExpenseByCategory(startInclusiveMs: Long, endExclusiveMs: Long): List<CategoryExpense> =
            emptyList()
        override fun observeFiltered(
            startInclusiveMs: Long?,
            endExclusiveMs: Long?,
            tagIds: List<Long>,
            noteKeyword: String?,
            accountFilter: AccountFilter,
            limit: Int,
            type: TransactionType?,
            uncategorizedOnly: Boolean,
        ): Flow<List<RecentTransaction>> = flowOf(emptyList())
        override fun observeUncategorizedCount(): Flow<Int> = flowOf(0)
        override suspend fun getUncategorized(): List<RecentTransaction> = emptyList()
        override suspend fun assignTags(assignments: Map<Long, List<Long>>) = Unit
        override suspend fun getOccurredAtsByTagIds(tagIds: List<Long>): List<Long> = emptyList()
        override suspend fun getById(id: Long): Transaction? = null
        override suspend fun updateTransaction(transaction: Transaction) = Unit
        override suspend fun countUncategorizedBetween(startInclusiveMs: Long, endExclusiveMs: Long): Int = 0
        override suspend fun getMaxExpenseCentsBetween(startInclusiveMs: Long, endExclusiveMs: Long): Long? = null
        override suspend fun getBetween(startInclusiveMs: Long, endExclusiveMs: Long): List<RecentTransaction> =
            emptyList()
    }

    private class FakeTransferRepository : TransferRepository {
        val inserted = mutableListOf<Transfer>()
        override fun observeTransfers(): Flow<List<Transfer>> = flowOf(emptyList())
        override fun observeFiltered(
            startInclusiveMs: Long?,
            endExclusiveMs: Long?,
            limit: Int,
        ): Flow<List<Transfer>> = flowOf(emptyList())
        override suspend fun getById(id: Long): Transfer? = null
        override suspend fun updateTransfer(transfer: Transfer) = Unit
        override suspend fun insertTransfer(transfer: Transfer): Long {
            inserted += transfer
            return inserted.size.toLong()
        }
        override suspend fun deleteById(id: Long) = Unit
    }

    private class FakeQuickAddTemplateRepository : QuickAddTemplateRepository {
        private val templates = MutableStateFlow<List<QuickAddTemplate>>(emptyList())
        var failOnUpsert: Boolean = false
        var failOnDelete: Boolean = false
        override fun observeAll(): Flow<List<QuickAddTemplate>> = templates
        override suspend fun upsert(template: QuickAddTemplate): Long {
            if (failOnUpsert) throw IllegalStateException("upsert failed")
            val id = if (template.id == 0L) (templates.value.maxOfOrNull { it.id } ?: 0L) + 1 else template.id
            templates.value = templates.value.filterNot { it.id == id } + template.copy(id = id)
            return id
        }
        override suspend fun delete(id: Long) {
            if (failOnDelete) throw IllegalStateException("delete failed")
            templates.value = templates.value.filterNot { it.id == id }
        }
    }
}

/** 将 [Dispatchers.Main] 替换为测试调度器，使 [androidx.lifecycle.viewModelScope] 可运行于 JVM 单测。 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : BeforeEachCallback, AfterEachCallback {

    override fun beforeEach(context: ExtensionContext) {
        Dispatchers.setMain(dispatcher)
    }

    override fun afterEach(context: ExtensionContext) {
        Dispatchers.resetMain()
    }
}
