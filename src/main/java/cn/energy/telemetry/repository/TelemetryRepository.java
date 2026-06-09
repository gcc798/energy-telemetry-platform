package cn.energy.telemetry.repository;

import static cn.energy.telemetry.jooq.telemetry.Tables.TELEMETRY_15M;
import static org.jooq.impl.DSL.count;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.lag;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.row;
import static org.jooq.impl.DSL.rowNumber;
import static org.jooq.impl.DSL.sum;
import static org.jooq.impl.DSL.val;
import static org.jooq.impl.DSL.values;

import cn.energy.telemetry.config.TelemetryDsl;
import cn.energy.telemetry.dto.DeviceEnergyAggregate;
import cn.energy.telemetry.dto.DeviceRankResponse;
import cn.energy.telemetry.dto.DeviceSiteRef;
import cn.energy.telemetry.dto.GrowthResponse;
import cn.energy.telemetry.dto.SiteDailyEnergyResponse;
import cn.energy.telemetry.dto.TelemetryPointRequest;
import cn.energy.telemetry.dto.TelemetryPointResponse;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.JSONB;
import org.jooq.Query;
import org.jooq.Record;
import org.jooq.Row2;
import org.jooq.Table;
import org.jooq.impl.DSL;

/** 遥测 Repository，集中演示 jOOQ 复杂 SQL 能力。 */
@ApplicationScoped // CDI 应用级 Bean：封装 telemetry 数据源访问。
public class TelemetryRepository {
    private final DSLContext dsl;
    private final JsonMapper jsonMapper;

    public TelemetryRepository(@TelemetryDsl DSLContext dsl, JsonMapper jsonMapper) {
        this.dsl = dsl;
        this.jsonMapper = jsonMapper;
    }

    /** 使用 jOOQ batch + PostgreSQL on conflict 批量写入或更新遥测点。 */
    public int batchUpsert(List<TelemetryPointRequest> points) {
        List<Query> queries = points.stream()
                .map(point -> dsl.insertInto(TELEMETRY_15M)
                        .set(TELEMETRY_15M.DEVICE_ID, point.deviceId())
                        .set(TELEMETRY_15M.VARIABLE, point.variable())
                        .set(TELEMETRY_15M.TIME, point.time())
                        .set(TELEMETRY_15M.VALUE, point.value())
                        .set(TELEMETRY_15M.QUALITY, point.quality() == null ? "GOOD" : point.quality())
                        .set(TELEMETRY_15M.RAW, jsonMapper.toJson(point.raw()))
                        .onConflict(TELEMETRY_15M.DEVICE_ID, TELEMETRY_15M.VARIABLE, TELEMETRY_15M.TIME)
                        .doUpdate()
                        .set(TELEMETRY_15M.VALUE, point.value())
                        .set(TELEMETRY_15M.QUALITY, point.quality() == null ? "GOOD" : point.quality())
                        .set(TELEMETRY_15M.RAW, jsonMapper.toJson(point.raw())))
                .map(Query.class::cast)
                .toList();
        return Arrays.stream(dsl.batch(queries).execute()).sum();
    }

    /** 按设备、变量、时间范围分页查询遥测点。 */
    public List<TelemetryPointResponse> query(Long deviceId, String variable, OffsetDateTime from, OffsetDateTime to, int limit, int offset) {
        return dsl.selectFrom(TELEMETRY_15M)
                .where(TELEMETRY_15M.DEVICE_ID.eq(deviceId))
                .and(TELEMETRY_15M.VARIABLE.eq(variable))
                .and(TELEMETRY_15M.TIME.between(from, to))
                .orderBy(TELEMETRY_15M.TIME)
                .limit(limit)
                .offset(offset)
                .fetch(this::mapPoint);
    }

    /** 查询某设备变量最近一条遥测点。 */
    public TelemetryPointResponse latest(Long deviceId, String variable) {
        return dsl.selectFrom(TELEMETRY_15M)
                .where(TELEMETRY_15M.DEVICE_ID.eq(deviceId))
                .and(TELEMETRY_15M.VARIABLE.eq(variable))
                .orderBy(TELEMETRY_15M.TIME.desc())
                .limit(1)
                .fetchOne(this::mapPoint);
    }

    /** 查询数据质量异常的遥测点。 */
    public List<TelemetryPointResponse> badQuality(int limit) {
        return dsl.selectFrom(TELEMETRY_15M)
                .where(TELEMETRY_15M.QUALITY.ne("GOOD"))
                .orderBy(TELEMETRY_15M.TIME.desc())
                .limit(limit)
                .fetch(this::mapPoint);
    }

