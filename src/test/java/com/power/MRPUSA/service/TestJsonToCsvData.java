package com.power.MRPUSA.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.io.IOException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

/**
 * TestJsonToCsvData test class is designed to ensure JSON file should not be null while converting
 * input JSON to output CSV file
 */
public class TestJsonToCsvData {

    @Test
    public void readJsonFileTest() {

        String inputJsonPath = "src/main/resources/input/powermetricData.json";
        ObjectMapper objectMapper = new ObjectMapper();

        try {
            JsonNode jsonNode = objectMapper.readTree(new File(inputJsonPath));
            assertNotNull(jsonNode, "JSON node should not be null");
        } catch (IOException e) {
            fail("IO Exception occured: " + e.getMessage());
        }

    }


}
