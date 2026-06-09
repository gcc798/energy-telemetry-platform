package cn.energy.telemetry;

import static cn.energy.telemetry.jooq.main.Tables.DEVICE;
import static cn.energy.telemetry.jooq.main.Tables.SITE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.energy.telemetry.config.MainDsl;
import cn.energy.telemetry.dto.DeviceCreateRequest;
import cn.energy.telemetry.dto.SiteCreateRequest;
import cn.energy.telemetry.repository.DeviceRepository;
import cn.energy.telemetry.repository.SiteRepository;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.Map;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
@QuarkusTestResource(EnergyTestResource.class)
class DeviceRepositoryTest {
    @Inject
    SiteRepository siteRepository;
    @Inject
    DeviceRepository deviceRepository;
    @Inject
    @MainDsl
    DSLContext mainDsl;

    @BeforeEach
    void clean() {
        mainDsl.deleteFrom(DEVICE).execute();
        mainDsl.deleteFrom(SITE).execute();
    }

    @Test
    void createsAndFindsDevice() {
        var site = siteRepository.create(new SiteCreateRequest("S-REPO-1", "Repository Site", "Shanghai"));
        var created = deviceRepository.create(new DeviceCreateRequest(
                site.id(), "D-REPO-1", "Main Meter", "METER", "ONLINE", Map.of("phase", "A")));

        var found = deviceRepository.findById(created.id());

        assertTrue(found.isPresent());
        assertEquals("D-REPO-1", found.get().code());
        assertEquals("Repository Site", found.get().siteName());
        assertEquals("A", found.get().metadata().get("phase"));
    }
}
