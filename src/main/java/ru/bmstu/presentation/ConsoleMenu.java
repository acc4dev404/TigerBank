package ru.bmstu.presentation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import ru.bmstu.domain.BankAccount;
import ru.bmstu.domain.Category;
import ru.bmstu.domain.Operation;
import ru.bmstu.domain.OperationType;
import ru.bmstu.service.AnalyticsService;
import ru.bmstu.service.FileService;
import ru.bmstu.service.FinancialService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConsoleMenu implements CommandLineRunner {

    private final FinancialService financialService;
    private final FileService fileService;
    private final AnalyticsService analyticsService;

    private final Scanner scanner = new Scanner(System.in);
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private BankAccount currentAccount;

    @Override
    public void run(String... args) {
        printWelcomeMessage();
        initializeData();
        mainLoop();
    }

    private void printWelcomeMessage() {
        System.out.println("""
            ╔═════════════════════════════════════════════════╗
            ║                   ТИГРБАНК                      ║
            ║         Система учета личных финансов           ║
            ║              Московский зоопарк                 ║
            ╚═════════════════════════════════════════════════╝
            """);
    }

    private void initializeData() {
        List<BankAccount> accounts = financialService.getAllAccounts();
        if (accounts.isEmpty()) {
            currentAccount = financialService.createAccount("Основной счет");
            createDefaultCategories();
            log.info("Initialized default account and categories");
        } else {
            currentAccount = accounts.get(0);
        }
    }

    private void createDefaultCategories() {
        financialService.createCategory(OperationType.INCOME, "Зарплата");
        financialService.createCategory(OperationType.INCOME, "Фриланс");
        financialService.createCategory(OperationType.INCOME, "Инвестиции");
        financialService.createCategory(OperationType.INCOME, "Подарки");

        financialService.createCategory(OperationType.EXPENSE, "Продукты");
        financialService.createCategory(OperationType.EXPENSE, "Транспорт");
        financialService.createCategory(OperationType.EXPENSE, "Кафе и рестораны");
        financialService.createCategory(OperationType.EXPENSE, "ЖКХ");
        financialService.createCategory(OperationType.EXPENSE, "Связь и интернет");
        financialService.createCategory(OperationType.EXPENSE, "Развлечения");
        financialService.createCategory(OperationType.EXPENSE, "Здоровье");
        financialService.createCategory(OperationType.EXPENSE, "Образование");
    }

    private void mainLoop() {
        while (true) {
            printMainMenu();
            int choice = readInt();

            try {
                switch (choice) {
                    case 1 -> addIncome();
                    case 2 -> addExpense();
                    case 3 -> showBalance();
                    case 4 -> showAnalytics();
                    case 5 -> manageCategories();
                    case 6 -> manageAccounts();
                    case 7 -> recalculateBalance();
                    case 8 -> exportData();
                    case 9 -> importData();
                    case 10 -> showAllOperations();
                    case 0 -> exit();
                    default -> System.out.println("❌ Неверный выбор. Попробуйте снова.");
                }
            } catch (Exception e) {
                System.err.println("❌ Ошибка: " + e.getMessage());
                log.error("Error in menu operation", e);
            }
        }
    }

    private void printMainMenu() {
        System.out.println("\n════ ГЛАВНОЕ МЕНЮ ════");
        System.out.println("Текущий счет: " + currentAccount.getName() +
                " | Баланс: " + formatAmount(currentAccount.getBalance()));
        System.out.println("═══════════════════════════════════════════");
        System.out.println("1.  Добавить доход");
        System.out.println("2.  Добавить расход");
        System.out.println("3.  Показать баланс");
        System.out.println("4.  Аналитика");
        System.out.println("5.  Управление категориями");
        System.out.println("6.  Управление счетами");
        System.out.println("7.  Пересчитать баланс");
        System.out.println("8.  Экспорт данных");
        System.out.println("9.  Импорт данных");
        System.out.println("10. Все операции");
        System.out.println("0.  Выход");
        System.out.print("Выберите действие: ");
    }

    private void addIncome() {
        addOperation(OperationType.INCOME);
    }

    private void addExpense() {
        addOperation(OperationType.EXPENSE);
    }

    private void addOperation(OperationType type) {
        System.out.println("\n" + (type == OperationType.INCOME ? " ДОБАВЛЕНИЕ ДОХОДА" : " ДОБАВЛЕНИЕ РАСХОДА"));

        // Выбор категории
        List<Category> categories = financialService.getAllCategories().stream()
                .filter(c -> c.getType() == type)
                .collect(Collectors.toList());

        if (categories.isEmpty()) {
            System.out.println("❌ Нет категорий для этого типа операций");
            return;
        }

        System.out.println("\nДоступные категории:");
        for (int i = 0; i < categories.size(); i++) {
            System.out.printf("  %d. %s%n", i + 1, categories.get(i).getName());
        }

        System.out.print("Выберите категорию (1-" + categories.size() + "): ");
        int catIndex = readInt() - 1;

        if (catIndex < 0 || catIndex >= categories.size()) {
            System.out.println("❌ Неверный выбор категории");
            return;
        }

        Category category = categories.get(catIndex);

        // Ввод суммы
        System.out.print("Введите сумму: ");
        BigDecimal amount;
        try {
            amount = new BigDecimal(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("❌ Неверный формат суммы");
            return;
        }

        // Ввод даты
        System.out.print("Введите дату (ДД.ММ.ГГГГ, Enter - сегодня): ");
        String dateStr = scanner.nextLine();
        LocalDate date = dateStr.isEmpty() ? LocalDate.now() : parseDate(dateStr);

        if (date == null) return;

        // Ввод описания
        System.out.print("Введите описание (необязательно): ");
        String description = scanner.nextLine();

        // Сохранение операции
        financialService.addOperation(
                type,
                currentAccount.getId(),
                category.getId(),
                amount,
                date,
                description
        );

        System.out.println("✅ Операция успешно добавлена!");

        // Показываем обновленный баланс
        BankAccount updatedAccount = financialService.getAccount(currentAccount.getId());
        System.out.println("💰 Текущий баланс: " + formatAmount(updatedAccount.getBalance()));
    }

    private void showBalance() {
        System.out.println("\n════ БАЛАНС ════");
        System.out.println(financialService.getAccountSummary(currentAccount.getId()));
    }

    private void showAnalytics() {
        System.out.println("\n════ АНАЛИТИКА ════");

        LocalDate start, end;
        System.out.println("Выберите период:");
        System.out.println("1. Текущий месяц");
        System.out.println("2. Прошлый месяц");
        System.out.println("3. Текущий год");
        System.out.println("4. Произвольный период");
        System.out.print("Ваш выбор: ");

        int periodChoice = readInt();
        LocalDate now = LocalDate.now();

        switch (periodChoice) {
            case 1 -> {
                start = now.withDayOfMonth(1);
                end = now;
            }
            case 2 -> {
                start = now.minusMonths(1).withDayOfMonth(1);
                end = now.withDayOfMonth(1).minusDays(1);
            }
            case 3 -> {
                start = now.withDayOfYear(1);
                end = now;
            }
            case 4 -> {
                System.out.print("Введите начальную дату (ДД.ММ.ГГГГ): ");
                start = parseDate(scanner.nextLine());
                if (start == null) return;

                System.out.print("Введите конечную дату (ДД.ММ.ГГГГ): ");
                end = parseDate(scanner.nextLine());
                if (end == null) return;
            }
            default -> {
                System.out.println("❌ Неверный выбор");
                return;
            }
        }

        // Общий баланс за период
        BigDecimal netIncome = financialService.calculateNetIncome(start, end);
        System.out.println("\nРазница доходов и расходов за период: " + formatAmount(netIncome));

        // Доходы по категориям
        System.out.println("\n════ ДОХОДЫ ПО КАТЕГОРИЯМ: ════");
        var incomes = analyticsService.getIncomeByCategory(start, end);
        if (incomes.isEmpty()) {
            System.out.println("  Нет доходов за выбранный период");
        } else {
            incomes.forEach((cat, amount) ->
                    System.out.println("  • " + cat + ": " + formatAmount(amount)));
        }

        // Расходы по категориям
        System.out.println("\n════ РАСХОДЫ ПО КАТЕГОРИЯМ: ════");
        var expenses = analyticsService.getExpenseByCategory(start, end);
        if (expenses.isEmpty()) {
            System.out.println("  Нет расходов за выбранный период");
        } else {
            expenses.forEach((cat, amount) ->
                    System.out.println("  • " + cat + ": " + formatAmount(amount)));
        }
    }

    private void manageCategories() {
        while (true) {
            System.out.println("\n════ УПРАВЛЕНИЕ КАТЕГОРИЯМИ ════");
            System.out.println("1. Создать категорию");
            System.out.println("2. Показать все категории");
            System.out.println("3. Показать категории доходов");
            System.out.println("4. Показать категории расходов");
            System.out.println("0. Назад");
            System.out.print("Выберите действие: ");

            int choice = readInt();

            switch (choice) {
                case 1 -> createCategory();
                case 2 -> showAllCategories();
                case 3 -> showCategoriesByType(OperationType.INCOME);
                case 4 -> showCategoriesByType(OperationType.EXPENSE);
                case 0 -> {
                    return;
                }
                default -> System.out.println("❌ Неверный выбор");
            }
        }
    }

    private void createCategory() {
        System.out.println("\n════ СОЗДАНИЕ КАТЕГОРИИ ════");
        System.out.println("1. Доход");
        System.out.println("2. Расход");
        System.out.print("Выберите тип: ");

        int typeChoice = readInt();
        OperationType type = typeChoice == 1 ? OperationType.INCOME : OperationType.EXPENSE;

        System.out.print("Введите название категории: ");
        String name = scanner.nextLine();

        Category category = financialService.createCategory(type, name);
        System.out.println("✅ Категория создана! ID: " + category.getId());
    }

    private void showAllCategories() {
        List<Category> categories = financialService.getAllCategories();
        if (categories.isEmpty()) {
            System.out.println("Нет созданных категорий");
            return;
        }

        System.out.println("\n════ ВСЕ КАТЕГОРИИ: ════");
        categories.forEach(cat ->
                System.out.printf("  • %s (%s)%n", cat.getName(), cat.getType()));
    }

    private void showCategoriesByType(OperationType type) {
        List<Category> categories = financialService.getAllCategories().stream()
                .filter(c -> c.getType() == type)
                .collect(Collectors.toList());

        if (categories.isEmpty()) {
            System.out.println("Нет категорий типа " + type);
            return;
        }

        System.out.println("\n════ КАТЕГОРИИ " + (type == OperationType.INCOME ? "ДОХОДОВ" : "РАСХОДОВ") + ": ════");
        categories.forEach(cat -> System.out.println("  • " + cat.getName()));
    }

    private void manageAccounts() {
        while (true) {
            System.out.println("\n════ УПРАВЛЕНИЕ СЧЕТАМИ ════");
            System.out.println("1. Создать новый счет");
            System.out.println("2. Переключить текущий счет");
            System.out.println("3. Показать все счета");
            System.out.println("0. Назад");
            System.out.print("Выберите действие: ");

            int choice = readInt();

            switch (choice) {
                case 1 -> {
                    System.out.print("Введите название счета: ");
                    String name = scanner.nextLine();
                    BankAccount account = financialService.createAccount(name);
                    System.out.println("✅ Счет создан! ID: " + account.getId());
                }
                case 2 -> switchAccount();
                case 3 -> showAllAccounts();
                case 0 -> {
                    return;
                }
                default -> System.out.println("❌ Неверный выбор");
            }
        }
    }

    private void switchAccount() {
        List<BankAccount> accounts = financialService.getAllAccounts();
        if (accounts.isEmpty()) {
            System.out.println("❌ Нет доступных счетов");
            return;
        }

        System.out.println("\n════ Доступные счета: ════");
        for (int i = 0; i < accounts.size(); i++) {
            BankAccount acc = accounts.get(i);
            System.out.printf("  %d. %s (баланс: %s)%n",
                    i + 1, acc.getName(), formatAmount(acc.getBalance()));
        }

        System.out.print("Выберите счет (1-" + accounts.size() + "): ");
        int index = readInt() - 1;

        if (index >= 0 && index < accounts.size()) {
            currentAccount = accounts.get(index);
            System.out.println("✅ Текущий счет: " + currentAccount.getName());
        } else {
            System.out.println("❌ Неверный выбор");
        }
    }

    private void showAllAccounts() {
        List<BankAccount> accounts = financialService.getAllAccounts();
        if (accounts.isEmpty()) {
            System.out.println("Нет созданных счетов");
            return;
        }

        System.out.println("\n════ ВСЕ СЧЕТА: ════");
        accounts.forEach(acc ->
                System.out.printf("  • %s - %s%n", acc.getName(), formatAmount(acc.getBalance())));
    }

    private void recalculateBalance() {
        try {
            financialService.recalculateBalance(currentAccount.getId());
            BankAccount updatedAccount = financialService.getAccount(currentAccount.getId());
            System.out.println("✅ Баланс пересчитан. Новый баланс: " +
                    formatAmount(updatedAccount.getBalance()));
        } catch (Exception e) {
            System.out.println("❌ Ошибка при пересчете: " + e.getMessage());
        }
    }

    private void exportData() {
        System.out.println("\n════ ЭКСПОРТ ДАННЫХ ════");
        System.out.println("Выберите формат:");
        System.out.println("1. JSON");
        System.out.println("2. YAML");
        System.out.println("3. CSV");
        System.out.println("0. Отмена");
        System.out.print("Выберите формат: ");

        int format = readInt();
        if (format == 0) return;

        System.out.print("Введите имя файла (без расширения): ");
        String filename = scanner.nextLine();

        try {
            List<Operation> operations = financialService.getAllOperations();
            String fullPath;

            switch (format) {
                case 1 -> {
                    fullPath = filename + ".json";
                    fileService.exportToJson(operations, fullPath);
                }
                case 2 -> {
                    fullPath = filename + ".yaml";
                    fileService.exportToYaml(operations, fullPath);
                }
                case 3 -> {
                    fullPath = filename + ".csv";
                    fileService.exportToCsv(operations, fullPath);
                }
                default -> {
                    System.out.println("❌ Неверный формат");
                    return;
                }
            }

            System.out.println("✅ Данные экспортированы в файл: " + fullPath);
        } catch (Exception e) {
            System.out.println("❌ Ошибка при экспорте: " + e.getMessage());
            log.error("Export error", e);
        }
    }

    private void importData() {
        System.out.println("\n════ ИМПОРТ ДАННЫХ ════");
        System.out.println("Выберите формат:");
        System.out.println("1. JSON");
        System.out.println("2. YAML");
        System.out.println("3. CSV");
        System.out.println("0. Отмена");
        System.out.print("Выберите формат: ");

        int format = readInt();
        if (format == 0) return;

        System.out.print("Введите имя файла (с расширением): ");
        String filename = scanner.nextLine();

        try {
            List<Operation> operations;

            switch (format) {
                case 1 -> operations = fileService.importFromJson(filename);
                case 2 -> operations = fileService.importFromYaml(filename);
                case 3 -> operations = fileService.importFromCsv(filename);
                default -> {
                    System.out.println("❌ Неверный формат");
                    return;
                }
            }

            if (operations.isEmpty()) {
                System.out.println("⚠️ Файл не содержит операций");
                return;
            }

            System.out.println("\n════ НАЙДЕНО ОПЕРАЦИЙ: ════" + operations.size());

            Set<UUID> uniqueAccounts = operations.stream()
                    .map(Operation::getAccountId)
                    .collect(Collectors.toSet());

            Set<UUID> uniqueCategories = operations.stream()
                    .map(Operation::getCategoryId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            System.out.println("Уникальных счетов: " + uniqueAccounts.size());
            System.out.println("Уникальных категорий: " + uniqueCategories.size());

            System.out.println("\n════ Выберите действие: ════");
            System.out.println("1. Импортировать все операции на текущий счет (игнорируя ID счетов в файле)");
            System.out.println("2. Импортировать с созданием недостающих счетов");
            System.out.println("3. Отмена");
            System.out.print("Ваш выбор: ");

            int importMode = readInt();

            switch (importMode) {
                case 1 -> importToCurrentAccount(operations);
                case 2 -> importWithAccountCreation(operations);
                default -> System.out.println("❌ Импорт отменен");
            }

        } catch (Exception e) {
            System.out.println("❌ Ошибка при импорте: " + e.getMessage());
            log.error("Import error", e);
        }
    }

    private void importToCurrentAccount(List<Operation> operations) {
        System.out.println("\n════ ИМПОРТ НА ТЕКУЩИЙ СЧЕТ: " + currentAccount.getName() + " ════");

        int successCount = 0;
        int failCount = 0;

        for (Operation op : operations) {
            try {
                UUID categoryId = op.getCategoryId();
                if (categoryId != null) {
                    try {
                        financialService.getCategory(categoryId);
                    } catch (IllegalArgumentException e) {
                        System.out.println("⚠️ Категория не найдена, операция будет без категории");
                        categoryId = null;
                    }
                }

                financialService.addOperation(
                        op.getType(),
                        currentAccount.getId(),  // используем ID текущего счета
                        categoryId,
                        op.getAmount(),
                        op.getDate(),
                        op.getDescription() + " [импорт]"
                );
                successCount++;
            } catch (Exception e) {
                log.error("Failed to import operation", e);
                System.out.println("❌ Ошибка импорта операции: " + e.getMessage());
                failCount++;
            }
        }

        System.out.println("✅ Импорт завершен:");
        System.out.println("   Успешно: " + successCount);
        System.out.println("   Ошибок: " + failCount);

        // Пересчитываем баланс
        financialService.recalculateBalance(currentAccount.getId());
        System.out.println("🔄 Баланс пересчитан");
    }

    private void importWithAccountCreation(List<Operation> operations) {
        System.out.println("\n════ ИМПОРТ С СОЗДАНИЕМ СЧЕТОВ ════");

        Map<UUID, UUID> accountIdMapping = new HashMap<>();

        Set<UUID> uniqueAccounts = operations.stream()
                .map(Operation::getAccountId)
                .collect(Collectors.toSet());

        for (UUID oldAccountId : uniqueAccounts) {
            try {
                financialService.getAccount(oldAccountId);
                accountIdMapping.put(oldAccountId, oldAccountId);
                System.out.println("✅ Счет " + oldAccountId + " уже существует");
            } catch (IllegalArgumentException e) {
                System.out.print("💼 Счет " + oldAccountId + " не найден. Введите название для нового счета (Enter для имени по умолчанию): ");
                String accountName = scanner.nextLine();
                if (accountName.trim().isEmpty()) {
                    accountName = "Импортированный счет " + oldAccountId.toString().substring(0, 8);
                }

                BankAccount newAccount = financialService.createAccount(accountName);
                accountIdMapping.put(oldAccountId, newAccount.getId());
                System.out.println("✅ Создан новый счет: " + newAccount.getName() + " (ID: " + newAccount.getId() + ")");
            }
        }

        int successCount = 0;
        int failCount = 0;

        for (Operation op : operations) {
            try {
                UUID newAccountId = accountIdMapping.get(op.getAccountId());

                UUID categoryId = op.getCategoryId();
                if (categoryId != null) {
                    try {
                        financialService.getCategory(categoryId);
                    } catch (IllegalArgumentException e) {
                        System.out.println("⚠️ Категория " + categoryId + " не найдена, операция будет без категории");
                        categoryId = null;
                    }
                }

                financialService.addOperation(
                        op.getType(),
                        newAccountId,
                        categoryId,
                        op.getAmount(),
                        op.getDate(),
                        op.getDescription()
                );
                successCount++;
            } catch (Exception e) {
                log.error("Failed to import operation", e);
                System.out.println("❌ Ошибка импорта операции: " + e.getMessage());
                failCount++;
            }
        }

        System.out.println("✅ Импорт завершен:");
        System.out.println("   Успешно: " + successCount);
        System.out.println("   Ошибок: " + failCount);

        for (UUID newAccountId : accountIdMapping.values()) {
            try {
                financialService.recalculateBalance(newAccountId);
                System.out.println("🔄 Баланс счета " + newAccountId + " пересчитан");
            } catch (Exception e) {
                System.out.println("⚠️ Не удалось пересчитать баланс для счета " + newAccountId);
            }
        }
    }

    private void showAllOperations() {
        List<Operation> operations = financialService.getAllOperations();
        if (operations.isEmpty()) {
            System.out.println("Нет операций");
            return;
        }

        System.out.println("\n════ ВСЕ ОПЕРАЦИИ: ════");
        System.out.println("═══════════════════════════════════════════════════════════");

        operations.stream()
                .sorted((o1, o2) -> o2.getDate().compareTo(o1.getDate())) // сортировка по дате (сначала новые)
                .forEach(op -> {
                    String categoryName = "Без категории";
                    if (op.getCategoryId() != null) {
                        try {
                            categoryName = financialService.getCategory(op.getCategoryId()).getName();
                        } catch (Exception e) {
                            categoryName = "ID: " + op.getCategoryId();
                        }
                    }

                    String sign = op.getType() == OperationType.INCOME ? "+" : "-";

                    System.out.printf("[%s] %s %s | %s | %s%n",
                            op.getDate().format(dateFormatter),
                            sign + formatAmount(op.getAmount()),
                            categoryName,
                            op.getType(),
                            op.getDescription().isEmpty() ? "" : "(" + op.getDescription() + ")"
                    );
                });

        System.out.println("═══════════════════════════════════════════════════════════");
        System.out.println("Всего операций: " + operations.size());
    }

    private void exit() {
        System.out.println("\n════ ИТОГОВАЯ СТАТИСТИКА СЕАНСА: ════");
        System.out.println("═══════════════════════════════════════");
        System.out.println(financialService.getAccountSummary(currentAccount.getId()));
        System.out.println("\n👋 Спасибо за использование ТигрБанка!");
        log.info("Application shutdown");
        System.exit(0);
    }

    private String formatAmount(BigDecimal amount) {
        return String.format("%,.2f ₽", amount);
    }

    private LocalDate parseDate(String dateStr) {
        try {
            return LocalDate.parse(dateStr, dateFormatter);
        } catch (DateTimeParseException e) {
            System.out.println("❌ Неверный формат даты. Используйте ДД.ММ.ГГГГ");
            return null;
        }
    }

    private int readInt() {
        try {
            return Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}