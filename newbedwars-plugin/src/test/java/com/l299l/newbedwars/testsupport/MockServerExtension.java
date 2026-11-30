package com.l299l.newbedwars.testsupport;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.mockbukkit.mockbukkit.MockBukkit;

public final class MockServerExtension implements BeforeEachCallback, AfterEachCallback {
    @Override
    public void beforeEach(ExtensionContext context) {
        if (!MockBukkit.isMocked()) MockBukkit.mock();
    }

    @Override
    public void afterEach(ExtensionContext context) {
        if (MockBukkit.isMocked()) MockBukkit.unmock();
    }
}
