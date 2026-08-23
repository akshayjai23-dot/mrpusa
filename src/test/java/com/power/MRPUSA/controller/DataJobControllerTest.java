package com.power.MRPUSA.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.power.MRPUSA.service.OpensourceCollector;
import com.power.MRPUSA.service.PhysicalServerCollector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DataJobControllerTest {

    @Mock
    PhysicalServerCollector physicalServerCollector;
    @Mock
    OpensourceCollector opensourceCollector;

    private DataJobController controller;

    @BeforeEach
    void setUp() {
        controller = new DataJobController();
        ReflectionTestUtils.setField(controller, "physicalServerCollector", physicalServerCollector);
        ReflectionTestUtils.setField(controller, "opensourceCollector", opensourceCollector);
    }

    @Test
    void physicalServerJobIsAcceptedAndTriggersThePhysicalServerCollector() {
        ResponseEntity<String> response = controller.oneshotCollect("PHYSICAL_SERVER");

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assertTrue(response.getBody().endsWith(" will be executed onetime soon!"));
        verify(physicalServerCollector, timeout(2000)).refresh();
        verifyNoInteractions(opensourceCollector);
    }

    @Test
    void opensourceJobIsAcceptedAndTriggersTheOpensourceCollector() {
        ResponseEntity<String> response = controller.oneshotCollect("OPENSOURCE_GENERIC");

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        verify(opensourceCollector, timeout(2000)).refresh();
        verifyNoInteractions(physicalServerCollector);
    }

    @Test
    void unknownJobNameIsReportedWithoutTriggeringAnyCollector() {
        ResponseEntity<String> response = controller.oneshotCollect("NOPE");

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assertEquals("CANNOT find the corresponding backend job -NOPE", response.getBody());
        verifyNoInteractions(physicalServerCollector, opensourceCollector);
    }
}
