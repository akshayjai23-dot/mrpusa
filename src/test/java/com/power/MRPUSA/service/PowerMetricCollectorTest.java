package com.power.MRPUSA.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PowerMetricCollectorTest {

    @Mock
    RestTemplate restTemplate;
    @Mock
    ThreadPoolTaskScheduler scheduler;

    private PowerMetricCollector collector;

    @BeforeEach
    void setUp() {
        collector = new PowerMetricCollector();
        collector.restTemplate = restTemplate;
        collector.scheduler = scheduler;
        collector.SERVER_AUTH_USR = "redfish-user";
        collector.SERVER_AUTH_PWD = "redfish-pwd";
    }

    @Test
    void apiMapCoversTheSupportedVendorSpellings() {
        assertEquals("/redfish/v1/Chassis/System.Embedded.1/Power", PowerMetricCollector.apiMap.get("DELL"));
        assertEquals("/redfish/v1/Chassis/System.Embedded.1/Power", PowerMetricCollector.apiMap.get("DELL EMC"));
        assertEquals("/redfish/v1/Chassis/System.Embedded.1/Power", PowerMetricCollector.apiMap.get("DELLEMC"));
        assertEquals("/redfish/v1/chassis/1/power", PowerMetricCollector.apiMap.get("HEWLETT PACKARD"));
        assertEquals("/redfish/v1/chassis/1/power", PowerMetricCollector.apiMap.get("HEWLETT-PACKARD"));
        assertEquals("/redfish/v1/Chassis/1/Power", PowerMetricCollector.apiMap.get("LENOVO"));
    }

    @Test
    void basicAuthHeaderUsesTheDecryptedPassword() {
        String encoded = Base64.getEncoder().encodeToString("secret".getBytes(StandardCharsets.UTF_8));
        collector.SERVER_AUTH_PWD = "ENC(" + encoded + ")";

        HttpEntity<String> entity = ReflectionTestUtils.invokeMethod(collector, "redfishApiHeaders");

        assertEquals("Basic " + Base64.getEncoder().encodeToString("redfish-user:secret".getBytes()),
                entity.getHeaders().getFirst("Authorization"));
        assertEquals("application/json", entity.getHeaders().getContentType().toString());
    }

    @Test
    void extractPowerMetricsCopiesTheWattFieldsAsStrings() {
        JSONObject redfish = new JSONObject("{\"PowerControl\":[{\"PowerMetrics\":"
                + "{\"AverageConsumedWatts\":699,\"MaxConsumedWatts\":823,"
                + "\"MinConsumedWatts\":678,\"IntervalInMin\":20}}]}");

        JSONObject metrics = ReflectionTestUtils.invokeMethod(collector, "extractPowerMetrics", redfish, "HKE00200");

        assertEquals("HKE00200", metrics.getString("ServerName"));
        assertEquals("699", metrics.getString("AverageConsumedWatts"));
        assertEquals("823", metrics.getString("MaxConsumedWatts"));
        assertEquals("678", metrics.getString("MinConsumedWatts"));
        assertEquals("20", metrics.getString("IntervalInMin"));
    }

    @Test
    void extractPowerMetricsReturnsEmptyObjectWhenPowerControlIsMissing() {
        JSONObject metrics = ReflectionTestUtils.invokeMethod(collector, "extractPowerMetrics",
                new JSONObject("{\"Name\":\"Power\"}"), "HKE00200");

        assertTrue(metrics.isEmpty());
    }

    @Test
    void extractPowerMetricsDefaultsAbsentWattFieldsToZero() {
        JSONObject redfish = new JSONObject("{\"PowerControl\":[{\"PowerMetrics\":{}}]}");

        JSONObject metrics = ReflectionTestUtils.invokeMethod(collector, "extractPowerMetrics", redfish, "HKE00200");

        assertEquals("0", metrics.getString("AverageConsumedWatts"));
        assertEquals("0", metrics.getString("IntervalInMin"));
    }

    @Test
    void getRedfishInfoReturnsParsedBodyForASuccessfulCall() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>("{\"PowerControl\":[]}", HttpStatus.OK));

        JSONObject out = ReflectionTestUtils.invokeMethod(collector, "getRedfishInfo",
                "HKE00200", "DELL", "console.example.net");

        assertTrue(out.has("PowerControl"));
    }

    @Test
    void getRedfishInfoReturnsEmptyObjectWhenVendorOrFqdnIsMissing() {
        assertTrue(((JSONObject) ReflectionTestUtils.invokeMethod(collector, "getRedfishInfo",
                "HKE00200", "", "console.example.net")).isEmpty());
        assertTrue(((JSONObject) ReflectionTestUtils.invokeMethod(collector, "getRedfishInfo",
                "HKE00200", "DELL", "")).isEmpty());
        verify(restTemplate, never()).exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class));
    }

    @Test
    void getRedfishInfoReturnsEmptyObjectForAnUnknownVendor() {
        JSONObject out = ReflectionTestUtils.invokeMethod(collector, "getRedfishInfo",
                "HKE00200", "SUPERMICRO", "console.example.net");

        assertTrue(out.isEmpty());
    }

    @Test
    void getRedfishInfoSwallowsHttpErrorsAndReturnsEmptyObject() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "unauthorized",
                        null, null, null));

        JSONObject out = ReflectionTestUtils.invokeMethod(collector, "getRedfishInfo",
                "HKE00200", "DELL", "console.example.net");

        assertTrue(out.isEmpty());
    }

    @Test
    void getRedfishInfoSwallowsUnexpectedErrorsAndReturnsEmptyObject() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new IllegalStateException("connection reset"));

        JSONObject out = ReflectionTestUtils.invokeMethod(collector, "getRedfishInfo",
                "HKE00200", "DELL", "console.example.net");

        assertTrue(out.isEmpty());
    }

    @Test
    void getRedfishInfoReturnsEmptyObjectForANonSuccessStatus() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>("{\"PowerControl\":[]}", HttpStatus.NOT_MODIFIED));

        JSONObject out = ReflectionTestUtils.invokeMethod(collector, "getRedfishInfo",
                "HKE00200", "DELL", "console.example.net");

        assertFalse(out.has("PowerControl"));
    }

    @Test
    void startDoesNothingUntilTheServerCacheIsReady() {
        PhysicalServerCollector serverCollector = new PhysicalServerCollector();
        collector.setServerCollector(serverCollector);

        collector.start();

        verify(scheduler, never()).initialize();
    }

    @Test
    void closeDestroysTheScheduler() {
        collector.close();

        verify(scheduler).destroy();
    }
}