    /** 使用 PostgreSQL jsonb 操作符查询 raw->>'source'。 */
    public List<TelemetryPointResponse> findByRawSource(String source, int limit) {
        Field<String> rawSource = field("{0}->>'source'", String.class, TELEMETRY_15M.RAW);
        return dsl.selectFrom(TELEMETRY_15M)
                .where(rawSource.eq(source))
                .orderBy(TELEMETRY_15M.TIME.desc())
                .limit(limit)
                .fetch(this::mapPoint);
    }

    /** 按站点聚合某日总用电量，使用 CTE 和应用侧传入的设备维度表。 */
    public List<SiteDailyEnergyResponse> aggregateSiteDaily(List<DeviceSiteRef> refs, LocalDate day) {
        if (refs.isEmpty()) {
            return List.of();
        }
        Table<?> dim = deviceDimension(refs);
        Field<Long> dimDeviceId = dim.field("device_id", Long.class);
        Field<Long> dimSiteId = dim.field("site_id", Long.class);
        Field<LocalDate> dayField = field("cast({0} as date)", LocalDate.class, TELEMETRY_15M.TIME).as("day");
        Field<BigDecimal> totalValue = sum(TELEMETRY_15M.VALUE).as("total_value");
        Field<Integer> pointCount = count().cast(Integer.class).as("point_count");

        // CTE 将应用侧传入的设备/站点维度暴露给 PostgreSQL，
        // telemetry 行先 join 维度表，再按站点和日期 group by 聚合。
        Table<?> siteDaily = dsl.select(dimSiteId.as("site_id"), dayField, totalValue, pointCount)
                .from(TELEMETRY_15M)
                .join(dim).on(TELEMETRY_15M.DEVICE_ID.eq(dimDeviceId))
                .where(TELEMETRY_15M.TIME.ge(day.atStartOfDay().atOffset(java.time.ZoneOffset.UTC)))
                .and(TELEMETRY_15M.TIME.lt(day.plusDays(1).atStartOfDay().atOffset(java.time.ZoneOffset.UTC)))
                .and(TELEMETRY_15M.VARIABLE.eq("energy"))
                .groupBy(dimSiteId, dayField)
                .asTable("site_daily");

        return dsl.with("site_daily").as(DSL.selectFrom(siteDaily))
                .select(field(name("site_daily", "site_id"), Long.class),
                        field(name("site_daily", "day"), LocalDate.class),
                        field(name("site_daily", "total_value"), BigDecimal.class),
                        field(name("site_daily", "point_count"), Integer.class))
                .from(name("site_daily"))
                .orderBy(field(name("site_daily", "site_id")))
                .fetch(record -> new SiteDailyEnergyResponse(
                        record.get(0, Long.class),
                        record.get(1, LocalDate.class),
                        record.get(2, BigDecimal.class),
                        record.get(3, Integer.class)));
    }

    /** 查询每个站点某日用电量 Top N 设备，使用 row_number 窗口函数。 */
    public List<DeviceRankResponse> topDevicesBySite(List<DeviceSiteRef> refs, LocalDate day, int topN) {
        if (refs.isEmpty()) {
            return List.of();
        }
        Table<?> dim = deviceDimension(refs);
        Field<Long> dimDeviceId = dim.field("device_id", Long.class);
        Field<Long> dimSiteId = dim.field("site_id", Long.class);
        Field<LocalDate> dayField = val(day).as("day");
        Field<BigDecimal> totalValue = sum(TELEMETRY_15M.VALUE).as("total_value");

        Table<?> agg = dsl.select(dimSiteId.as("site_id"), TELEMETRY_15M.DEVICE_ID.as("device_id"), dayField, totalValue)
                .from(TELEMETRY_15M)
                .join(dim).on(TELEMETRY_15M.DEVICE_ID.eq(dimDeviceId))
                .where(TELEMETRY_15M.TIME.ge(day.atStartOfDay().atOffset(java.time.ZoneOffset.UTC)))
                .and(TELEMETRY_15M.TIME.lt(day.plusDays(1).atStartOfDay().atOffset(java.time.ZoneOffset.UTC)))
                .and(TELEMETRY_15M.VARIABLE.eq("energy"))
                .groupBy(dimSiteId, TELEMETRY_15M.DEVICE_ID)
                .asTable("agg");

        Field<Integer> rankNo = rowNumber()
                .over(DSL.partitionBy(agg.field("site_id", Long.class))
                        .orderBy(agg.field("total_value", BigDecimal.class).desc()))
                .cast(Integer.class)
                .as("rank_no");

        Table<?> ranked = dsl.select(agg.fields())
                .select(rankNo)
                .from(agg)
                .asTable("ranked");

        return dsl.selectFrom(ranked)
                .where(ranked.field("rank_no", Integer.class).le(topN))
                .orderBy(ranked.field("site_id"), ranked.field("rank_no"))
                .fetch(record -> new DeviceRankResponse(
                        record.get("site_id", Long.class),
                        record.get("device_id", Long.class),
                        record.get("day", LocalDate.class),
                        record.get("total_value", BigDecimal.class),
                        record.get("rank_no", Integer.class)));
    }

