package com.power.MRPUSA.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Covers the offline JSON to CSV conversion. The collector writes to a fixed path inside
 * src/main/resources, so the original file is captured and restored around each test.
 */
class OpensourceCollectorTest {

    private static final Path INPUT = Paths.get("src/main/resources/input/powermetricData.json");
    private static final Path OUTPUT = Paths.get("src/main/resources/output/physical_server_powermetric.csv");

    private byte[] originalOutput;

    @BeforeEach
    void captureOutput() throws IOException {
        originalOutput = Files.exists(OUTPUT) ? Files.readAllBytes(OUTPUT) : null;
    }

    @AfterEach
    void restoreOutput() throws IOException {
        if (originalOutput == null) {
            Files.deleteIfExists(OUTPUT);
        } else {
            Files.write(OUTPUT, originalOutput);
        }
    }

    @Test
    void refreshWritesHeaderAndOneRowPerInputRecord() throws IOException, CsvException {
        int inputRecords = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(INPUT.toFile()).size();

        new OpensourceCollector().refresh();

        List<String[]> rows = readOutput();
        assertEquals(inputRecords + 1, rows.size());
        assertEquals(List.of("ts", "ServerName", "MinConsumedWatts", "AverageConsumedWatts",
                "MaxConsumedWatts", "IntervalInMin"), List.of(rows.get(0)));
    }

    @Test
    void conversionCopiesFieldValuesFromTheInputJson() throws IOException, CsvException {
        com.fasterxml.jackson.databind.JsonNode first =
                new com.fasterxml.jackson.databind.ObjectMapper().readTree(INPUT.toFile()).get(0);

        new OpensourceCollector().opensSourceJsonToScv();

        String[] row = readOutput().get(1);
        assertEquals(first.get("ts").asText(), row[0]);
        assertEquals(first.get("ServerName").asText(), row[1]);
        assertEquals(first.get("MinConsumedWatts").asText(), row[2]);
        assertEquals(first.get("AverageConsumedWatts").asText(), row[3]);
        assertEquals(first.get("MaxConsumedWatts").asText(), row[4]);
        assertEquals(first.get("IntervalInMin").asText(), row[5]);
        assertTrue(row.length == 6);
    }

    private List<String[]> readOutput() throws IOException, CsvException {
        try (CSVReader reader = new CSVReader(new StringReader(new String(Files.readAllBytes(OUTPUT))))) {
            return reader.readAll();
        }
    }
}
