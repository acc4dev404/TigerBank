package ru.bmstu.repository.implementation;

import org.springframework.stereotype.Repository;
import ru.bmstu.domain.Operation;
import ru.bmstu.repository.OperationRepository;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Repository
public class InMemoryOperationRepository implements OperationRepository {

    private final Map<UUID, Operation> storage = new ConcurrentHashMap<>();

    @Override
    public Operation save(Operation operation) {
        Objects.requireNonNull(operation, "Operation cannot be null");
        storage.put(operation.getId(), operation);
        return operation;
    }

    @Override
    public Optional<Operation> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Operation> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public List<Operation> findByAccountId(UUID accountId) {
        return storage.values().stream()
                .filter(op -> op.getAccountId().equals(accountId))
                .collect(Collectors.toList());
    }

    @Override
    public List<Operation> findByCategoryId(UUID categoryId) {
        return storage.values().stream()
                .filter(op -> categoryId.equals(op.getCategoryId()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Operation> findByDateRange(LocalDate start, LocalDate end) {
        return storage.values().stream()
                .filter(op -> !op.getDate().isBefore(start) && !op.getDate().isAfter(end))
                .collect(Collectors.toList());
    }

    @Override
    public void delete(UUID id) {
        storage.remove(id);
    }
}