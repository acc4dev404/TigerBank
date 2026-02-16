package ru.bmstu.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.bmstu.annotation.Measured;  // Правильный импорт
import ru.bmstu.domain.BankAccount;
import ru.bmstu.domain.Category;
import ru.bmstu.domain.Operation;
import ru.bmstu.domain.OperationType;
import ru.bmstu.repository.BankAccountRepository;
import ru.bmstu.repository.CategoryRepository;
import ru.bmstu.repository.OperationRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FinancialService {

    private final BankAccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final OperationRepository operationRepository;

    @Measured
    public BankAccount createAccount(String name) {
        log.info("Creating new account with name: {}", name);
        BankAccount account = new BankAccount(name);
        return accountRepository.save(account);
    }

    @Measured
    public Category createCategory(OperationType type, String name) {
        log.info("Creating new category: {} of type: {}", name, type);
        Category category = new Category(type, name);
        return categoryRepository.save(category);
    }

    @Measured
    public Operation addOperation(OperationType type, UUID accountId, UUID categoryId,
                                  BigDecimal amount, LocalDate date, String description) {
        log.info("Adding operation: {} of amount: {} to account: {}", type, amount, accountId);

        BankAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Счет не найден: " + accountId));

        if (categoryId != null) {
            categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new IllegalArgumentException("Категория не найдена: " + categoryId));
        }

        Operation operation = new Operation(type, accountId, categoryId, amount, date, description);

        account.apply(operation);
        accountRepository.save(account);
        operationRepository.save(operation);

        return operation;
    }

    @Measured
    public BigDecimal calculateNetIncome(LocalDate start, LocalDate end) {
        return operationRepository.findAll().stream()
                .filter(op -> !op.getDate().isBefore(start) && !op.getDate().isAfter(end))
                .map(this::getSignedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Measured
    public BigDecimal calculateNetIncome() {
        return operationRepository.findAll().stream()
                .map(this::getSignedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal getSignedAmount(Operation op) {
        return op.getType() == OperationType.INCOME ? op.getAmount() : op.getAmount().negate();
    }

    @Measured
    public void recalculateBalance(UUID accountId) {
        log.info("Recalculating balance for account: {}", accountId);

        BankAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Счет не найден: " + accountId));

        List<Operation> operations = operationRepository.findByAccountId(accountId);
        account.recalculate(operations);
        accountRepository.save(account);

        log.info("Balance recalculated successfully. New balance: {}", account.getBalance());
    }

    public BankAccount getAccount(UUID id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Счет не найден: " + id));
    }

    public Category getCategory(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Категория не найдена: " + id));
    }

    public List<BankAccount> getAllAccounts() {
        return accountRepository.findAll();
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public List<Operation> getAllOperations() {
        return operationRepository.findAll();
    }

    public String getAccountSummary(UUID accountId) {
        BankAccount account = getAccount(accountId);
        List<Operation> operations = operationRepository.findByAccountId(accountId);

        BigDecimal totalIncome = operations.stream()
                .filter(op -> op.getType() == OperationType.INCOME)
                .map(Operation::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpense = operations.stream()
                .filter(op -> op.getType() == OperationType.EXPENSE)
                .map(Operation::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return String.format("""
            Счет: %s
            Текущий баланс: %s
            Всего доходов: %s
            Всего расходов: %s
            """,
                account.getName(),
                formatAmount(account.getBalance()),
                formatAmount(totalIncome),
                formatAmount(totalExpense));
    }

    private String formatAmount(BigDecimal amount) {
        return String.format("%,.2f ₽", amount);
    }
}