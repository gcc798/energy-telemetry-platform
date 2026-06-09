package cn.energy.telemetry;

import static cn.energy.telemetry.jooq.main.Tables.DEVICE;
import static cn.energy.telemetry.jooq.main.Tables.SITE;
import static cn.energy.telemetry.jooq.report.Tables.DAILY_ENERGY_REPORT;
import static cn.energy.telemetry.jooq.telemetry.Tables.TELEMETRY_15M;
import static org.junit.jupiter.api.Assertions.assertEquals;

import cn.energy.telemetry.config.MainDsl;
import cn.energy.telemetry.config.ReportDsl;
import cn.energy.telemetry.config.TelemetryDsl;
import cn.energy.telemetry.dto.DeviceCreateRequest;
import cn.energy.telemetry.dto.SiteCreateRequest;
import cn.energy.telemetry.dto.TelemetryPointRequest;
import cn.energy.telemetry.repository.DeviceRepository;
import cn.energy.telemetry.repository.SiteRepository;
import cn.energy.telemetry.repository.TelemetryRepository;
import cn.energy.telemetry.service.DailyReportService;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
@QuarkusTestResource(EnergyTestResource.class)
class DailyReportServiceTest {
    @Inject
    SiteRepository siteRepository;
    @Inject
    DeviceRepository deviceRepository;
    @Inject
    TelemetryRepository telemetryRepository;
    @Inject
    DailyReportService dailyReportService;
    @Inject
    @MainDsl
    DSLContext mainDsl;
    @Inject
    @TelemetryDsl
    DSLContext telemetryDsl;
    @Inject
    @ReportDsl
    DSLContext reportDsl;

    @BeforeEach
    void clean() {
        reportDsl.deleteFrom(DAILY_ENERGY_REPORT).execute();
        telemetryDsl.deleteFrom(TELEMETRY_15M).execute();
        mainDsl.deleteFrom(DEVICE).execute();
        mainDsl.deleteFrom(SITE).execute();
    }

    @Test
    void generatesDailyReportAndRepeatedGenerateIsIdempotent() {
        LocalDate day = LocalDate.of(2026, 6, 9);
        var site = siteRepository.create(new SiteCreateRequest("S-RPT-1", "Report Site", "Hangzhou"));
        var device = deviceRepository.create(new DeviceCreateRequest(site.id(), "D-RPT-1", "Report Meter", "METER", "ONLINE", Map.of()));
        OffsetDateTime t0 = day.atStartOfDay().atOffset(ZoneOffset.UTC);
        telemetryRepository.batchUpsert(List.of(
                new TelemetryPointRequest(device.id(), "energy", t0, new BigDecimal("10.000000"), "GOOD", Map.of()),
                new TelemetryPointRequest(device.id(), "energy", t0.plusMinutes(15), new BigDecimal("20.000000"), "GOOD", Map.of())));

        var first = dailyReportService.generate(day);
        var second = dailyReportService.generate(day);

        assertEquals(1, first.deviceCount());
        assertEquals(new BigDecimal("30.000000"), first.totalValue());
        assertEquals(first, second);
        assertEquals(1, reportDsl.fetchCount(DAILY_ENERGY_REPORT));
    }
}
