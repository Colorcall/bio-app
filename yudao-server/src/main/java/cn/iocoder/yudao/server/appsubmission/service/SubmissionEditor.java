package cn.iocoder.yudao.server.appsubmission.service;

import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionEditReqVO;
import cn.iocoder.yudao.server.appsubmission.controller.vo.SpeciesFieldsVO;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppSubmissionFieldVO;
import cn.iocoder.yudao.server.appsubmission.dal.AppDataSubmissionDO;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.*;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Derive the form from the same business request class used for final approval.
 * Only writable scalar fields and one level of observation rows are accepted.
 * The stored document, never the browser's copy, is the base for each edit.
 */
final class SubmissionEditor {
    private static final Set<String> PROTECTED = new HashSet<>(Arrays.asList(
            "id", "tenantId", "creator", "updater", "createTime", "updateTime", "deleted",
            "isExample", "fieldLocationProof", "identityCorrections", "monitorData",
            "attachment", "attachmentUrls", "remarkMedia", "photoFile", "samplePhoto", "photoName",
            "recordingUrl", "mediaSequence", "fileName", "fileType", "imageUrl", "taskCode"));
    private static final Pattern PATH = Pattern.compile("([a-zA-Z][a-zA-Z0-9_]*)(?:\\[(0|[1-9][0-9]{0,4})\\]\\.([a-zA-Z][a-zA-Z0-9_]*))?");
    private static final Pattern COUNT = Pattern.compile("(?i)(?:count\\w*|\\w+Count)");
    private static final Set<String> LAT = new HashSet<>(Arrays.asList("latitude","gpsLat","gpsStartLat","gpsEndLat","latEnd"));
    private static final Set<String> LON = new HashSet<>(Arrays.asList("longitude","gpsLon","gpsStartLon","gpsEndLon","lonEnd"));
    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);

    private SubmissionEditor() { }

    static String revision(AppDataSubmissionDO row) {
        return DigestUtil.sha256Hex(JsonUtils.toJsonString(Arrays.asList(row.getId(), row.getModuleType(),
                row.getBizTitle(), row.getBizSummary(), row.getPayload())));
    }

    static List<AppSubmissionFieldVO> fields(Class<?> type) {
        List<AppSubmissionFieldVO> fields = new ArrayList<>();
        if (type == SpeciesFieldsVO.class) {
            fields.add(new AppSubmissionFieldVO("genusId", "所属分类", "integer", true, 18, null));
        } else {
            fields.add(new AppSubmissionFieldVO("bizTitle", "数据标题", "text", true, 200, null));
            fields.add(new AppSubmissionFieldVO("bizSummary", "摘要", "text", false, 500, null));
        }
        describe(type, false, fields);
        return fields;
    }

    // Do not traverse inherited persistence/tenant fields on child DOs.
    private static void describe(Class<?> type, boolean child, List<AppSubmissionFieldVO> result) {
        Class<?> parent = type.getSuperclass();
        if (!child && parent != null && parent.getSimpleName().endsWith("BaseVO")) describe(parent, false, result);
        for (Field f : type.getDeclaredFields()) {
            String key = f.getName();
            if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic() || f.isAnnotationPresent(JsonIgnore.class)
                    || PROTECTED.contains(key) || (key.endsWith("Id") && !"reportId".equals(key))) continue;
            Class<?> t = f.getType();
            List<AppSubmissionFieldVO> children = null;
            String kind;
            if (t == String.class) kind = "text";
            else if (t == Integer.class || t == Long.class) kind = "integer";
            else if (t == Double.class || t == BigDecimal.class || t == Float.class) kind = "decimal";
            else if (t == Boolean.class) kind = "boolean";
            else if (t == LocalDate.class) kind = "date";
            else if (t == LocalDateTime.class) kind = "datetime";
            else if (t == LocalTime.class) kind = "time";
            else if (!child && t == List.class && f.getGenericType() instanceof ParameterizedType) {
                Type row = ((ParameterizedType) f.getGenericType()).getActualTypeArguments()[0];
                if (!(row instanceof Class) || !row.getTypeName().startsWith("cn.iocoder.yudao.module.")) continue;
                kind = "list";
                children = new ArrayList<>();
                describe((Class<?>) row, true, children);
                if (children.isEmpty()) continue;
            } else continue;
            Schema label = f.getAnnotation(Schema.class);
            boolean required = f.isAnnotationPresent(NotEmpty.class) || f.isAnnotationPresent(NotNull.class)
                    || f.isAnnotationPresent(NotBlank.class)
                    || ("monitorSaveReqVO".equals(type.getSimpleName()) && ("observer".equals(key) || "weather".equals(key)));
            Size size = f.getAnnotation(Size.class);
            result.add(new AppSubmissionFieldVO(key, label == null ? "" : label.description(), kind, required,
                    size == null ? 4000 : Math.min(4000, size.max()), children));
        }
    }

    private static ServiceException invalid(String message) {
        return new ServiceException(1_009_001_011, message);
    }

    private static AppSubmissionFieldVO find(List<AppSubmissionFieldVO> fields, String key) {
        return fields.stream().filter(field -> field.getKey().equals(key)).findFirst()
                .orElseThrow(() -> invalid("该字段不能在审核时修改，请刷新后重试。"));
    }

    private static Object parse(AppSubmissionFieldVO field, String value) {
        String text = value == null ? "" : value.trim();
        String key = field.getKey();
        String label = field.getLabel().isEmpty() ? key : field.getLabel();
        if (text.isEmpty()) {
            if (field.isRequired()) throw invalid(label + "不能为空");
            return null;
        }
        if (text.length() > field.getMaxLength()) throw invalid(label + "过长");
        try {
            switch (field.getKind()) {
                case "integer":
                    if ("genusId".equals(key)) return Long.valueOf(text);
                    int count = Integer.parseInt(text);
                    if (COUNT.matcher(key).matches() && count < 0) throw invalid("数量不能为负数");
                    return count;
                case "decimal":
                    if (!text.matches("[+-]?(?:\\d{1,18}(?:\\.\\d{1,18})?|\\.\\d{1,18})")) throw invalid(label + "请输入有效数值");
                    BigDecimal n = new BigDecimal(text);
                    if ((LAT.contains(key) && n.abs().compareTo(BigDecimal.valueOf(90)) > 0)
                            || (LON.contains(key) && n.abs().compareTo(BigDecimal.valueOf(180)) > 0))
                        throw invalid("经度应在 -180 到 180 之间，纬度应在 -90 到 90 之间");
                    if (("ph".equalsIgnoreCase(key) || "phValue".equals(key) || "waterPh".equals(key))
                            && (n.signum()<0 || n.compareTo(BigDecimal.valueOf(14))>0)) throw invalid("pH 应在 0 到 14 之间");
                    return n;
                case "date": return LocalDate.parse(text).toString();
                case "datetime": return LocalDateTime.parse(text.replace('T', ' '), DATETIME).format(DATETIME);
                case "time": return LocalTime.parse(text).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
                case "boolean":
                    if (!"true".equals(text) && !"false".equals(text)) throw invalid(label + "请填写是或否");
                    return Boolean.valueOf(text);
                case "text": return text;
                default: throw invalid("不允许替换整个明细集合");
            }
        } catch (NumberFormatException | DateTimeException ex) {
            throw invalid(label + "格式不正确");
        }
    }

    @SuppressWarnings("unchecked")
    static List<Map<String,Object>> apply(AppDataSubmissionDO row, AppDataSubmissionEditReqVO request, Class<?> type) {
        Map<String,Object> payload = JsonUtils.parseObject(row.getPayload(), Map.class);
        if (payload == null) throw invalid("提交内容为空，无法修改");
        List<AppSubmissionFieldVO> fields = fields(type);
        List<Map<String,Object>> edits = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (AppDataSubmissionEditReqVO.Change change : request.getChanges()) {
            String path = change.getPath();
            Matcher match = PATH.matcher(path);
            if (!match.matches() || !seen.add(path)) throw invalid("修改字段无效或重复");
            String key = match.group(1);
            AppSubmissionFieldVO field = find(fields, key);
            Map<String,Object> target = payload;
            if (match.group(2) != null) {
                if (field.getChildren() == null) throw invalid("无效的明细字段");
                int index = Integer.parseInt(match.group(2));
                Object stored = payload.get(key);
                if (stored != null && !(stored instanceof List)) throw invalid("当前明细格式不支持修改");
                List<Object> rows = stored == null ? new ArrayList<>() : (List<Object>) stored;
                if (index > rows.size()) throw invalid("找不到待修改的明细，请刷新重试");
                field = find(field.getChildren(), match.group(3));
                if (index == rows.size()) {
                    if (change.getValue() == null || change.getValue().trim().isEmpty()) throw invalid("新增明细不可为空");
                    rows.add(new LinkedHashMap<String,Object>());
                    payload.put(key, rows);
                }
                if (!(rows.get(index) instanceof Map)) throw invalid("该明细不支持修改");
                target = (Map<String,Object>) rows.get(index);
                key = match.group(3);
            } else if (field.getChildren() != null) throw invalid("不允许覆盖整个明细");
            Object before = "bizTitle".equals(path) ? row.getBizTitle() :
                    "bizSummary".equals(path) ? row.getBizSummary() : target.get(key);
            if (before instanceof Map || before instanceof List) throw invalid("请保留原数据结构");
            Object after = parse(field, change.getValue());
            if (Objects.equals(before, after) || (before instanceof Number && after instanceof Number
                    && before.toString().equals(after.toString()))) continue;
            if ("bizTitle".equals(path)) row.setBizTitle((String) after);
            else if ("bizSummary".equals(path)) row.setBizSummary((String) after);
            else if (after == null) target.remove(key);
            else target.put(key, after);
            Map<String,Object> revision = new LinkedHashMap<>();
            revision.put("path", path);
            revision.put("before", before);
            revision.put("after", after);
            edits.add(revision);
        }
        if (edits.isEmpty()) throw invalid("没有需要保存的修改");
        row.setPayload(JsonUtils.toJsonString(payload));
        return edits;
    }
}
