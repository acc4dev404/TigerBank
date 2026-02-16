package ru.bmstu.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.bmstu.annotation.Measured;
import ru.bmstu.domain.Operation;
import ru.bmstu.domain.OperationType;
import ru.bmstu.repository.CategoryRepository;
import ru.bmstu.repository.OperationRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final OperationRepository operationRepository;
    private final CategoryRepository categoryRepository;

    @Measured
    public Map<String, BigDecimal> getIncomeByCategory(LocalDate start, LocalDate end) {
        return getOperationsByPeriod(start, end).stream()
                .filter(op -> op.getType() == OperationType.INCOME)
                .filter(op -> op.getCategoryId() != null)
                .collect(Collectors.groupingBy(
                        op -> categoryRepository.findById(op.getCategoryId())
                                .map(c -> c.getName())
                                .orElse("Без категории"),
                        Collectors.mapping(Operation::getAmount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
    }

    @Measured
    public Map<String, BigDecimal> getExpenseByCategory(LocalDate start, LocalDate end) {
        return getOperationsByPeriod(start, end).stream()
                .filter(op -> op.getType() == OperationType.EXPENSE)
                .filter(op -> op.getCategoryId() != null)
                .collect(Collectors.groupingBy(
                        op -> categoryRepository.findById(op.getCategoryId())
                                .map(c -> c.getName())
                                .orElse("Без категории"),
                        Collectors.mapping(Operation::getAmount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
    }

    @Measured
    public Map<LocalDate, BigDecimal> getDailyBalance(LocalDate start, LocalDate end) {
        return getOperationsByPeriod(start, end).stream()
                .collect(Collectors.groupingBy(
                        Operation::getDate,
                        Collectors.mapping(op -> op.getType() == OperationType.INCOME
                                        ? op.getAmount()
                                        : op.getAmount().negate(),
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
    }

    @Measured
    public Map<String, BigDecimal> getCategorySummary() {
        return operationRepository.findAll().stream()
                .filter(op -> op.getCategoryId() != null)
                .collect(Collectors.groupingBy(
                        op -> categoryRepository.findById(op.getCategoryId())
                                .map(c -> c.getName() + " (" + c.getType() + ")")
                                .orElse("Без категории"),
                        Collectors.mapping(op -> op.getType() == OperationType.INCOME
                                        ? op.getAmount()
                                        : op.getAmount().negate(),
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
    }

    private List<Operation> getOperationsByPeriod(LocalDate start, LocalDate end) {
        return operationRepository.findAll().stream()
                .filter(op -> !op.getDate().isBefore(start) && !op.getDate().isAfter(end))
                .collect(Collectors.toList());
    }
}