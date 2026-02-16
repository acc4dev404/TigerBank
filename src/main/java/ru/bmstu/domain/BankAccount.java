package ru.bmstu.domain;

import lombok.Getter;
import lombok.ToString;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Getter
@ToString
@EqualsAndHashCode(of = "id")
public class BankAccount {
    private final UUID id;
    private final String name;
    private BigDecimal balance;

    public BankAccount(String name) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.balance = BigDecimal.ZERO;
    }

    public void apply(Operation operation) {
        if (operation.getType() == OperationType.INCOME) {
            balance = balance.add(operation.getAmount());
        } else {
            balance = balance.subtract(operation.getAmount());
        }
    }

    public void recalculate(List<Operation> operations) {
        this.balance = operations.stream()
                .map(op -> op.getType() == OperationType.INCOME
                        ? op.getAmount()
                        : op.getAmount().negate())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}