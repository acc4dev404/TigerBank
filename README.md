# TigerBank - Модуль учета финансов

---

## Предметная область

Программа моделирует систему учета личных финансов для банковского приложения "ТигрБанк" (Московский зоопарк).
Система позволяет пользователям:
- **Управлять банковскими счетами** (создание, просмотр, переключение между счетами)
- **Создавать категории** доходов и расходов (например: "Зарплата", "Продукты", "Кафе")
- **Вести учет операций** (доходы и расходы с привязкой к счетам и категориям)
- **Анализировать финансы** (баланс за период, группировка по категориям)
- **Импортировать/экспортировать данные** в форматах JSON, YAML, CSV
- **Пересчитывать баланс** при выявлении несоответствий

Основные доменные классы:
- **BankAccount** - банковский счет (id, название, баланс)
- **Category** - категория операции (id, тип: INCOME/EXPENSE, название)
- **Operation** - финансовая операция (id, тип, ссылки на счет и категорию, сумма, дата, описание)
- **OperationType** - enum (INCOME, EXPENSE)

---

## Технологический стек

- **Java 21** - современная версия языка
- **Spring Boot 3.2.5** - DI контейнер и основа приложения
- **Lombok** - сокращение boilerplate кода (@Slf4j, @RequiredArgsConstructor)
- **MapStruct** - маппинг между Entity и DTO
- **Jackson** - работа с JSON и YAML
- **OpenCSV** - работа с CSV файлами
- **JUnit 5** - модульное тестирование
- **Maven** - сборка проекта

---

## Запуск приложения

### Предварительные требования
- JDK 21 или выше
- Maven 3.8+

### Сборка проекта
```bash
mvn clean compile
```

### Запуск приложения
```bash
mvn spring-boot:run
```

Или через Java:
```bash
java -jar target/tigerbank-1.0-SNAPSHOT.jar
```

После запуска откроется интерактивное меню:
![Пример меню](assets/Screenshot_1.png "Пример меню")

## Запуск тестов

### Запуск всех тестов
```bash
mvn test
```

### Запуск с детальным выводом
```bash
mvn test -X
```

Пример запуска тестов
![Пример теста](assets/Screenshot_2.png "Пример теста")

Пример структуры файла импорта(json)
```json
[ {
  "id" : "26a073db-a912-4c8f-b048-d2aeba4b1a73",
  "type" : "INCOME",
  "accountId" : "05d024b3-6974-456a-b6ac-2fee32ff8721",
  "categoryId" : "a9d5be89-6bfb-463e-83fb-d7484928d6a7",
  "categoryName" : "Подарки",
  "amount" : 1000,
  "date" : [ 2026, 2, 16 ],
  "description" : ""
}, {
  "id" : "1129927f-2ec2-44b7-93a4-e4701cd00c5a",
  "type" : "INCOME",
  "accountId" : "05d024b3-6974-456a-b6ac-2fee32ff8721",
  "categoryId" : "b7bded24-a3c8-4183-870f-2d7fe46faca7",
  "categoryName" : "Зарплата",
  "amount" : 25000,
  "date" : [ 2026, 2, 16 ],
  "description" : ""
} ]
```

---

## Архитектура и принципы SOLID

### 📍 Single Responsibility Principle (Принцип единственной ответственности)

Каждый класс имеет одну четкую причину для изменения:

| Класс | Ответственность |
|-------|-----------------|
| `BankAccount` | Хранение состояния счета и расчет баланса |
| `Category` | Хранение информации о категории |
| `Operation` | Хранение данных операции |
| `FinancialService` | Бизнес-логика работы с финансами |
| `FileService` | Импорт/экспорт данных в файлы |
| `AnalyticsService` | Аналитические отчеты |
| `PerformanceMonitor` | Измерение производительности |
| `ConsoleMenu` | Пользовательский интерфейс |

**Пример из кода:**
```java
public class BankAccount {
    // Отвечает ТОЛЬКО за состояние счета
    private UUID id;
    private String name;
    private BigDecimal balance;
    
    public void apply(Operation operation) {
        // изменение баланса
    }
}
```

### 📍 Open/Closed Principle (Принцип открытости/закрытости)

Классы открыты для расширения, но закрыты для модификации:

**Пример - репозитории:**
```java
public interface BankAccountRepository {
    BankAccount save(BankAccount account);
    Optional<BankAccount> findById(UUID id);
    List<BankAccount> findAll();
}

// Можно добавлять новые реализации без изменения существующего кода
@Repository
public class InMemoryBankAccountRepository implements BankAccountRepository { }

@Repository
public class JpaBankAccountRepository implements BankAccountRepository { }
```

### 📍 Liskov Substitution Principle (Принцип подстановки Лисков)

Все реализации интерфейсов взаимозаменяемы:

```java
// Клиентский код работает с интерфейсом
public class FinancialService {
    private final BankAccountRepository accountRepository;
    
    public BankAccount getAccount(UUID id) {
        return accountRepository.findById(id)  // Не важно, какая реализация
                .orElseThrow();
    }
}
```

### 📍 Interface Segregation Principle (Принцип разделения интерфейсов)

Интерфейсы содержат только необходимые методы:

```java
public interface OperationRepository {
    Operation save(Operation operation);
    Optional<Operation> findById(UUID id);
    List<Operation> findAll();
    List<Operation> findByAccountId(UUID accountId);  // Только нужные методы
}
```

### 📍 Dependency Inversion Principle (Принцип инверсии зависимостей)

Модули верхнего уровня не зависят от модулей нижнего уровня:

```java
@Service
public class FinancialService {
    // Зависимость от АБСТРАКЦИИ (интерфейса), а не от конкретной реализации
    private final BankAccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final OperationRepository operationRepository;
}
```

---

## DI контейнер

