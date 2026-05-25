package org.banana_republic;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

public class AppTest {
    @Test
    void testAppInitialization() {
        App app = new App();
        assertNotNull(app);
    }
}
