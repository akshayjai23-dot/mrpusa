package com.power.MRPUSA.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.ThreadPoolExecutor;

import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.junit.jupiter.api.extension.ExtendWith;
import com.power.MRPUSA.util.Utils;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PhysicalServerCollectorTest {

    private static final String DEVICE_JSON = "[{\"device\":{\"consoleFqdn\":\"host.example.net\","
            + "\"consoleIpAddress\":\"10.0.0.1\","
            + "\"model\":{\"name\":\"PowerEdge R640\",\"manufacturer\":{\"name\":\"DELL\"}}}}]";

    @Mock
    RestTemplate restTemplate;
    @Mock
    ThreadPoolTaskExecutor executor;
    @Mock
    PowerMetricCollector powerMetric;

    private PhysicalServerCollector collector;

    @BeforeEach
    void setUp() {
        collector = new PhysicalServerCollector();
        collector.restTemplate = restTemplate;
        collector.executor = executor;
        collector.powerMetric = powerMetric;
        collector.SERVER_DEVICE_URL = "https://inventory.example.net/devices/{hostname}";
        Utils.deviceApiHeaders = new HttpEntity<>("", new HttpHeaders());
    }

    @Test
    void initRegistersItselfOnThePowerMetricCollector() {
        collector.init();

        verify(powerMetric).setServerCollector(collector);
    }

    @Test
    void getServerDeviceExtractsFqdnVendorAndModel() {
        stubDeviceResponse(DEVICE_JSON);

        JSONObject device = collector.getServerDevice("HKE00200");

        assertEquals("host.example.net", device.getString("consoleFqdn"));
        assertEquals("DELL", device.getString("vendor"));
        assertEquals("PowerEdge R640", device.getString("model"));
    }

    @Test
    void getServerDeviceFallsBackToConsoleIpAddressWhenFqdnIsBlank() {
        stubDeviceResponse("[{\"device\":{\"consoleFqdn\":\"\",\"consoleIpAddress\":\"10.0.0.1\","
                + "\"model\":{\"name\":\"ProLiant\",\"manufacturer\":{\"name\":\"HEWLETT PACKARD\"}}}}]");

        JSONObject device = collector.getServerDevice("HKE00200");

        assertEquals("10.0.0.1", device.getString("consoleFqdn"));
        assertEquals("HEWLETT PACKARD", device.getString("vendor"));
    }

    @Test
    void getServerDeviceOmitsFqdnWhenNeitherFqdnNorIpIsPresent() {
        stubDeviceResponse("[{\"device\":{\"model\":{\"name\":\"ThinkSystem\","
                + "\"manufacturer\":{\"name\":\"LENOVO\"}}}}]");

        JSONObject device = collector.getServerDevice("HKE00200");

        assertFalse(device.has("consoleFqdn"));
        assertEquals("LENOVO", device.getString("vendor"));
    }

    @Test
    void getServerDeviceReturnsEmptyObjectForEmptyInventoryResponse() {
        stubDeviceResponse("[]");

        assertTrue(collector.getServerDevice("HKE00200").isEmpty());
    }

    @Test
    void getServerDeviceSwallowsApiFailuresAndReturnsEmptyObject() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(), eq(String.class), anyString()))
                .thenThrow(new IllegalStateException("inventory down"));

        assertTrue(collector.getServerDevice("HKE00200").isEmpty());
    }

    @Test
    void closeShutsDownTheExecutorOnlyWhenItIsStillRunning() {
        ThreadPoolExecutor pool = org.mockito.Mockito.mock(ThreadPoolExecutor.class);
        when(executor.getThreadPoolExecutor()).thenReturn(pool);
        when(pool.isShutdown()).thenReturn(false);

        collector.close();
        verify(executor, times(1)).destroy();

        when(pool.isShutdown()).thenReturn(true);
        collector.close();
        verify(executor, times(1)).destroy();
    }

    @Test
    void deviceTasksDoNothingWhenTheCacheIsEmpty() {
        ReflectionTestUtils.invokeMethod(collector, "startDeviceTasks");

        verify(executor, never()).submit(any(Runnable.class));
        verify(powerMetric, never()).start();
    }

    private void stubDeviceResponse(String body) {
        ResponseEntity<String> response = new ResponseEntity<>(body, HttpStatus.OK);
        when(restTemplate.<String>exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                eq(String.class), anyString())).thenReturn(response);
    }
}
