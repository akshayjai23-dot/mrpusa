package com.power.MRPUSA.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

class SwaggerConfigTest {

    @Test
    void openApiDocumentCarriesTheServiceMetadata() {
        OpenAPI openAPI = new SwaggerConfig().springShopOpenAPI();

        assertEquals("Carbon Tracker", openAPI.getInfo().getTitle());
        assertEquals("Carbon Tracker backend service.", openAPI.getInfo().getDescription());
        assertEquals("1.0.0", openAPI.getInfo().getVersion());
    }
}
