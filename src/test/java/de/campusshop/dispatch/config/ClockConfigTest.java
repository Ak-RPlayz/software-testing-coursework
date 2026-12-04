
package de.campusshop.dispatch.config;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class ClockConfigTest {

    @Test
    void providesValidUtcSystemClock() {

        ClockConfig config = new ClockConfig();

        Instant before = Instant.now();

        Clock clock = config.clock();

        assertThat(clock).isNotNull();

        assertThat(clock.getZone())
                .isEqualTo(ZoneOffset.UTC);

        Instant measured = clock.instant();

        Instant after = Instant.now();

        assertThat(measured)
                .isBetween(before, after);
    }
}
