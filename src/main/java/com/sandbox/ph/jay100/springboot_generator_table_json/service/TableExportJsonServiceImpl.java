package com.sandbox.ph.jay100.springboot_generator_table_json.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonEncoding;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TableExportJsonServiceImpl implements TableExtractInterfaceService {

    private static final String SEPARATOR_LINE = "==============================================";
    private final DataSource dataSource;
    private final ObjectMapper objectMapper = new ObjectMapper().setDefaultPropertyInclusion(JsonInclude.Include.NON_NULL);
    private final JsonFactory jsonFactory = new JsonFactory();

    @Value("${table.extract.fetch-size}")
    private int fetchSize;
    @Value("${table.extract.output-dir}")
    private String outputDir;


    @Override
    public void extractTableInBatches(String tableName) throws IOException {

        long startTime = System.currentTimeMillis();

        File outputDateDir = prepareOutputDir(tableName);
        File outputFile = new File(
                outputDateDir,
                tableName.replace(".", "_") + ".json"
        );

        log.info(SEPARATOR_LINE);
        log.info("Starting JSON Export (1 file)");
        log.info("Table      : {}", tableName);
        log.info("Fetch size : {}", fetchSize);
        log.info("Output file: {}", outputFile.getAbsolutePath());
        log.info(SEPARATOR_LINE);

        long totalRowsProcessed = 0;

        try (Connection conn = dataSource.getConnection()) {

            conn.setReadOnly(true);
            log.info("DB connection acquired (read-only)");

            String sql = "SELECT * FROM " + tableName;
            log.info("Executing SQL: {}", sql);

            try (PreparedStatement ps = conn.prepareStatement(
                    sql,
                    ResultSet.TYPE_FORWARD_ONLY,
                    ResultSet.CONCUR_READ_ONLY)) {

                ps.setFetchSize(fetchSize);

                try (ResultSet rs = ps.executeQuery()) {

                    ResultSetMetaData meta = rs.getMetaData();
                    int columnCount = meta.getColumnCount();

                    log.info("Detected {} columns:", columnCount);
                    for (int i = 1; i <= columnCount; i++) {
                        log.info("  {} -> {} ({})",
                                i,
                                meta.getColumnLabel(i),
                                meta.getColumnTypeName(i));
                    }

                    try (OutputStream os =
                                 new BufferedOutputStream(
                                         Files.newOutputStream(outputFile.toPath()),
                                         16 * 1024);
                         JsonGenerator generator =
                                 jsonFactory.createGenerator(os, JsonEncoding.UTF8)) {

                        generator.writeStartArray();

                        boolean firstRowLogged = false;

                        while (rs.next()) {

                            Map<String, Object> row =
                                    buildRow(rs, meta, columnCount);

                            if (!firstRowLogged) {
                                log.info("First row sample: {}", row);
                                firstRowLogged = true;
                            }

                            objectMapper.writeValue(generator, row);
                            totalRowsProcessed++;

                            if (totalRowsProcessed % 10_000 == 0) {
                                generator.flush();
                                log.info("Progress → totalRows={}", totalRowsProcessed);
                            }
                        }

                        generator.writeEndArray();
                        generator.flush();
                    }

                    log.info("Export completed. Total rows: {}", totalRowsProcessed);
                }
            }

        } catch (Exception e) {
            log.error("JSON export FAILED for table {}", tableName, e);
            throw new IOException("Failed to export table: " + tableName, e);
        }

        log.info("Elapsed time : {} ms",
                System.currentTimeMillis() - startTime);
        log.info(SEPARATOR_LINE);  // FIXED: Using constant instead of literal string
    }

    /**
     * Builds a map representing a single row from the ResultSet
     *
     * @param rs the ResultSet
     * @param meta the ResultSetMetaData
     * @param columnCount number of columns
     * @return Map containing column names and values
     * @throws SQLException if there's an error accessing the database
     */
    private Map<String, Object> buildRow(
            ResultSet rs,
            ResultSetMetaData meta,
            int columnCount) throws SQLException {  // FIXED: Changed from Exception to SQLException

        Map<String, Object> row = new LinkedHashMap<>();

        for (int i = 1; i <= columnCount; i++) {
            Object value = rs.getObject(i);
            if (value == null) {
                continue;
            }

            if (value instanceof byte[] bytes && bytes.length == 16) {
                value = bytesToUuid(bytes);
            }

            String columnName = meta.getColumnLabel(i);
            row.put(columnName, value);
        }
        return row;
    }

    private File prepareOutputDir(String tableName) {
        File root = new File(outputDir);
        File tableDir = new File(root, tableName.replace(".", "_"));
        File dateDir = new File(
                tableDir,
                LocalDate.now().format(DateTimeFormatter.ISO_DATE)
        );

        if (!dateDir.exists() && !dateDir.mkdirs()) {
            throw new IllegalStateException(
                    "Unable to create output directory: " + dateDir.getAbsolutePath()
            );
        }

        return dateDir;
    }

    private UUID bytesToUuid(byte[] bytes) {
        ByteBuffer bb = ByteBuffer.wrap(bytes);
        return new UUID(bb.getLong(), bb.getLong());
    }
}