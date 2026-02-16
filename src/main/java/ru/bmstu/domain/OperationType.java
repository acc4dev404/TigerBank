package ru.bmstu.domain;

import lombok.Getter;

@Getter
public enum OperationType {
    INCOME("Доход"),
    EXPENSE("Расход");

    private final String displayName;

    OperationType(String displayName) {
        this.displayName = displayName;
    }

}