В проекте используется Spring Boot DI контейнер:

### Способы внедрения зависимостей:

1. **Внедрение через конструктор (рекомендуемый)**:
```java
@Service
@RequiredArgsConstructor  // Lombok генерирует конструктор
public class FinancialService {
    private final BankAccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    // Spring автоматически внедрит зависимости
}
```

2. **Аннотации для определения бинов**:
```java
@Repository     // для репозиториев
@Service        // для сервисов
@Component      // для общих компонентов (ConsoleMenu)
@Configuration  // для конфигурации
```

3. **Конфигурация бинов**:
```java
@Configuration
public class AppConfig {
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule());
    }
}
```

---

## Проблемы при расширении

### Ситуация 1: Добавление нового формата файлов
**Без абстракций** пришлось бы модифицировать `FileService`:
```java
// Было
public void exportToJson(List<Operation> operations) { ... }
public void exportToCsv(List<Operation> operations) { ... }

// Добавляем XML - нужно менять класс
public void exportToXml(List<Operation> operations) { ... } // ❌ Модификация
```

**С абстракциями** можно создать новый класс, реализующий общий интерфейс:
```java
public interface DataExporter {
    void export(List<Operation> operations, String path);
}

@Component
public class XmlExporter implements DataExporter { }  // ✅ Расширение
```

### Ситуация 2: Смена способа хранения данных
**Без абстракций** пришлось бы переписывать весь `FinancialService`:
```java
// Было с in-memory
public class FinancialService {
    private Map<UUID, BankAccount> accounts = new HashMap<>();
    // ...
}

// Переход на БД - нужно менять весь класс ❌
```

**С абстракциями** меняем только реализацию репозитория:
```java
// Было
@Repository
public class InMemoryBankAccountRepository implements BankAccountRepository { }

// Стало
@Repository
@Primary
public class JpaBankAccountRepository implements BankAccountRepository { }
// FinancialService не требует изменений! ✅
```

### Ситуация 3: Добавление новой аналитики
**Без абстракций** засоряем `FinancialService`:
```java
public class FinancialService {
    public BigDecimal calculateNetIncome() { ... }
    public Map<String, BigDecimal> getIncomeByCategory() { ... }
    public Map<LocalDate, BigDecimal> getDailyBalance() { ... }  // ❌ 
}
```

**С абстракциями** создаем отдельный сервис:
```java
@Service
public class AnalyticsService {
    // Вся аналитика здесь ✅
}
```

---

## Преимущества абстракций

### 1. **Тестируемость**
```java
@Test
void shouldCalculateNetCorrectly() {
    // Можно использовать mock-репозитории
    var accountRepo = mock(BankAccountRepository.class);
    var service = new FinancialService(accountRepo, ...);
    // Легко тестировать изоляцию
}
```

### 2. **Гибкость**
```java
// Можно легко комбинировать разные реализации
var development = new FinancialService(
    new InMemoryBankAccountRepository(),    // для разработки
    new InMemoryCategoryRepository(),
    new InMemoryOperationRepository()
);

var production = new FinancialService(
    new JpaBankAccountRepository(),         // для продакшена
    new JpaCategoryRepository(),
    new JpaOperationRepository()
);
```

### 3. **Слабая связанность**
Изменение в одной части системы не влияет на другие:
- Меняем формат файлов → не трогаем бизнес-логику
- Меняем способ хранения → не трогаем UI
- Меняем аналитику → не трогаем операции

### 4. **Понятность кода**
Каждый класс отвечает за свою область, легко найти нужный код:
- Хочешь изменить баланс? → BankAccount
- Хочешь добавить операцию? → FinancialService
- Хочешь импорт/экспорт? → FileService

---

## Работа с файлами

Реализован импорт/экспорт в трех форматах:

### JSON (Jackson)
```java
@Measured
public void exportToJson(List<Operation> operations, String filePath) {
    List<OperationDto> dtos = operationMapper.toDtoList(operations);
    jsonMapper.writeValue(Path.of(filePath).toFile(), dtos);
}
```

### YAML (Jackson YAML)
```java
@Measured
public void exportToYaml(List<Operation> operations, String filePath) {
    List<OperationDto> dtos = operationMapper.toDtoList(operations);
    yamlMapper.writeValue(Path.of(filePath).toFile(), dtos);
}
```

### CSV (OpenCSV)
```java
@Measured
public void exportToCsv(List<Operation> operations, String filePath) {
    try (CSVWriter writer = new CSVWriter(new FileWriter(filePath))) {
        writer.writeNext(new String[]{"id", "type", "accountId", "categoryId", "amount", "date", "description"});
        // ...
    }
}
```

### Особенности импорта:
- Проверка существования счетов
- Возможность импорта на текущий счет
- Автоматическое создание недостающих счетов
- Обработка отсутствующих категорий

---

## Code Style

Проект следует стандартным соглашениям Java:

### Именование
- **Классы**: `BankAccount`, `FinancialService`, `InMemoryRepository` (PascalCase)
- **Методы**: `getAccount()`, `addOperation()`, `calculateNetIncome()` (camelCase)
- **Константы**: `MAX_BALANCE`, `DEFAULT_CATEGORY` (UPPER_SNAKE_CASE)
- **Пакеты**: `ru.bmstu.domain`, `ru.bmstu.service` (нижний регистр)

### Форматирование
- Отступы - 4 пробела
- Фигурные скобки на той же строке
- Пробелы вокруг операторов

### Комментарии
- Комментарии для сложной логики
- TODO для незавершенного функционала

### Lombok
Используем для сокращения кода:
```java
@Slf4j          // логирование
@Getter         // геттеры
@ToString       // toString
@EqualsAndHashCode // equals и hashCode
@RequiredArgsConstructor // конструктор для final полей
```
---
