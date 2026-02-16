package ru.bmstu.repository;

import ru.bmstu.domain.Category;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository {
    Category save(Category category);
    Optional<Category> findById(UUID id);
    List<Category> findAll();
    void delete(UUID id);
    boolean exists(UUID id);
}