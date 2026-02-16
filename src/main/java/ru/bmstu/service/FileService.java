package ru.bmstu.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.bmstu.annotation.Measured;
import ru.bmstu.domain.Operation;
import ru.bmstu.domain.OperationType;
import ru.bmstu.dto.OperationDto;
import ru.bmstu.mapper.OperationMapper;

import java.io.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class FileService {

    private final OperationMapper operationMapper;
    private final ObjectMapper jsonMapper;
    private final ObjectMapper yamlMapper;

    public FileService(OperationMapper operationMapper, ObjectMapper jsonMapper) {
        this.operationMapper = operationMapper;
        this.jsonMapper = jsonMapper;
        this.yamlMapper = new ObjectMapper(new YAMLFactory());
        this.yamlMapper.findAndRegisterModules();
    }

    // ---------- JSON ----------

    @Measured
    public void exportToJson(List<Operation> operations, String filePath) throws IOException {
        log.info("Exporting {} operations to JSON file: {}", operations.size(), filePath);
        List<OperationDto> dtos = operationMapper.toDtoList(operations);
        jsonMapper.writeValue(Path.of(filePath).toFile(), dtos);
    }

    @Measured
    public List<Operation> importFromJson(String filePath) throws IOException {
        log.info("Importing operations from JSON file: {}", filePath);
        List<OperationDto> dtos = jsonMapper.readValue(
                Path.of(filePath).toFile(),
                jsonMapper.getTypeFactory().constructCollectionType(List.class, OperationDto.class)
        );
        return convertDtosToOperations(dtos);
    }

    // ---------- YAML ----------

    @Measured
    public void exportToYaml(List<Operation> operations, String filePath) throws IOException {
        log.info("Exporting {} operations to YAML file: {}", operations.size(), filePath);
        List<OperationDto> dtos = operationMapper.toDtoList(operations);
        yamlMapper.writeValue(Path.of(filePath).toFile(), dtos);
    }

    @Measured
    public List<Operation> importFromYaml(String filePath) throws IOException {
        log.info("Importing operations from YAML file: {}", filePath);
        List<OperationDto> dtos = yamlMapper.readValue(
                Path.of(filePath).toFile(),
                yamlMapper.getTypeFactory().constructCollectionType(List.class, OperationDto.class)
        );
        return convertDtosToOperations(dtos);
    }

    // ---------- CSV ----------

    @Measured
    public void exportToCsv(List<Operation> operations, String filePath) throws Exception {
        log.info("Exporting {} operations to CSV file: {}", operations.size(), filePath);

        try (CSVWriter writer = new CSVWriter(new FileWriter(filePath))) {
            // Заголовки
            writer.writeNext(new String[]{
                    "id", "type", "accountId", "categoryId",
                    "amount", "date", "description"
            });

            // Данные
            for (Operation op : operations) {
                writer.writeNext(new String[]{
                        op.getId().toString(),
                        op.getType().name(),
                        op.getAccountId().toString(),
                        op.getCategoryId() != null ? op.getCategoryId().toString() : "",
                        op.getAmount().toString(),
                        op.getDate().toString(),
                        op.getDescription()
                });
            }
        }
    }

    @Measured
    public List<Operation> importFromCsv(String filePath) throws Exception {
        log.info("Importing operations from CSV file: {}", filePath);

        List<Operation> operations = new ArrayList<>();

        try (CSVReader reader = new CSVReader(new FileReader(filePath))) {
            String[] line;
            reader.readNext(); // пропускаем заголовки

            while ((line = reader.readNext()) != null) {
                operations.add(new Operation(
                        OperationType.valueOf(line[1]),
                        UUID.fromString(line[2]),
                        line[3].isEmpty() ? null : UUID.fromString(line[3]),
                        new BigDecimal(line[4]),
                        LocalDate.parse(line[5]),
                        line[6]
                ));
            }
        }

        return operations;
    }

    // Вспомогательный метод для конвертации DTO в Operation
    private List<Operation> convertDtosToOperations(List<OperationDto> dtos) {
        return dtos.stream()
                .map(dto -> new Operation(
                        dto.getType(),
                        dto.getAccountId(),
                        dto.getCategoryId(),
                        dto.getAmount(),
                        dto.getDate(),
                        dto.getDescription()
                ))
                .toList();
    }
}