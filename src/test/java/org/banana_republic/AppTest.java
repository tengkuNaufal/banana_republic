package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.banana_republic.App;

public class AppTest {
    @Test
    void testAppInitialization() {
        App app = new App();
        assertNotNull(app);
    }
}
