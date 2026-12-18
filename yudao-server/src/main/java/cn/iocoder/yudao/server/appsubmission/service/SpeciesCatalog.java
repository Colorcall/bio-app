package cn.iocoder.yudao.server.appsubmission.service;

import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.security.core.service.SecurityFrameworkService;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.*;
import cn.iocoder.yudao.module.bio.service.species.BioAnimalsService;
import cn.iocoder.yudao.module.bio.service.species.BioPlantsService;
import cn.iocoder.yudao.server.appsubmission.controller.vo.SpeciesFieldsVO;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

/** Reads fresh, tenant-scoped snapshots; formal writes use the existing domain services and cache eviction. */
@Component
public class SpeciesCatalog {
    static final int INVALID = 1_009_001_005;
    static final List<String> TEXT_KEYS = SubmissionEditor.fields(SpeciesFieldsVO.class).stream()
            .map(field -> field.getKey()).filter(key -> !"genusId".equals(key)).collect(Collectors.toList());

    public enum Kind {
        ANIMAL("动物", "bio_animals", "animal_id", "bio:animals:query",
                "appearanceImageUrl", "headImageUrl", "bodyImageUrl", "habitatImageUrl", "limpsImageUrl", "tailImageUrl"),
        PLANT("植物", "bio_plants", "plant_id", "bio:plants:query",
                "wholeImageUrl", "communityImageUrl", "leafImageUrl", "rootImageUrl", "stemImageUrl",
                "flowerImageUrl", "fruitImageUrl");

        final String label, table, key, permission;
        final List<String> images;

        Kind(String label, String table, String key, String permission, String... images) {
            this.label = label;
            this.table = table;
            this.key = key;
            this.permission = permission;
            this.images = Arrays.asList(images);
        }
    }

    @Resource private JdbcTemplate jdbc;
    @Resource private SecurityFrameworkService security;
    @Resource private BioAnimalsService animals;
    @Resource private BioPlantsService plants;

    static ServiceException invalid(String message) {
        return new ServiceException(INVALID, message);
    }

    private Kind parseKind(String kind) {
        if ("animal".equals(kind)) return Kind.ANIMAL;
        if ("plant".equals(kind)) return Kind.PLANT;
        throw invalid("请选择动物或植物名录。");
    }

    public Kind readableKind(String kind) {
        return requireRead(parseKind(kind));
    }

    Kind requireRead(Kind kind) {
        if (!security.hasPermission(kind.permission)) throw new AccessDeniedException("无权访问该物种名录");
        return kind;
    }

    private static final String GENERA = "SELECT id, name, phylum, clazz, order_name, family, genus, latin " +
            "FROM bio_classification WHERE tenant_id=? AND deleted=0 AND status=0 AND type=? " +
            "AND genus IS NOT NULL AND TRIM(genus)<>'' ";

    /** Bound search results even for a large taxonomy. A species with no existing records can still be added. */
    public List<Map<String, Object>> genera(String kind, String query) {
        Kind type = parseKind(kind);
        if (!security.hasAnyPermissions(type.permission, "app:submission:review"))
            throw new AccessDeniedException("无权访问该物种名录");
        String term = query == null ? "" : query.trim();
        if (term.length() > 100) throw invalid("搜索词不能超过 100 字。");
        return jdbc.query(GENERA +
                        "AND LOCATE(?, CONCAT_WS(' ',name,genus,latin,family,order_name,clazz,phylum))>0 " +
                        "ORDER BY genus,id LIMIT 51",
                (rs, i) -> genus(rs), TenantContextHolder.getRequiredTenantId(), type.label, term);
    }

    private Map<String, Object> genus(ResultSet rs) throws SQLException {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", rs.getLong("id"));
        result.put("name", rs.getString("genus"));
        result.put("latin", rs.getString("latin"));
        List<String> path = new ArrayList<>();
        for (String key : Arrays.asList("phylum", "clazz", "order_name", "family", "genus")) {
            String item = rs.getString(key);
            if (item != null && !item.trim().isEmpty()) path.add(item.trim());
        }
        result.put("path", String.join(" › ", path));
        return result;
    }

