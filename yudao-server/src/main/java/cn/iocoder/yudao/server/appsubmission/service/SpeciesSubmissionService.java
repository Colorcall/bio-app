package cn.iocoder.yudao.server.appsubmission.service;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.server.appsubmission.controller.vo.SpeciesFieldsVO;
import cn.iocoder.yudao.server.appsubmission.dal.AppDataSubmissionDO;
import cn.iocoder.yudao.server.appsubmission.service.SpeciesCatalog.Kind;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.validation.ConstraintViolation;
import javax.validation.Validator;
import java.util.*;

import static cn.iocoder.yudao.server.appsubmission.service.SpeciesCatalog.*;

/** A proposal stores an immutable baseline and only the new photos. Publication is a separate, locked step. */
@Service
public class SpeciesSubmissionService {
    static final Set<String> MODULES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "SPECIES_ANIMAL_CREATE", "SPECIES_ANIMAL_UPDATE", "SPECIES_PLANT_CREATE", "SPECIES_PLANT_UPDATE")));

    private enum Stage { SUBMIT, AMEND, CHECK, PUBLISH }

    @Resource private SpeciesCatalog catalog;
    @Resource private SpeciesPhotos photos;
    @Resource private Validator validator;

    static boolean supports(String module) {
        return MODULES.contains(module);
    }

    private Kind kind(String module) {
        if (!supports(module)) throw invalid("未知的物种名录类型。");
        return module.startsWith("SPECIES_ANIMAL_") ? Kind.ANIMAL : Kind.PLANT;
    }

    void submit(AppDataSubmissionDO row) {
        if (row.getSubmitterId() == null || row.getClientRecordId() == null) throw invalid("请登录后重新提交物种资料。");
        catalog.requireRead(kind(row.getModuleType()));
        prepare(row, Stage.SUBMIT);
    }

    void verify(AppDataSubmissionDO row) {
        prepare(row, Stage.CHECK);
    }

    void amend(AppDataSubmissionDO row, List<Map<String, Object>> edits) {
        Object prior = JsonUtils.parseObject(row.getPayload(), Map.class).get("taxonomy");
        prepare(row, Stage.AMEND);
        Object next = JsonUtils.parseObject(row.getPayload(), Map.class).get("taxonomy");
        for (Map<String, Object> edit : edits) {
            if ("genusId".equals(edit.get("path"))) {
                edit.put("path", "taxonomy");
                edit.put("before", prior);
                edit.put("after", next);
            }
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Long approve(AppDataSubmissionDO row) {
        Kind kind = kind(row.getModuleType());
        catalog.lockCatalog();
        Map<String, Object> values = prepare(row, Stage.PUBLISH);
        Long id = (Long) values.remove("speciesId");
        return catalog.publish(kind, id, values, row.getSubmitterName());
    }

    private static long id(Object raw) {
        if (!(raw instanceof Integer || raw instanceof Long) || ((Number) raw).longValue() <= 0)
            throw invalid("物种或属编号无效，请重新选择。");
        return ((Number) raw).longValue();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> prepare(AppDataSubmissionDO row, Stage stage) {
        boolean incoming = stage == Stage.SUBMIT;
        boolean lock = stage == Stage.PUBLISH;
        Map<String, Object> input = JsonUtils.parseObject(row.getPayload(), Map.class);
        Kind kind = kind(row.getModuleType());
        boolean edit = row.getModuleType().endsWith("_UPDATE");
        Set<String> allowed = new HashSet<>(TEXT_KEYS);
        allowed.add("genusId");
        allowed.add("addedPhotos");
        if (edit) { allowed.add("speciesId"); allowed.add("baseVersion"); }
        else allowed.add("suggestedGenus");
        if (!incoming) { allowed.add("original"); allowed.add("taxonomy"); }
        if (input == null || !allowed.containsAll(input.keySet())) throw invalid("名录提交中包含不支持的字段。");

        Long speciesId = edit ? id(input.get("speciesId")) : null;
        Map<String, Object> original = edit ? catalog.snapshot(kind, speciesId, lock) : Collections.emptyMap();
        if (edit && !original.get("baseVersion").equals(input.get("baseVersion")))
            throw invalid("正式物种档案已更新，不能覆盖最新资料。请核对原档案并重新提交。");
        String suggestion = "";
        if (input.containsKey("suggestedGenus")) {
            if (!(input.get("suggestedGenus") instanceof String)) throw invalid("请填写有效的属名。");
            suggestion = ((String) input.get("suggestedGenus")).trim();
            if (suggestion.isEmpty() || suggestion.length() > 100 || (incoming && input.containsKey("genusId")))
                throw invalid("请在选择正式分类和手填属名中选择一种，属名限 100 字以内。");
        }
        Long genus = input.containsKey("genusId") ? id(input.get("genusId")) : null;
        if (genus == null && (edit || suggestion.isEmpty())) throw invalid("请选择所属分类或手填属名。");
        if (genus == null && !incoming)
            throw invalid("请先在「编辑数据」中选择正式的属并保存。若尚未收录，请先在分类管理中补充。");
        String taxonomy = genus == null ? "待核对 · " + suggestion : catalog.taxonomy(kind, genus, lock);
        if ((lock || stage == Stage.CHECK) && !taxonomy.equals(input.get("taxonomy")))
            throw invalid("该属的分类信息已变更，请重新核对后再保存。");

        Map<String, Object> fields = new LinkedHashMap<>();
        boolean changed = edit && !Objects.equals(genus, original.get("genusId"));
        for (String key : TEXT_KEYS) {
            String before = (String) original.getOrDefault(key, "");
            Object raw = input.getOrDefault(key, incoming ? before : "");
            if (raw != null && !(raw instanceof String)) throw invalid("物种文字资料格式有误。");
            String value = raw == null ? "" : (String) raw;
            if (!value.equals(before)) value = value.trim();
            if (!value.equals(before)) {
                checkLevel(kind, key, value);
                changed = true;
            }
            fields.put(key, value);
        }
        SpeciesFieldsVO form = JsonUtils.parseObject(JsonUtils.toJsonString(fields), SpeciesFieldsVO.class);
        Set<ConstraintViolation<SpeciesFieldsVO>> violations = validator.validate(form);
        if (!violations.isEmpty()) throw invalid(violations.iterator().next().getMessage());
        catalog.ensureUnique(kind, edit ? speciesId : 0L, form.getChineseName(), form.getSpeciesNameLatin(), lock);

        Map<String, Object> write = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            String key = entry.getKey();
            if (!Objects.equals(original.getOrDefault(key, ""), entry.getValue()))
                write.put(key, entry.getValue());
        }
        if (genus != null) {
            fields.put("genusId", genus);
            write.put("genusId", genus);
        }
        if (!suggestion.isEmpty()) fields.put("suggestedGenus", suggestion);
        // Existing save contracts require both names; all other unchanged columns stay untouched.
        write.put("chineseName", form.getChineseName());
        write.put("speciesNameLatin", form.getSpeciesNameLatin());
        List<Map<String, String>> additions = appendPhotos(kind, row.getSubmitterId(), input.get("addedPhotos"), original, write);
        if (edit && !changed && additions.isEmpty()) throw invalid("请先修改资料或添加图片，再提交审核。");
        if (edit) {
            write.put("speciesId", speciesId);
            fields.put("speciesId", speciesId);
            fields.put("baseVersion", original.get("baseVersion"));
            fields.put("original", incoming ? original : input.get("original"));
        }
        fields.put("taxonomy", taxonomy);
        fields.put("addedPhotos", additions);
        if (incoming || stage == Stage.AMEND) {
            row.setBizTitle((edit ? "修改" : "新增") + kind.label + " · " + form.getChineseName());
            String summary = form.getSpeciesNameLatin() + " · " + taxonomy +
                    (additions.isEmpty() ? "" : " · 新增 " + additions.size() + " 张图片");
            row.setBizSummary(summary.length() > 500 ? summary.substring(0, 497) + "…" : summary);
            row.setPayload(JsonUtils.toJsonString(fields));
        }
        return write;
    }

    private void checkLevel(Kind kind, String key, String value) {
        if (value.isEmpty()) return;
        String digit;
        if ("protectionLevel".equals(key)) digit = kind == Kind.ANIMAL ? "[0-4]" : "[0-2]";
        else if ("endangeredLevel".equals(key)) digit = "[0-6]";
        else return;
        if (!value.matches(digit + "(," + digit + ")*")) throw invalid("保护级别或濒危等级无效，请重新选择。");
    }

    private List<Map<String, String>> appendPhotos(Kind kind, long owner, Object input,
                                                   Map<String, Object> original, Map<String, Object> write) {
        List<Map<String, String>> result = new ArrayList<>();
        if (input == null) return result;
        if (!(input instanceof List) || ((List<?>) input).size() > 12) throw invalid("每次最多追加 12 张物种图片。");
        Set<String> seen = new HashSet<>();
        for (Object raw : (List<?>) input) {
            if (!(raw instanceof Map)) throw invalid("图片资料格式无效。");
            Map<?, ?> record = (Map<?, ?>) raw;
            Object part = record.get("part"), reference = record.get("imageUrl");
            if (record.size() != 2 || !kind.images.contains(part) || !(reference instanceof String))
                throw invalid("请选择当前物种对应的图片部位。");
            String field = (String) part;
            String url = photos.resolve(kind, owner, (String) reference);
            if (!seen.add(url)) throw invalid("请勿重复添加同一张图片。");
            String current = (String) write.getOrDefault(field, original.getOrDefault(field, ""));
            write.put(field, append(current, url));
            Map<String, String> item = new LinkedHashMap<>();
            item.put("part", field);
            item.put("imageUrl", url);
            result.add(item);
        }
        return result;
    }

    static String append(String current, String url) {
        String existing = current.trim();
        if (existing.startsWith("[")) {
            try {
                List<?> items = JsonUtils.parseObject(existing, List.class);
                if (items.stream().anyMatch(item -> !(item instanceof String))) throw invalid("图片旧格式不兼容。");
                existing = String.join(",", items.toArray(new String[0]));
            } catch (RuntimeException e) {
                throw invalid("原图资料需要管理端核对，本次未覆盖原图。");
            }
        }
        if (!existing.isEmpty()) {
            String[] items = existing.split("[,;\\n]\\s*(?=https?://|/)");
            for (String item : items) {
                if (item.trim().equals(url)) throw invalid("该部位已有相同图片。");
            }
            if (items.length >= 5) throw invalid("该部位已有 5 张图片，请核对后再提交。");
        }
        String merged = existing.isEmpty() ? url : existing + "," + url;
        if (merged.length() > 512) throw invalid("该部位的图片地址总长度超出名录容量，请减少图片后重试。");
        return merged;
    }
}
