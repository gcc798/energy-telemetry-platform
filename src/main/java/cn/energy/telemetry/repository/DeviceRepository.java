package cn.energy.telemetry.repository;

import static cn.energy.telemetry.jooq.main.Tables.DEVICE;
import static cn.energy.telemetry.jooq.main.Tables.SITE;

import cn.energy.telemetry.config.MainDsl;
import cn.energy.telemetry.dto.DeviceCreateRequest;
import cn.energy.telemetry.dto.DeviceResponse;
import cn.energy.telemetry.dto.DeviceSiteRef;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;
import org.jooq.DSLContext;
import org.jooq.Record;

/** 设备 Repository，只包含 main 数据源上的 jOOQ 查询。 */
@ApplicationScoped // CDI 应用级 Bean：由 Quarkus 容器管理。
public class DeviceRepository {
    private final DSLContext dsl;
    private final JsonMapper jsonMapper;

    public DeviceRepository(@MainDsl DSLContext dsl, JsonMapper jsonMapper) {
        this.dsl = dsl;
        this.jsonMapper = jsonMapper;
    }

    /** 插入设备，并通过 findById 复用 join 查询返回站点信息。 */
    public DeviceResponse create(DeviceCreateRequest request) {
        Long id = dsl.insertInto(DEVICE)
                .set(DEVICE.SITE_ID, request.siteId())
                .set(DEVICE.CODE, request.code())
                .set(DEVICE.NAME, request.name())
                .set(DEVICE.TYPE, request.type())
                .set(DEVICE.STATUS, request.status())
                .set(DEVICE.METADATA, jsonMapper.toJson(request.metadata()))
                .returning(DEVICE.ID)
                .fetchSingle(DEVICE.ID);
        return findById(id).orElseThrow();
    }

    /** 分页查询设备，包含站点编码和名称。 */
    public List<DeviceResponse> list(int limit, int offset) {
        return baseSelect()
                .orderBy(DEVICE.ID.desc())
                .limit(limit)
                .offset(offset)
                .fetch(this::mapJoined);
    }

    /** 查询某个站点下的设备。 */
    public List<DeviceResponse> listBySite(Long siteId) {
        return baseSelect()
                .where(DEVICE.SITE_ID.eq(siteId))
                .orderBy(DEVICE.ID.desc())
                .fetch(this::mapJoined);
    }

    /** 按 ID 查询设备详情。 */
    public Optional<DeviceResponse> findById(Long id) {
        return baseSelect()
                .where(DEVICE.ID.eq(id))
                .fetchOptional(this::mapJoined);
    }

    /** 查询设备和站点维度关系，供 telemetry 数据源分析查询使用。 */
    public List<DeviceSiteRef> listDeviceSiteRefs() {
        return dsl.select(DEVICE.ID, DEVICE.SITE_ID)
                .from(DEVICE)
                .fetch(record -> new DeviceSiteRef(record.get(DEVICE.ID), record.get(DEVICE.SITE_ID)));
    }

    /** 构建设备与站点 join 的公共查询片段。 */
    private org.jooq.SelectOnConditionStep<? extends Record> baseSelect() {
        return dsl.select(
                        DEVICE.ID,
                        DEVICE.SITE_ID,
                        SITE.CODE.as("site_code"),
                        SITE.NAME.as("site_name"),
                        DEVICE.CODE,
                        DEVICE.NAME,
                        DEVICE.TYPE,
                        DEVICE.STATUS,
                        DEVICE.METADATA,
                        DEVICE.CREATED_AT)
                .from(DEVICE)
                .join(SITE).on(SITE.ID.eq(DEVICE.SITE_ID));
    }

    private DeviceResponse mapJoined(Record record) {
        return new DeviceResponse(
                record.get(DEVICE.ID),
                record.get(DEVICE.SITE_ID),
                record.get("site_code", String.class),
                record.get("site_name", String.class),
                record.get(DEVICE.CODE),
                record.get(DEVICE.NAME),
                record.get(DEVICE.TYPE),
                record.get(DEVICE.STATUS),
                jsonMapper.fromJson(record.get(DEVICE.METADATA)),
                record.get(DEVICE.CREATED_AT)
        );
    }
}
