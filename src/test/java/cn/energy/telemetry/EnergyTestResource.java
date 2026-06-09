package cn.energy.telemetry;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.sql.DriverManager;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.utility.DockerImageName;

public class EnergyTestResource implements QuarkusTestResourceLifecycleManager {
    private PostgreSQLContainer<?> postgres;
    private GenericContainer<?> redis;

    @Override
    public Map<String, String> start() {
        postgres = postgres();
        redis = redis();

        Startables.deepStart(Stream.of(postgres, redis)).join();
        createDatabase("etp_telemetry");
        createDatabase("etp_report");

        Map<String, String> config = new HashMap<>();
        putDataSource(config, "main", "etp_main");
        putDataSource(config, "telemetry", "etp_telemetry");
        putDataSource(config, "report", "etp_report");
        config.put("quarkus.redis.cache.hosts", redisUrl(0));
        config.put("quarkus.redis.lock.hosts", redisUrl(1));
        config.put("quarkus.redis.rate-limit.hosts", redisUrl(2));
        config.put("energy.rate-limit.enabled", "false");
        return config;
    }

    @Override
    public void stop() {
        Stream.of(redis, postgres)
                .filter(container -> container != null)
                .forEach(GenericContainer::stop);
    }

    private PostgreSQLContainer<?> postgres() {
        DockerImageName image = DockerImageName.parse("pgvector/pgvector:pg18")
                .asCompatibleSubstituteFor("postgres");
        return new PostgreSQLContainer<>(image)
                .withDatabaseName("etp_main")
                .withUsername("postgres")
                .withPassword("post123");
    }

    private GenericContainer<?> redis() {
        return new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
                .withCommand("redis-server", "--requirepass", "123456")
                .withExposedPorts(6379);
    }

    private void createDatabase(String name) {
        try (var connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + name);
        } catch (Exception e) {
            throw new IllegalStateException("create database failed: " + name, e);
        }
    }

    private void putDataSource(Map<String, String> config, String name, String database) {
        config.put("quarkus.datasource." + name + ".jdbc.url",
                postgres.getJdbcUrl().replace("/etp_main", "/" + database));
        config.put("quarkus.datasource." + name + ".username", postgres.getUsername());
        config.put("quarkus.datasource." + name + ".password", postgres.getPassword());
    }

    private String redisUrl(int database) {
        return "redis://:123456@" + redis.getHost() + ":" + redis.getMappedPort(6379) + "/" + database;
    }
}
