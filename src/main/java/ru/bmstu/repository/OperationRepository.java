package ru.bmstu.repository;

import ru.bmstu.domain.Operation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OperationRepository {
    Operation save(Operation operation);
    Optional<Operation> findById(UUID id);
    List<Operation> findAll();
    List<Operation> findByAccountId(UUID accountId);
    List<Operation> findByCategoryId(UUID categoryId);
    List<Operation> findByDateRange(java.time.LocalDate start, java.time.LocalDate end);
    void delete(UUID id);
}