package ru.bmstu.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@ToString
@EqualsAndHashCode(of = "id")
@AllArgsConstructor
public class Operation {

    private final UUID id;
    private final OperationType type;
    private final UUID accountId;
    private final UUID categoryId;
    private final BigDecimal amount;
    private final LocalDate date;
    private final String description;

    public Operation(OperationType type,
                     UUID accountId,
                     UUID categoryId,
                     BigDecimal amount,
                     LocalDate date,
                     String description) {
        this(UUID.randomUUID(), type, accountId, categoryId, amount, date, description);
    }
}