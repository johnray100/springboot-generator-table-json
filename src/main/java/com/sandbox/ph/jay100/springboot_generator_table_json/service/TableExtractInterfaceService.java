package com.sandbox.ph.jay100.springboot_generator_table_json.service;

import java.io.IOException;

public interface TableExtractInterfaceService {

    /**
     * Starts extraction of a database table in batches.
     *
     * <p>
     * Behavior:
     * <ul>
     *   <li>Reads records in batches from the source table</li>
     *   <li>Writes JSON files to the filesystem (with size limits)</li>
     *   <li>Optionally persists batch metadata to a target table</li>
     * </ul>
     *
     * @param tableName source table name (must exist and be allowed)
     * @throws IOException if file generation fails
     */
    void extractTableInBatches(String tableName) throws IOException;
}
