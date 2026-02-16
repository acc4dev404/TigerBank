package ru.bmstu.repository.implementation;

import org.springframework.stereotype.Repository;
import ru.bmstu.domain.Category;
import ru.bmstu.repository.CategoryRepository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryCategoryRepository implements CategoryRepository {

    private final Map<UUID, Category> storage = new ConcurrentHashMap<>();

    @Override
    public Category save(Category category) {
        Objects.requireNonNull(category, "Category cannot be null");
        storage.put(category.getId(), category);
        return category;
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Category> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public void delete(UUID id) {
        storage.remove(id);
    }

    @Override
    public boolean exists(UUID id) {
        return storage.containsKey(id);
    }
}