package com.power.MRPUSA.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

import com.power.MRPUSA.service.PhysicalServerCollector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ScheduleConfigTest {

    @Mock
    PhysicalServerCollector physicalServerCollector;

    @Test
    void serverInfoExecutorIsInitialisedWithTheConfiguredPoolSizes() {
        ThreadPoolTaskExecutor executor = new ScheduleConfig().serverInfoExecutor();

        assertEquals(100, executor.getCorePoolSize());
        assertEquals(500, executor.getMaxPoolSize());
        assertEquals("server-exec-", executor.getThreadNamePrefix());
        assertTrue(executor.getThreadPoolExecutor() != null, "executor should be initialised");
        executor.destroy();
    }

    @Test
    void metricTaskSchedulerUsesADedicatedPool() {
        ThreadPoolTaskScheduler scheduler = new ScheduleConfig().powerMetricTaskScheduler();

        assertEquals(500, scheduler.getPoolSize());
        assertEquals("metric-task-", scheduler.getThreadNamePrefix());
    }

    @Test
    void defaultTaskSchedulerUsesTenThreads() {
        ThreadPoolTaskScheduler scheduler = new ScheduleConfig().defaultTaskScheduler();

        assertEquals(10, scheduler.getPoolSize());
        assertEquals("default-task-", scheduler.getThreadNamePrefix());
    }

    @Test
    void scheduledJobDelegatesToThePhysicalServerCollector() throws InterruptedException {
        ScheduleConfig config = new ScheduleConfig();
        ReflectionTestUtils.setField(config, "physicalServerCollector", physicalServerCollector);
        config.init();

        config.physicalServerCollectorScheduler();

        verify(physicalServerCollector).refresh();
    }
}
