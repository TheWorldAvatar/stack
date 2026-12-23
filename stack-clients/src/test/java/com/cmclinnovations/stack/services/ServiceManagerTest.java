package com.cmclinnovations.stack.services;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class ServiceManagerTest {
    private static ServiceManager manager;

    @BeforeAll
    public static void constructFromFiles() {

        manager = new ServiceManager();
    }

    @Test
    public void testGetServiceConfig() {
        Assertions.assertNotNull(manager.getServiceConfig("postgis"));
        Assertions.assertNotNull(manager.getServiceConfig("blazegraph"));
    }
}
