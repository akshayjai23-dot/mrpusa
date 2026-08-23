package com.power.MRPUSA.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

class WebConfigTest {

    @Test
    void restTemplateIsBackedByAPooledHttpComponentsFactory() throws Exception {
        RestTemplate restTemplate = new WebConfig().restTemplateByPassSSL();

        assertNotNull(restTemplate);
        ClientHttpRequestFactory factory = restTemplate.getRequestFactory();
        assertTrue(factory instanceof HttpComponentsClientHttpRequestFactory,
                "expected the Apache HttpComponents request factory, got " + factory.getClass());
    }
}
