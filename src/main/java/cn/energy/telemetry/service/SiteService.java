package cn.energy.telemetry.service;

import cn.energy.telemetry.dto.SiteCreateRequest;
import cn.energy.telemetry.dto.SiteResponse;
import cn.energy.telemetry.exception.NotFoundException;
import cn.energy.telemetry.repository.SiteRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

/** 站点业务服务，负责站点用例编排和不存在时的业务异常。 */
@ApplicationScoped // CDI 应用级 Bean：无状态服务复用一个实例即可。
public class SiteService {
    private final SiteRepository siteRepository;

    public SiteService(SiteRepository siteRepository) {
        this.siteRepository = siteRepository;
    }

    /** 创建站点。 */
    public SiteResponse create(SiteCreateRequest request) {
        return siteRepository.create(request);
    }

    /** 分页查询站点列表。 */
    public List<SiteResponse> list(int limit, int offset) {
        return siteRepository.list(limit, offset);
    }

    /** 查询站点详情，未找到时抛出统一 404 异常。 */
    public SiteResponse get(Long id) {
        return siteRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("site not found: " + id));
    }
}
