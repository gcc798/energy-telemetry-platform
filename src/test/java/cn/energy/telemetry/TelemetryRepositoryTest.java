package cn.energy.telemetry;

import static cn.energy.telemetry.jooq.telemetry.Tables.TELEMETRY_15M;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import cn.energy.telemetry.config.TelemetryDsl;
import cn.energy.telemetry.dto.TelemetryPointRequest;
import cn.energy.telemetry.repository.TelemetryRepository;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
@QuarkusTestResource(EnergyTestResource.class)
class TelemetryRepositoryTest {
    @Inject
    TelemetryRepository telemetryRepository;
    @Inject
    @TelemetryDsl
    DSLContext telemetryDsl;

    @BeforeEach
    void clean() {
        telemetryDsl.deleteFrom(TELEMETRY_15M).execute();
    }

    @Test
    void batchInsertAndUpsert() {
        OffsetDateTime t0 = OffsetDateTime.of(2026, 6, 9, 0, 0, 0, 0, ZoneOffset.UTC);
        telemetryRepository.batchUpsert(List.of(
                point(1L, t0, "10.000000"),
                point(1L, t0.plusMinutes(15), "12.000000")));
        telemetryRepository.batchUpsert(List.of(point(1L, t0, "15.500000")));

        var rows = telemetryRepository.query(1L, "energy", t0, t0.plusHours(1), 10, 0);

        assertEquals(2, rows.size());
        assertEquals(new BigDecimal("15.500000"), rows.getFirst().value());
    }

    @Test
    void lagWindowFunctionReturnsPreviousValue() {
        OffsetDateTime t0 = OffsetDateTime.of(2026, 6, 9, 0, 0, 0, 0, ZoneOffset.UTC);
        telemetryRepository.batchUpsert(List.of(
                point(2L, t0, "10.000000"),
                point(2L, t0.plusMinutes(15), "16.000000")));

        var growth = telemetryRepository.growth(2L, "energy", t0, t0.plusHours(1));

        assertEquals(2, growth.size());
        assertNull(growth.getFirst().previousValue());
        assertEquals(new BigDecimal("10.000000"), growth.get(1).previousValue());
        assertEquals(new BigDecimal("6.000000"), growth.get(1).delta());
    }

    private TelemetryPointRequest point(Long deviceId, OffsetDateTime time, String value) {
        return new TelemetryPointRequest(deviceId, "energy", time, new BigDecimal(value), "GOOD", Map.of("source", "test"));
    }
}
