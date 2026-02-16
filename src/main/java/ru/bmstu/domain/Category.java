package ru.bmstu.domain;

import lombok.Getter;
import lombok.ToString;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

@Getter
@ToString
@EqualsAndHashCode(of = "id")
public class Category {
    private final UUID id;

    @NotNull(message = "Тип категории обязателен")
    private final OperationType type;

    @NotBlank(message = "Название категории обязательно")
    private final String name;

    public Category(OperationType type, String name) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.name = name;
    }
}