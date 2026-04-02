package com.sandbox.ph.jay100.springboot_generator_table_json.utils;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractResponse {

    /**
     * Status of the request (e.g. OK, ERROR)
     */
    private String status;

    /**
     * Human-readable message
     */
    private String message;

    /**
     * Timestamp when the response was created
     */
    private LocalDateTime timestamp;

    public ExtractResponse(String status, String message) {
        this.status = status;
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }
}
