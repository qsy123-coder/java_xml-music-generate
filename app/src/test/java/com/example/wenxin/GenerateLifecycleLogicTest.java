package com.example.wenxin;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GenerateLifecycleLogicTest {

    @Test
    public void shouldShutdownExecutorOnDestroy_keepsRequestDuringConfigurationChange() {
        assertFalse(GenerateLifecycleLogic.shouldShutdownExecutorOnDestroy(true));
    }

    @Test
    public void shouldShutdownExecutorOnDestroy_stopsRequestWhenActivityReallyFinishes() {
        assertTrue(GenerateLifecycleLogic.shouldShutdownExecutorOnDestroy(false));
    }
}
