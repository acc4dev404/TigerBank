package ru.bmstu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.bmstu.domain.BankAccount;
import ru.bmstu.domain.Category;
import ru.bmstu.domain.Operation;
import ru.bmstu.domain.OperationType;
import ru.bmstu.repository.implementation.InMemoryBankAccountRepository;
import ru.bmstu.repository.implementation.InMemoryCategoryRepository;
import ru.bmstu.repository.implementation.InMemoryOperationRepository;
import ru.bmstu.service.FinancialService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FinancialServiceTest {

    private FinancialService financialService;
    private InMemoryBankAccountRepository accountRepo;
    private InMemoryCategoryRepository categoryRepo;
    private InMemoryOperationRepository operationRepo;

    @BeforeEach
    void setUp() {
        // Создаем чистые репозитории для каждого теста
        accountRepo = new InMemoryBankAccountRepository();
        categoryRepo = new InMemoryCategoryRepository();
        operationRepo = new InMemoryOperationRepository();

        financialService = new FinancialService(accountRepo, categoryRepo, operationRepo);
    }

    @Test
    void shouldCreateAccount() {
        // Act
        BankAccount account = financialService.createAccount("Тестовый счет");

        // Assert
        assertNotNull(account);
        assertNotNull(account.getId());
        assertEquals("Тестовый счет", account.getName());
        assertEquals(BigDecimal.ZERO, account.getBalance());

        // Проверяем, что счет сохранился в репозитории
        assertTrue(accountRepo.findById(account.getId()).isPresent());
    }

    @Test
    void shouldCreateCategory() {
        // Act
        Category category = financialService.createCategory(OperationType.INCOME, "Зарплата");

        // Assert
        assertNotNull(category);
        assertNotNull(category.getId());
        assertEquals(OperationType.INCOME, category.getType());
        assertEquals("Зарплата", category.getName());

        // Проверяем сохранение
        assertTrue(categoryRepo.findById(category.getId()).isPresent());
    }

    @Test
    void shouldAddIncomeOperation() {
        // Arrange
        BankAccount account = financialService.createAccount("Счет");
        Category category = financialService.createCategory(OperationType.INCOME, "Зарплата");

        // Act
        Operation operation = financialService.addOperation(
                OperationType.INCOME,
                account.getId(),
                category.getId(),
                new BigDecimal("50000"),
                LocalDate.now(),
                "Зарплата за март"
        );

        // Assert
        assertNotNull(operation);
        assertEquals(OperationType.INCOME, operation.getType());
        assertEquals(account.getId(), operation.getAccountId());
        assertEquals(category.getId(), operation.getCategoryId());
        assertEquals(new BigDecimal("50000"), operation.getAmount());

        // Проверяем обновление баланса
        BankAccount updatedAccount = financialService.getAccount(account.getId());
        assertEquals(new BigDecimal("50000"), updatedAccount.getBalance());

        // Проверяем сохранение операции
        assertTrue(operationRepo.findById(operation.getId()).isPresent());
    }

    @Test
    void shouldAddExpenseOperation() {
        // Arrange
        BankAccount account = financialService.createAccount("Счет");
        Category category = financialService.createCategory(OperationType.EXPENSE, "Продукты");

        // Сначала добавим доход
        financialService.addOperation(
                OperationType.INCOME,
                account.getId(),
                null,
                new BigDecimal("50000"),
                LocalDate.now(),
                "Доход"
        );

        // Act
        Operation operation = financialService.addOperation(
                OperationType.EXPENSE,
                account.getId(),
                category.getId(),
                new BigDecimal("3000"),
                LocalDate.now(),
                "Продукты в Пятерочке"
        );

        // Assert
        assertNotNull(operation);
        assertEquals(OperationType.EXPENSE, operation.getType());

        // Проверяем правильный расчет баланса (50000 - 3000 = 47000)
        BankAccount updatedAccount = financialService.getAccount(account.getId());
        assertEquals(new BigDecimal("47000"), updatedAccount.getBalance());
    }

    @Test
    void shouldCalculateNetIncome() {
        // Arrange
        BankAccount account = financialService.createAccount("Счет");

        // Добавляем операции
        financialService.addOperation(
                OperationType.INCOME, account.getId(), null,
                new BigDecimal("50000"), LocalDate.now(), "Доход 1"
        );
        financialService.addOperation(
                OperationType.INCOME, account.getId(), null,
                new BigDecimal("30000"), LocalDate.now(), "Доход 2"
        );
        financialService.addOperation(
                OperationType.EXPENSE, account.getId(), null,
                new BigDecimal("20000"), LocalDate.now(), "Расход"
        );

        // Act
        BigDecimal netIncome = financialService.calculateNetIncome();

        // Assert (50000 + 30000 - 20000 = 60000)
        assertEquals(new BigDecimal("60000"), netIncome);
    }

    @Test
    void shouldCalculateNetIncomeForPeriod() {
        // Arrange
        BankAccount account = financialService.createAccount("Счет");

        LocalDate jan15 = LocalDate.of(2024, 1, 15);
        LocalDate feb15 = LocalDate.of(2024, 2, 15);
        LocalDate mar15 = LocalDate.of(2024, 3, 15);

        financialService.addOperation(
                OperationType.INCOME, account.getId(), null,
                new BigDecimal("50000"), jan15, "Январь"
        );
        financialService.addOperation(
                OperationType.INCOME, account.getId(), null,
                new BigDecimal("60000"), feb15, "Февраль"
        );
        financialService.addOperation(
                OperationType.INCOME, account.getId(), null,
                new BigDecimal("70000"), mar15, "Март"
        );

        // Act - только за февраль
        BigDecimal febIncome = financialService.calculateNetIncome(
                LocalDate.of(2024, 2, 1),
                LocalDate.of(2024, 2, 29)
        );

        // Assert
        assertEquals(new BigDecimal("60000"), febIncome);
    }

    @Test
    void shouldRecalculateBalance() {
        // Arrange
        BankAccount account = financialService.createAccount("Счет");

        // Добавляем операции
        financialService.addOperation(
                OperationType.INCOME, account.getId(), null,
                new BigDecimal("50000"), LocalDate.now(), "Доход"
        );
        financialService.addOperation(
                OperationType.EXPENSE, account.getId(), null,
                new BigDecimal("10000"), LocalDate.now(), "Расход"
        );

        // Act
        financialService.recalculateBalance(account.getId());
        BankAccount recalculated = financialService.getAccount(account.getId());

        // Assert (50000 - 10000 = 40000)
        assertEquals(new BigDecimal("40000"), recalculated.getBalance());
    }

    @Test
    void shouldThrowExceptionWhenAccountNotFound() {
        // Arrange
        UUID nonExistentId = UUID.randomUUID();

        // Act & Assert
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            financialService.getAccount(nonExistentId);
        });

        assertTrue(exception.getMessage().contains("Счет не найден"));
    }

}