package cn.energy.telemetry;

import static cn.energy.telemetry.jooq.main.Tables.DEVICE;
import static cn.energy.telemetry.jooq.main.Tables.SITE;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import cn.energy.telemetry.config.MainDsl;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.Map;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
@QuarkusTestResource(EnergyTestResource.class)
class ResourceTest {
    @Inject
    @MainDsl
    DSLContext mainDsl;

    @BeforeEach
    void clean() {
        mainDsl.deleteFrom(DEVICE).execute();
        mainDsl.deleteFrom(SITE).execute();
    }

    @Test
    void createsAndGetsSite() {
        Integer siteId = given()
                .contentType("application/json")
                .body(Map.of("code", "S-API-1", "name", "API Site", "location", "Suzhou"))
                .when()
                .post("/sites")
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .extract()
                .path("id");

        given()
                .when()
                .get("/sites/{id}", siteId)
                .then()
                .statusCode(200)
                .body("code", equalTo("S-API-1"));
    }

    @Test
    void createsAndGetsDevice() {
        Integer siteId = given()
                .contentType("application/json")
                .body(Map.of("code", "S-API-2", "name", "API Site 2"))
                .post("/sites")
                .then()
                .statusCode(201)
                .extract()
                .path("id");

        Integer deviceId = given()
                .contentType("application/json")
                .body(Map.of(
                        "siteId", siteId,
                        "code", "D-API-1",
                        "name", "API Meter",
                        "type", "METER",
                        "status", "ONLINE",
                        "metadata", Map.of("model", "platform")))
                .post("/devices")
                .then()
                .statusCode(201)
                .extract()
                .path("id");

        given()
                .get("/devices/{id}", deviceId)
                .then()
                .statusCode(200)
                .body("code", equalTo("D-API-1"))
                .body("metadata.model", equalTo("platform"));
    }
}
