package cn.energy.telemetry.repository;

import static cn.energy.telemetry.jooq.main.Tables.SITE;

import cn.energy.telemetry.config.MainDsl;
import cn.energy.telemetry.dto.SiteCreateRequest;
import cn.energy.telemetry.dto.SiteResponse;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;
import org.jooq.DSLContext;

/** 站点 Repository，只包含 main 数据源上的 jOOQ 查询。 */
@ApplicationScoped // CDI 应用级 Bean：Repository 无状态，可复用。
public class SiteRepository {
    private final DSLContext dsl;

    public SiteRepository(@MainDsl DSLContext dsl) {
        this.dsl = dsl;
    }

    /** 插入站点并返回数据库生成的完整字段。 */
    public SiteResponse create(SiteCreateRequest request) {
        return dsl.insertInto(SITE)
                .set(SITE.CODE, request.code())
                .set(SITE.NAME, request.name())
                .set(SITE.LOCATION, request.location())
                .returning(SITE.ID, SITE.CODE, SITE.NAME, SITE.LOCATION, SITE.CREATED_AT)
                .fetchSingle(this::map);
    }

    /** 分页查询站点。 */
    public List<SiteResponse> list(int limit, int offset) {
        return dsl.selectFrom(SITE)
                .orderBy(SITE.ID.desc())
                .limit(limit)
                .offset(offset)
                .fetch(this::map);
    }

    /** 按 ID 查询站点。 */
    public Optional<SiteResponse> findById(Long id) {
        return dsl.selectFrom(SITE)
                .where(SITE.ID.eq(id))
                .fetchOptional(this::map);
    }

    private SiteResponse map(cn.energy.telemetry.jooq.main.tables.records.SiteRecord record) {
        return new SiteResponse(
                record.getId(),
                record.getCode(),
                record.getName(),
                record.getLocation(),
                record.getCreatedAt()
        );
    }
}