    /** 查询设备变量环比增长，使用 lag 窗口函数取得上一条采样值。 */
    public List<GrowthResponse> growth(Long deviceId, String variable, OffsetDateTime from, OffsetDateTime to) {
        Field<BigDecimal> previous = lag(TELEMETRY_15M.VALUE)
                .over(DSL.partitionBy(TELEMETRY_15M.DEVICE_ID, TELEMETRY_15M.VARIABLE).orderBy(TELEMETRY_15M.TIME))
                .as("previous_value");
        Table<?> ranked = dsl.select(TELEMETRY_15M.DEVICE_ID, TELEMETRY_15M.VARIABLE, TELEMETRY_15M.TIME, TELEMETRY_15M.VALUE, previous)
                .from(TELEMETRY_15M)
                .where(TELEMETRY_15M.DEVICE_ID.eq(deviceId))
                .and(TELEMETRY_15M.VARIABLE.eq(variable))
                .and(TELEMETRY_15M.TIME.between(from, to))
                .asTable("growth");

        return dsl.selectFrom(ranked)
                .orderBy(ranked.field("time"))
                .fetch(record -> {
                    BigDecimal value = record.get("value", BigDecimal.class);
                    BigDecimal previousValue = record.get("previous_value", BigDecimal.class);
                    return new GrowthResponse(
                            record.get("device_id", Long.class),
                            record.get("variable", String.class),
                            record.get("time", OffsetDateTime.class),
                            value,
                            previousValue,
                            previousValue == null ? null : value.subtract(previousValue));
                });
    }

    /** 聚合日报所需的设备级能耗明细。 */
    public List<DeviceEnergyAggregate> aggregateDeviceEnergy(List<DeviceSiteRef> refs, LocalDate day) {
        if (refs.isEmpty()) {
            return List.of();
        }
        Table<?> dim = deviceDimension(refs);
        Field<Long> dimDeviceId = dim.field("device_id", Long.class);
        Field<Long> dimSiteId = dim.field("site_id", Long.class);
        return dsl.select(dimSiteId.as("site_id"),
                        TELEMETRY_15M.DEVICE_ID.as("device_id"),
                        sum(TELEMETRY_15M.VALUE).as("total_value"),
                        DSL.max(TELEMETRY_15M.VALUE).as("max_value"),
                        DSL.min(TELEMETRY_15M.VALUE).as("min_value"),
                        count().cast(Integer.class).as("point_count"))
                .from(TELEMETRY_15M)
                .join(dim).on(TELEMETRY_15M.DEVICE_ID.eq(dimDeviceId))
                .where(TELEMETRY_15M.TIME.ge(day.atStartOfDay().atOffset(java.time.ZoneOffset.UTC)))
                .and(TELEMETRY_15M.TIME.lt(day.plusDays(1).atStartOfDay().atOffset(java.time.ZoneOffset.UTC)))
                .and(TELEMETRY_15M.VARIABLE.eq("energy"))
                .groupBy(dimSiteId, TELEMETRY_15M.DEVICE_ID)
                .fetch(record -> new DeviceEnergyAggregate(
                        record.get("site_id", Long.class),
                        record.get("device_id", Long.class),
                        record.get("total_value", BigDecimal.class),
                        record.get("max_value", BigDecimal.class),
                        record.get("min_value", BigDecimal.class),
                        record.get("point_count", Integer.class)));
    }

    /** 将 main 数据源查出的设备维度转换为 jOOQ VALUES 派生表。 */
    @SuppressWarnings("unchecked")
    private Table<?> deviceDimension(List<DeviceSiteRef> refs) {
        Row2<Long, Long>[] rows = refs.stream()
                .map(ref -> row(ref.deviceId(), ref.siteId()))
                .toArray(Row2[]::new);
        return values(rows).as("device_dim", "device_id", "site_id");
    }

    private TelemetryPointResponse mapPoint(cn.energy.telemetry.jooq.telemetry.tables.records.Telemetry_15mRecord record) {
        JSONB raw = record.getRaw();
        return new TelemetryPointResponse(
                record.getId(),
                record.getDeviceId(),
                record.getVariable(),
                record.getTime(),
                record.getValue(),
                record.getQuality(),
                jsonMapper.fromJson(raw)
        );
    }
}
