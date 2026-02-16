package ru.bmstu.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.beans.factory.annotation.Autowired;
import ru.bmstu.domain.Category;
import ru.bmstu.domain.Operation;
import ru.bmstu.dto.OperationDto;
import ru.bmstu.repository.CategoryRepository;

import java.util.List;
import java.util.UUID;

@Mapper(componentModel = "spring")
public abstract class OperationMapper {

    @Autowired
    protected CategoryRepository categoryRepository;

    @Mapping(target = "categoryName", source = "categoryId", qualifiedByName = "mapCategoryIdToName")
    public abstract OperationDto toDto(Operation operation);

    public abstract List<OperationDto> toDtoList(List<Operation> operations);

    @Named("mapCategoryIdToName")
    protected String mapCategoryIdToName(UUID categoryId) {
        if (categoryId == null) return null;
        return categoryRepository.findById(categoryId)
                .map(Category::getName)
                .orElse(null);
    }

    public Operation toEntity(OperationDto dto) {
        if (dto == null) return null;

        return new Operation(
                dto.getType(),
                dto.getAccountId(),
                dto.getCategoryId(),
                dto.getAmount(),
                dto.getDate(),
                dto.getDescription()
        );
    }
}