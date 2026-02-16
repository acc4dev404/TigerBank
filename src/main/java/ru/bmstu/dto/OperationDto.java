package ru.bmstu.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import ru.bmstu.domain.OperationType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperationDto {
    private UUID id;
    private OperationType type;
    private UUID accountId;
    private UUID categoryId;
    private String categoryName;
    private BigDecimal amount;
    private LocalDate date;
    private String description;
}