    String taxonomy(Kind kind, long genusId, boolean lock) {
        List<Map<String, Object>> rows = jdbc.query(GENERA + "AND id=?" + (lock ? " FOR UPDATE" : ""),
                (rs, i) -> genus(rs), TenantContextHolder.getRequiredTenantId(), kind.label, genusId);
        if (rows.isEmpty()) throw invalid("所选属不属于当前" + kind.label + "名录或已停用，请重新选择。");
        return (String) rows.get(0).get("path");
    }

    public Map<String, Object> source(String kind, long id) {
        return snapshot(readableKind(kind), id, false);
    }

    Map<String, Object> snapshot(Kind kind, long id, boolean lock) {
        Long tenant = TenantContextHolder.getRequiredTenantId();
        List<String> keys = new ArrayList<>(TEXT_KEYS);
        keys.addAll(kind.images);
        // The identifiers come only from the enum and SpeciesFieldsVO, never from the incoming payload.
        List<Map<String, Object>> rows = jdbc.query("SELECT * FROM " + kind.table + " WHERE tenant_id=? AND " +
                kind.key + "=? AND deleted=0" + (lock ? " FOR UPDATE" : ""), (rs, i) -> {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("speciesId", id);
            result.put("genusId", rs.getLong("genus_id"));
            for (String key : keys) {
                String column = key.replaceAll("([A-Z])", "_$1").toLowerCase(Locale.ROOT);
                String value = rs.getString(column);
                if (value != null && !value.isEmpty()) result.put(key, value);
            }
            result.put("baseVersion", DigestUtil.sha256Hex(JsonUtils.toJsonString(Arrays.asList(tenant,
                    kind.name(), rs.getString("update_time"), rs.getBoolean("displayed"), result))));
            return result;
        }, tenant, id);
        if (rows.isEmpty()) throw invalid("该物种已删除或不属于当前机构，不能继续修改。");
        Map<String, Object> row = rows.get(0);
        row.put("taxonomy", taxonomy(kind, (Long) row.get("genusId"), lock));
        return row;
    }

    // Serialize catalog approvals per tenant, including when two additions refer to different genera.
    void lockCatalog() {
        if (jdbc.queryForList("SELECT id FROM bio_classification WHERE tenant_id=? AND deleted=0 " +
                "ORDER BY id LIMIT 1 FOR UPDATE", Long.class, TenantContextHolder.getRequiredTenantId()).isEmpty())
            throw invalid("当前机构尚未配置物种分类。");
    }

    void ensureUnique(Kind kind, long exceptId, String name, String latin, boolean lock) {
        // Locking reads at approval see the latest committed data even after a repeatable-read snapshot.
        List<Long> matches = jdbc.queryForList("SELECT " + kind.key + " FROM " + kind.table +
                        " WHERE tenant_id=? AND deleted=0 AND " + kind.key + "<>? " +
                        "AND (LOWER(TRIM(species_name_latin))=LOWER(?) OR TRIM(chinese_name)=?) LIMIT 1" +
                        (lock ? " FOR UPDATE" : ""), Long.class, TenantContextHolder.getRequiredTenantId(),
                exceptId, latin, name);
        if (!matches.isEmpty()) throw invalid("名录中已有相同中文名称或拉丁学名的物种（编号 " +
                matches.get(0) + "），请核对并从原档案提交修改。");
    }

    Long publish(Kind kind, Long id, Map<String, Object> values, String submitter) {
        if (kind == Kind.ANIMAL) {
            if (id == null) return animals.createAnimals(fill(new BioAnimalsCreateReqVO(), values, submitter));
            BioAnimalsUpdateReqVO request = fill(new BioAnimalsUpdateReqVO(), values, null);
            request.setAnimalId(id);
            animals.updateAnimals(request);
        } else {
            if (id == null) return plants.createPlants(fill(new BioPlantsCreateReqVO(), values, submitter));
            BioPlantsUpdateReqVO request = fill(new BioPlantsUpdateReqVO(), values, null);
            request.setPlantId(Math.toIntExact(id));
            plants.updatePlants(request);
        }
        return id;
    }

    private <T> T fill(T target, Map<String, Object> values, String submitter) {
        BeanWrapper bean = new BeanWrapperImpl(target);
        bean.setPropertyValues(values);
        if (submitter != null) {
            bean.setPropertyValue("creatorName", submitter);
            bean.setPropertyValue("displayed", true);
        }
        return target;
    }
}
