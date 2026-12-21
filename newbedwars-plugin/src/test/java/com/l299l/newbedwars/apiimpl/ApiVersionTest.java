package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.NewBedwarsAPI;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiVersionTest {
    @Test
    void theApiReportsVersionThree() {
        assertEquals(3, new NewBedwarsApiImpl().getApiVersion());
    }

    @Test
    void theVersionIsTheInterfaceDefaultAndNotOverridden() throws NoSuchMethodException {
        assertEquals(NewBedwarsAPI.class, NewBedwarsApiImpl.class.getMethod("getApiVersion").getDeclaringClass());
    }
}
