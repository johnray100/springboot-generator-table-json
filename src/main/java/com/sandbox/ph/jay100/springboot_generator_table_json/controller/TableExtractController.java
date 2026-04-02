package com.sandbox.ph.jay100.springboot_generator_table_json.controller;

import com.sandbox.ph.jay100.springboot_generator_table_json.service.TableExtractInterfaceService;
import com.sandbox.ph.jay100.springboot_generator_table_json.utils.ExtractResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/tables")
public class TableExtractController {

    private final TableExtractInterfaceService tableExtractService;

    public TableExtractController(TableExtractInterfaceService tableExtractService) {
        this.tableExtractService = tableExtractService;
    }

    @PostMapping("/export")
    public ResponseEntity<ExtractResponse> generateJson(
            @RequestParam String tableName) {

        if (tableName == null || tableName.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(new ExtractResponse(
                            "ERROR",
                            "Table name must not be empty"
                    ));
        }

        try {
            tableExtractService.extractTableInBatches(tableName);

            return ResponseEntity.ok(
                    new ExtractResponse(
                            "OK",
                            "JSON export started for table: " + tableName
                    )
            );

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(new ExtractResponse(
                            "ERROR",
                            "Failed to start JSON export for table: "
                                    + tableName + ". Reason: " + e.getMessage()
                    ));
        }
    }
}

