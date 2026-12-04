
package de.campusshop.dispatch.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CiFailureDemonstrationTest {

    @Test
    void deliberatelyFailingTest() {

        assertEquals(
                1,
                2,
                "Intentional failure to verify CI regression detection"
        );
    }
}
