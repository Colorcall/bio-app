package cn.iocoder.yudao.server.appsubmission.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.animal.controller.admin.Amphibmonitor.vo.AmphibSurveyEventSaveReqVO;
import cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo.FishSurveyEventSaveReqVO;
import cn.iocoder.yudao.module.animal.controller.admin.Reptilemonitor.vo.ReptileSurveyEventSaveReqVO;
import cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo.monitorSaveReqVO;
import cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo.MammalMonitorSaveReqVO;
import cn.iocoder.yudao.module.animal.controller.admin.nest.vo.NestSaveReqVO;
import cn.iocoder.yudao.module.animal.controller.admin.nestrecord.vo.NestRecordSaveReqVO;
import cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord.vo.EpidemicRecordSaveReqVO;
import cn.iocoder.yudao.module.animal.service.Amphibmonitor.AmphibSurveyEventService;
import cn.iocoder.yudao.module.animal.service.Fishmonitor.FishSurveyEventService;
import cn.iocoder.yudao.module.animal.service.Reptilemonitor.ReptileSurveyEventService;
import cn.iocoder.yudao.module.animal.service.birdmonitor.monitorService;
import cn.iocoder.yudao.module.animal.service.mammalmonitor.MammalMonitorService;
import cn.iocoder.yudao.module.animal.service.nest.NestService;
import cn.iocoder.yudao.module.animal.service.nestrecord.NestRecordService;
import cn.iocoder.yudao.module.animal.service.epidemicrecord.EpidemicRecordService;
import cn.iocoder.yudao.module.env.controller.admin.hydrology.vo.EnvHydrologyRecordCreateReqVO;
import cn.iocoder.yudao.module.env.controller.admin.meteorology.vo.EnvMeteorologyRecordCreateReqVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationSaveReqVO;
import cn.iocoder.yudao.module.env.controller.admin.waterquality.vo.EnvWaterQualityRecordCreateReqVO;
import cn.iocoder.yudao.module.env.dal.dataobject.station.EnvironmentalMonitoringStationDO;
import cn.iocoder.yudao.module.env.dal.mysql.station.EnvironmentalMonitoringStationMapper;
import cn.iocoder.yudao.module.env.service.hydrology.EnvHydrologyRecordService;
import cn.iocoder.yudao.module.env.service.meteorology.EnvMeteorologyRecordService;
import cn.iocoder.yudao.module.env.service.station.EnvironmentalMonitoringStationService;
import cn.iocoder.yudao.module.env.service.waterquality.EnvWaterQualityRecordService;
import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.PlantMonitorRecordCreateReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratCreateReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.site.vo.PlantMonitorSiteCreateReqVO;
import cn.iocoder.yudao.module.plant.service.monitor.PlantMonitorRecordService;
import cn.iocoder.yudao.module.plant.service.quadrat.PlantQuadratService;
import cn.iocoder.yudao.module.plant.service.site.PlantMonitorSiteService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import cn.iocoder.yudao.server.appsubmission.controller.vo.*;
import cn.iocoder.yudao.server.appsubmission.dal.AppDataSubmissionDO;
import cn.iocoder.yudao.server.appsubmission.dal.AppDataSubmissionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalMonitorMapper;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalMonitorDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import javax.annotation.Resource;
import javax.validation.ConstraintViolation;
import javax.validation.Validator;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AppDataSubmissionServiceImpl implements AppDataSubmissionService {

    private static final ErrorCode NOT_FOUND = new ErrorCode(1_009_001_001, "待审核数据不存在");
    private static final ErrorCode ALREADY_REVIEWED = new ErrorCode(1_009_001_002, "该数据已被审核，请刷新列表");
    private static final ErrorCode UNSUPPORTED_MODULE = new ErrorCode(1_009_001_003, "不支持的数据类型");
    private static final ErrorCode REJECT_COMMENT_REQUIRED = new ErrorCode(1_009_001_004, "驳回时必须填写原因");
    private static final ErrorCode INVALID_PAYLOAD = new ErrorCode(1_009_001_005, "提交的业务数据校验失败");
    private static final ErrorCode INVALID_ATTACHMENT_PATH = new ErrorCode(1_009_001_006, "附件字段无效，请刷新后重试");
    private static final ErrorCode DUPLICATE_BUSINESS = new ErrorCode(1_009_001_007, "存在重复业务记录，请核对后再审核");
    private static final ErrorCode STALE_PAYLOAD = new ErrorCode(1_009_001_008, "提交资料已被其他人修改或审核，请刷新后重试");
    private static final ErrorCode INVALID_CORRECTION = new ErrorCode(1_009_001_009, "修正资料无效，请填写完整字段及修正原因");
    private static final ErrorCode SUBMISSION_ID_CONFLICT = new ErrorCode(1_009_001_010,
            "此记录编号已提交其他内容，请在我的提交中核对原记录");
    private static final ObjectMapper REQUEST_JSON = new ObjectMapper()
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);

    private static final Pattern PAYLOAD_PATH_TOKEN = Pattern.compile("([^.\\[\\]]+)|\\[(\\d+)\\]");
    private static final Set<String> ATTACHMENT_FIELDS = new HashSet<>(Arrays.asList(
            "attachmentUrls", "remarkMedia", "photoFile", "mediaSequence", "recordingUrl"));

    private static final Set<String> SUPPORTED_MODULES = new HashSet<>(Arrays.asList(
            "PLANT_SITE", "PLANT_QUADRAT", "PLANT_MONITOR",
            "ANIMAL_BIRD", "ANIMAL_MAMMAL", "ANIMAL_FISH",
            "ANIMAL_AMPHIBIAN", "ANIMAL_REPTILE", "ANIMAL_NEST",
            "ANIMAL_NEST_RECORD", "ANIMAL_EPIDEMIC_RECORD", "ENV_METEOROLOGY",
            "ENV_HYDROLOGY", "ENV_WATER_QUALITY", "ENV_STATION"));

    static {
        SUPPORTED_MODULES.addAll(SpeciesSubmissionService.MODULES);
    }

    @Resource private SpeciesSubmissionService species;
    @Resource private AppDataSubmissionMapper mapper;
    @Resource private MammalMonitorMapper mammalMonitorMapper;
    @Resource private AdminUserApi adminUserApi;
    @Resource private Validator validator;
    @Resource private PlantMonitorRecordService plantMonitorRecordService;
    @Resource private PlantMonitorSiteService plantMonitorSiteService;
    @Resource private PlantQuadratService plantQuadratService;
    @Resource private monitorService birdMonitorService;
    @Resource private MammalMonitorService mammalMonitorService;
    @Resource private FishSurveyEventService fishSurveyEventService;
    @Resource private AmphibSurveyEventService amphibSurveyEventService;
    @Resource private ReptileSurveyEventService reptileSurveyEventService;
    @Resource private NestService nestService;
    @Resource private NestRecordService nestRecordService;
    @Resource private EpidemicRecordService epidemicRecordService;
    @Resource private EnvMeteorologyRecordService meteorologyRecordService;
    @Resource private EnvHydrologyRecordService hydrologyRecordService;
    @Resource private EnvWaterQualityRecordService waterQualityRecordService;
    @Resource private EnvironmentalMonitoringStationService stationService;
    @Resource private EnvironmentalMonitoringStationMapper stationMapper;

    @Override
    public Long create(AppDataSubmissionCreateReqVO reqVO, Long submitterId) {
        String moduleType = reqVO.getModuleType().trim().toUpperCase();
        if (!SUPPORTED_MODULES.contains(moduleType)) {
            throw new ServiceException(UNSUPPORTED_MODULE);
        }
        String clientRecordId = reqVO.getClientRecordId();
        if (clientRecordId != null && (submitterId == null || clientRecordId.trim().isEmpty())) {
            throw new ServiceException(INVALID_PAYLOAD);
        }
        Long tenantId = clientRecordId == null ? null : TenantContextHolder.getRequiredTenantId();
        String requestHash = clientRecordId == null ? null : requestHash(reqVO, moduleType);
        if (clientRecordId != null) {
            AppDataSubmissionDO existing = mapper.selectByClientRecordId(tenantId, submitterId, clientRecordId);
            if (existing != null) return verifyRetry(existing, requestHash);
        }
        AppDataSubmissionDO data = new AppDataSubmissionDO();
        data.setSubmissionNo(buildSubmissionNo());
        data.setClientRecordId(clientRecordId);
        data.setClientRequestHash(requestHash);
        data.setModuleType(moduleType);
        data.setBizTitle(reqVO.getBizTitle());
        data.setBizSummary(reqVO.getBizSummary());
        data.setPayload(JsonUtils.toJsonString(reqVO.getPayload()));
        data.setStatus(0);
        data.setSubmitterId(submitterId);
        data.setSubmitterName(userName(submitterId));
        data.setSubmitTime(LocalDateTime.now());
        if (SpeciesSubmissionService.supports(moduleType)) species.submit(data);
        try {
            mapper.insert(data);
        } catch (DuplicateKeyException duplicate) {
            // Concurrent requests can both miss the initial lookup. The unique index selects the winner.
            if (clientRecordId != null) {
                AppDataSubmissionDO existing = mapper.selectByClientRecordId(tenantId, submitterId, clientRecordId);
                if (existing != null) return verifyRetry(existing, requestHash);
            }
            throw duplicate;
        }
        return data.getId();
    }

    /**
     * The original request hash stays unchanged when a reviewer amends the payload.
     * Query by the authenticated tenant and user, and never create a submission here.
     */
    @Override
    public Long receipt(AppDataSubmissionCreateReqVO reqVO, Long submitterId) {
        String clientRecordId = reqVO.getClientRecordId();
        if (submitterId == null || clientRecordId == null || clientRecordId.trim().isEmpty()) {
            throw new ServiceException(INVALID_PAYLOAD);
        }
        String moduleType = reqVO.getModuleType().trim().toUpperCase();
        if (!SUPPORTED_MODULES.contains(moduleType)) {
            throw new ServiceException(UNSUPPORTED_MODULE);
        }
        AppDataSubmissionDO existing = mapper.selectByClientRecordId(
                TenantContextHolder.getRequiredTenantId(), submitterId, clientRecordId);
        if (existing == null) return 0L;
        return verifyRetry(existing, requestHash(reqVO, moduleType));
    }

    private String requestHash(AppDataSubmissionCreateReqVO reqVO, String moduleType) {
        try {
            return DigestUtil.sha256Hex(REQUEST_JSON.writeValueAsString(Arrays.asList(
                    moduleType, reqVO.getBizTitle(), reqVO.getBizSummary(), reqVO.getPayload())));
        } catch (JsonProcessingException ex) {
            throw new ServiceException(INVALID_PAYLOAD);
        }
    }

    private Long verifyRetry(AppDataSubmissionDO existing, String requestHash) {
        if (existing.getId() == null || existing.getId() <= 0 || !requestHash.equals(existing.getClientRequestHash())) {
            throw new ServiceException(SUBMISSION_ID_CONFLICT);
        }
        return existing.getId();
    }

    @Override
    public PageResult<AppDataSubmissionRespVO> getPage(AppDataSubmissionPageReqVO reqVO) {
        PageResult<AppDataSubmissionDO> page = mapper.selectPage(reqVO);
        List<AppDataSubmissionRespVO> list = page.getList().stream().map(this::toResp).collect(Collectors.toList());
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public AppDataSubmissionRespVO get(Long id) {
        AppDataSubmissionDO data = mapper.selectById(id);
        if (data == null) throw new ServiceException(NOT_FOUND);
        AppDataSubmissionRespVO response = toResp(data);
        if (Integer.valueOf(0).equals(data.getStatus()) && SUPPORTED_MODULES.contains(data.getModuleType())) {
            response.setEditFields(SubmissionEditor.fields(requestType(data.getModuleType())));
        }
        response.setEditHistory(mapper.selectEdits(TenantContextHolder.getRequiredTenantId(), data.getId()));
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void edit(AppDataSubmissionEditReqVO reqVO, Long editorId) {
        if (editorId == null || !validator.validate(reqVO).isEmpty()) {
            throw new ServiceException(INVALID_PAYLOAD.getCode(), "请核对需要保存的字段和修改说明");
        }
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        AppDataSubmissionDO data = mapper.lockForEdit(reqVO.getId(), tenantId);
        if (data == null || !tenantId.equals(data.getTenantId())) throw new ServiceException(NOT_FOUND);
        if (!Integer.valueOf(0).equals(data.getStatus())) throw new ServiceException(ALREADY_REVIEWED);
        if (!SubmissionEditor.revision(data).equals(reqVO.getEditVersion())) throw new ServiceException(STALE_PAYLOAD);
        Class<?> type = requestType(data.getModuleType());
        List<Map<String, Object>> edits = SubmissionEditor.apply(data, reqVO, type);
        if ("ANIMAL_MAMMAL".equals(data.getModuleType()) && StrUtil.isBlank(reqVO.getReason())
                && edits.stream().anyMatch(e -> Arrays.asList("recordCode", "surveyDate", "noteTaker",
                "surveyLocation", "sampleLinenumber").contains(e.get("path")))) {
            throw new ServiceException(INVALID_CORRECTION.getCode(), "更改兽类调查识别信息时，请填写修改说明。");
        }
        parseAndValidate(data.getPayload(), type);
        if (SpeciesSubmissionService.supports(data.getModuleType())) {
            species.amend(data, edits);
        } else {
            AppDataSubmissionReviewCheckRespVO check = checkBusiness(data);
            if (!check.isCanApprove()) throw new ServiceException(DUPLICATE_BUSINESS.getCode(), check.getMessage());
        }
        // Do not update the original client request hash. Offline retries must still get their receipt.
        if (mapper.updatePendingDetails(data, editorId) != 1) throw new ServiceException(STALE_PAYLOAD);
        if (mapper.appendEdit(tenantId, data.getId(), editorId, userName(editorId),
                StrUtil.trim(reqVO.getReason()), JsonUtils.toJsonString(edits)) != 1) {
            throw new ServiceException(INVALID_PAYLOAD.getCode(), "未能保存修改记录，本次修改已取消");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(AppDataSubmissionReviewReqVO reqVO, Long reviewerId) {
        if (!reqVO.getApproved() && StrUtil.isBlank(reqVO.getComment())) {
            throw new ServiceException(REJECT_COMMENT_REQUIRED);
        }
        if (mapper.claimForReview(reqVO.getId()) == 0) {
            if (mapper.selectById(reqVO.getId()) == null) throw new ServiceException(NOT_FOUND);
            throw new ServiceException(ALREADY_REVIEWED);
        }
        AppDataSubmissionDO data = mapper.selectById(reqVO.getId());
        // claimForReview holds the lock until commit. A stale decision rolls the claim back.
        if (reqVO.getEditVersion() != null && !reqVO.getEditVersion().equals(SubmissionEditor.revision(data))) {
            throw new ServiceException(STALE_PAYLOAD);
        }
        boolean catalog = SpeciesSubmissionService.supports(data.getModuleType());
        if (catalog && (reviewerId == null || reqVO.getEditVersion() == null)) throw new ServiceException(STALE_PAYLOAD);
        Long bizId = null;
        if (reqVO.getApproved()) {
            try {
                if (catalog) {
                    bizId = species.approve(data);
                } else {
                    AppDataSubmissionReviewCheckRespVO check = checkBusiness(data);
                    if (!check.isCanApprove()) throw new ServiceException(DUPLICATE_BUSINESS.getCode(), check.getMessage());
                    bizId = dispatch(data.getModuleType(), data.getPayload());
                }
            } catch (IllegalArgumentException ex) {
                // The station can also change between validation and the business service lookup.
                if (!Arrays.asList("ENV_METEOROLOGY", "ENV_HYDROLOGY", "ENV_WATER_QUALITY").contains(data.getModuleType())) throw ex;
                throw new ServiceException(INVALID_PAYLOAD.getCode(), "环境监测记录无法入库，请核对站点和采集信息后重试。");
            } catch (DuplicateKeyException ex) {
                // The database constraint also protects concurrent approvals.
                throw new ServiceException(DUPLICATE_BUSINESS.getCode(), "同类调查记录已存在或刚被其他审核员入库，请刷新核对。当前提交仍保留待审核，未覆盖已有数据。");
            }
        }
        data.setStatus(reqVO.getApproved() ? 1 : 2);
        data.setBizId(bizId);
        data.setReviewerId(reviewerId);
        data.setReviewerName(userName(reviewerId));
        data.setReviewTime(LocalDateTime.now());
        data.setReviewComment(reqVO.getComment());
        if (mapper.updateById(data) != 1) throw new ServiceException(STALE_PAYLOAD);
    }

    @Override
    public AppDataSubmissionReviewCheckRespVO checkReview(Long id) {
        AppDataSubmissionDO data = mapper.selectById(id);
        if (data == null) throw new ServiceException(NOT_FOUND);
        if (!Integer.valueOf(0).equals(data.getStatus())) throw new ServiceException(ALREADY_REVIEWED);
        try {
            // A preview never claims the row. Approval repeats validation against the latest data.
            parseAndValidate(data.getPayload(), requestType(data.getModuleType()));
            return checkBusiness(data);
        } catch (ServiceException invalid) {
            if (!Objects.equals(invalid.getCode(), INVALID_PAYLOAD.getCode())) throw invalid;
            AppDataSubmissionReviewCheckRespVO result = new AppDataSubmissionReviewCheckRespVO();
            result.setCanApprove(false);
            result.setMessage(invalid.getMessage());
            return result;
        }
    }

    private AppDataSubmissionReviewCheckRespVO checkBusiness(AppDataSubmissionDO data) {
        AppDataSubmissionReviewCheckRespVO result = new AppDataSubmissionReviewCheckRespVO();
        result.setCanApprove(true);
        if (SpeciesSubmissionService.supports(data.getModuleType())) {
            species.verify(data);
            return result;
        }
        if (!"ANIMAL_MAMMAL".equals(data.getModuleType())) return result;
        MammalMonitorSaveReqVO request = parseAndValidate(data.getPayload(), MammalMonitorSaveReqVO.class);
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId == null) throw new ServiceException(INVALID_PAYLOAD.getCode(), "机构信息缺失，请重新登录。");
        MammalMonitorDO existing = mammalMonitorMapper.selectByCompositeKeyIncludeDeleted(request.getRecordCode(), request.getSurveyType(),
                request.getSurveyDate(), request.getNoteTaker(), request.getSurveyLocation(), request.getSampleLinenumber(), tenantId);
        if (existing == null) return result;
        result.setCanApprove(false);
        result.setConflictId(existing.getId());
        result.setMessage("该兽类调查与正式记录 #" + existing.getId() + " 的调查编号、调查方式、日期、记录人、地点及样线编号重复。"
                + (Boolean.TRUE.equals(existing.getDeleted()) ? "该正式记录已逻辑删除，仍占用唯一编号，请先核对原记录。" : "")
                + "请对照核实；仅在原填写有误时修正后重审。同一次调查的补充资料请在正式记录中维护。当前提交仍保留待审核，未覆盖已有数据。");
        Map<String, Object> pending = JsonUtils.parseObject(data.getPayload(), Map.class);
        Map<String, Object> original = JsonUtils.parseObject(JsonUtils.toJsonString(existing), Map.class);
        pending.put("surveyDate", request.getSurveyDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        original.put("surveyDate", existing.getSurveyDate() == null ? null : existing.getSurveyDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        LinkedHashMap<String, String> labels = new LinkedHashMap<>();
        labels.put("recordCode", "调查活动编号"); labels.put("surveyType", "调查方式"); labels.put("surveyDate", "调查日期时间");
        labels.put("noteTaker", "记录人"); labels.put("surveyLocation", "调查地点"); labels.put("sampleLinenumber", "样线编号");
        labels.put("monitoringArea", "监测区域"); labels.put("habitat", "生境"); labels.put("weather", "天气"); labels.put("notes", "备注");
        result.setFields(labels.entrySet().stream().map(entry -> {
            AppDataSubmissionReviewCheckRespVO.FieldComparison field = new AppDataSubmissionReviewCheckRespVO.FieldComparison();
            field.setLabel(entry.getValue());
            field.setSubmitted(comparisonText(pending.get(entry.getKey())));
            field.setExisting(comparisonText(original.get(entry.getKey())));
            field.setDifferent(!Objects.equals(field.getSubmitted(), field.getExisting()));
            return field;
        }).collect(Collectors.toList()));
        return result;
    }

    private String comparisonText(Object value) {
        if (value == null) return "未填写";
        if (value instanceof List) return ((List<?>) value).stream().map(String::valueOf).collect(Collectors.joining("-"));
        return String.valueOf(value).replace('T', ' ');
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @SuppressWarnings("unchecked")
    public void correctIdentity(AppDataSubmissionIdentityReqVO reqVO, Long reviewerId) {
        if (!validator.validate(reqVO).isEmpty() || StrUtil.isBlank(reqVO.getReason())) throw new ServiceException(INVALID_CORRECTION);
        AppDataSubmissionDO data = mapper.selectById(reqVO.getId());
        if (data == null) throw new ServiceException(NOT_FOUND);
        if (!Integer.valueOf(0).equals(data.getStatus())) throw new ServiceException(ALREADY_REVIEWED);
        if (!"ANIMAL_MAMMAL".equals(data.getModuleType())) throw new ServiceException(UNSUPPORTED_MODULE);
        if (!Objects.equals(DigestUtil.sha256Hex(data.getPayload()), reqVO.getPayloadVersion())) throw new ServiceException(STALE_PAYLOAD);
        Map<String, Object> payload = JsonUtils.parseObject(data.getPayload(), Map.class);
        Map<String, Object> before = identitySnapshot(payload);
        payload.put("recordCode", reqVO.getRecordCode().trim());
        payload.put("surveyDate", reqVO.getSurveyDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        payload.put("noteTaker", reqVO.getNoteTaker()); payload.put("surveyLocation", reqVO.getSurveyLocation()); payload.put("sampleLinenumber", reqVO.getSampleLinenumber());
        Map<String, Object> after = identitySnapshot(payload);
        if (before.equals(after)) throw new ServiceException(INVALID_CORRECTION.getCode(), "调查信息未发生修改，无需保存。");
        AppDataSubmissionDO candidate = new AppDataSubmissionDO(); candidate.setModuleType(data.getModuleType()); candidate.setPayload(JsonUtils.toJsonString(payload));
        AppDataSubmissionReviewCheckRespVO check = checkBusiness(candidate);
        if (!check.isCanApprove()) throw new ServiceException(DUPLICATE_BUSINESS.getCode(), check.getMessage());
        List<Map<String, Object>> history = new ArrayList<>();
        if (payload.get("identityCorrections") instanceof List) history.addAll((List<Map<String, Object>>) payload.get("identityCorrections"));
        if (history.size() >= 20) throw new ServiceException(INVALID_CORRECTION.getCode(), "修正次数过多，请核对后重新提交。");
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("correctionTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        change.put("corrector", userName(reviewerId)); change.put("correctorId", reviewerId); change.put("reason", reqVO.getReason().trim());
        change.put("before", before); change.put("after", after); history.add(change); payload.put("identityCorrections", history);
        if (mapper.updatePendingPayload(data.getId(), data.getPayload(), JsonUtils.toJsonString(payload), reviewerId) == 0) throw new ServiceException(STALE_PAYLOAD);
    }

    private Map<String, Object> identitySnapshot(Map<String, Object> payload) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : Arrays.asList("recordCode", "surveyDate", "noteTaker", "surveyLocation", "sampleLinenumber")) result.put(key, payload.get(key));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @SuppressWarnings("unchecked")
    public void replaceAttachment(AppDataSubmissionAttachmentReqVO reqVO) {
        AppDataSubmissionDO data = mapper.selectById(reqVO.getId());
        if (data == null) {
            throw new ServiceException(NOT_FOUND);
        }
        if (data.getStatus() == null || data.getStatus() != 0) {
            throw new ServiceException(ALREADY_REVIEWED);
        }

        Map<String, Object> payload = JsonUtils.parseObject(data.getPayload(), Map.class);
        if (payload == null) {
            throw new ServiceException(INVALID_PAYLOAD);
        }
        if (SpeciesSubmissionService.supports(data.getModuleType())) throw new ServiceException(INVALID_ATTACHMENT_PATH);
        setAttachmentValue(payload, reqVO.getPath(), reqVO.getUrl());
        if (mapper.updatePendingPayload(data.getId(), data.getPayload(), JsonUtils.toJsonString(payload)) == 0) {
            throw new ServiceException(ALREADY_REVIEWED.getCode(), "提交数据已变化，请刷新后重试");
        }
    }

    @SuppressWarnings("unchecked")
    private void setAttachmentValue(Map<String, Object> payload, String path, String url) {
        List<Object> tokens = new ArrayList<>();
        Matcher matcher = PAYLOAD_PATH_TOKEN.matcher(path);
        int consumed = 0;
        while (matcher.find()) {
            if (matcher.start() != consumed || (consumed > 0 && path.charAt(consumed) == '.')) {
                if (matcher.start() != consumed + 1 || path.charAt(consumed) != '.') {
                    throw new ServiceException(INVALID_ATTACHMENT_PATH);
                }
            }
            tokens.add(matcher.group(1) != null ? matcher.group(1) : Integer.valueOf(matcher.group(2)));
            consumed = matcher.end();
        }
        int fieldIndex = tokens.size() - 1;
        if (fieldIndex >= 0 && tokens.get(fieldIndex) instanceof Integer) fieldIndex--;
        if (fieldIndex < 0 || consumed != path.length() || !(tokens.get(fieldIndex) instanceof String)
                || !ATTACHMENT_FIELDS.contains(tokens.get(fieldIndex))) {
            throw new ServiceException(INVALID_ATTACHMENT_PATH);
        }

        Object current = payload;
        for (int i = 0; i < tokens.size() - 1; i++) {
            Object token = tokens.get(i);
            if (token instanceof String && current instanceof Map) {
                current = ((Map<String, Object>) current).get(token);
            } else if (token instanceof Integer && current instanceof List) {
                List<Object> list = (List<Object>) current;
                int index = (Integer) token;
                if (index < 0 || index >= list.size()) {
                    throw new ServiceException(INVALID_ATTACHMENT_PATH);
                }
                current = list.get(index);
            } else {
                throw new ServiceException(INVALID_ATTACHMENT_PATH);
            }
            if (current == null) {
                throw new ServiceException(INVALID_ATTACHMENT_PATH);
            }
        }
        Object last = tokens.get(tokens.size() - 1);
        if (last instanceof String && current instanceof Map) {
            ((Map<String, Object>) current).put((String) last, url);
        } else if (last instanceof Integer && current instanceof List) {
            List<Object> list = (List<Object>) current;
            int index = (Integer) last;
            if (index < 0 || index >= list.size()) throw new ServiceException(INVALID_ATTACHMENT_PATH);
            list.set(index, url);
        } else {
            throw new ServiceException(INVALID_ATTACHMENT_PATH);
        }
    }

    private Class<?> requestType(String moduleType) {
        if (SpeciesSubmissionService.supports(moduleType)) return SpeciesFieldsVO.class;
        switch (moduleType) {
            case "PLANT_SITE": return PlantMonitorSiteCreateReqVO.class;
            case "PLANT_QUADRAT": return PlantQuadratCreateReqVO.class;
            case "PLANT_MONITOR": return PlantMonitorRecordCreateReqVO.class;
            case "ANIMAL_BIRD": return monitorSaveReqVO.class;
            case "ANIMAL_MAMMAL": return MammalMonitorSaveReqVO.class;
            case "ANIMAL_FISH": return FishSurveyEventSaveReqVO.class;
            case "ANIMAL_AMPHIBIAN": return AmphibSurveyEventSaveReqVO.class;
            case "ANIMAL_REPTILE": return ReptileSurveyEventSaveReqVO.class;
            case "ANIMAL_NEST": return NestSaveReqVO.class;
            case "ANIMAL_NEST_RECORD": return NestRecordSaveReqVO.class;
            case "ANIMAL_EPIDEMIC_RECORD": return EpidemicRecordSaveReqVO.class;
            case "ENV_METEOROLOGY": return EnvMeteorologyRecordCreateReqVO.class;
            case "ENV_HYDROLOGY": return EnvHydrologyRecordCreateReqVO.class;
            case "ENV_WATER_QUALITY": return EnvWaterQualityRecordCreateReqVO.class;
            case "ENV_STATION": return EnvironmentalMonitoringStationSaveReqVO.class;
            default: throw new ServiceException(UNSUPPORTED_MODULE);
        }
    }

    private Long dispatch(String moduleType, String payload) {
        switch (moduleType) {
            case "PLANT_SITE":
                return plantMonitorSiteService.createSite(parseAndValidate(payload, PlantMonitorSiteCreateReqVO.class));
            case "PLANT_QUADRAT":
                return plantQuadratService.createQuadrat(parseAndValidate(payload, PlantQuadratCreateReqVO.class));
            case "PLANT_MONITOR":
                return plantMonitorRecordService.createMonitorRecord(parseAndValidate(payload, PlantMonitorRecordCreateReqVO.class));
            case "ANIMAL_BIRD":
                return birdMonitorService.createmonitor(parseAndValidate(payload, monitorSaveReqVO.class));
            case "ANIMAL_MAMMAL":
                return mammalMonitorService.createMammalMonitor(parseAndValidate(payload, MammalMonitorSaveReqVO.class));
            case "ANIMAL_FISH":
                return fishSurveyEventService.createSurveyEvent(parseAndValidate(payload, FishSurveyEventSaveReqVO.class));
            case "ANIMAL_AMPHIBIAN":
                return amphibSurveyEventService.createSurveyEvent(parseAndValidate(payload, AmphibSurveyEventSaveReqVO.class));
            case "ANIMAL_REPTILE":
                return reptileSurveyEventService.createSurveyEvent(parseAndValidate(payload, ReptileSurveyEventSaveReqVO.class));
            case "ANIMAL_NEST":
                return nestService.createNest(parseAndValidate(payload, NestSaveReqVO.class));
            case "ANIMAL_NEST_RECORD":
                return nestRecordService.createNestRecord(parseAndValidate(payload, NestRecordSaveReqVO.class));
            case "ANIMAL_EPIDEMIC_RECORD":
                return epidemicRecordService.createEpidemicRecord(parseAndValidate(payload, EpidemicRecordSaveReqVO.class));
            case "ENV_METEOROLOGY":
                return meteorologyRecordService.create(parseAndValidate(payload, EnvMeteorologyRecordCreateReqVO.class));
            case "ENV_HYDROLOGY":
                return hydrologyRecordService.create(parseAndValidate(payload, EnvHydrologyRecordCreateReqVO.class));
            case "ENV_WATER_QUALITY":
                return waterQualityRecordService.create(parseAndValidate(payload, EnvWaterQualityRecordCreateReqVO.class));
            case "ENV_STATION":
                return stationService.createEnvironmentalMonitoringStation(parseAndValidate(payload, EnvironmentalMonitoringStationSaveReqVO.class));
            default:
                throw new ServiceException(UNSUPPORTED_MODULE);
        }
    }

    private <T> T parseAndValidate(String payload, Class<T> type) {
        final T request;
        try {
            request = JsonUtils.parseObject(payload, type);
        } catch (Exception ex) {
            throw new ServiceException(INVALID_PAYLOAD.getCode(), "提交的业务数据不是有效 JSON");
        }
        if (request == null) {
            throw new ServiceException(INVALID_PAYLOAD);
        }
        Set<ConstraintViolation<T>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.iterator().next().getMessage();
            throw new ServiceException(INVALID_PAYLOAD.getCode(), "提交的业务数据校验失败：" + message);
        }
        // Apply the submission requirements here, without changing unrelated bird import workflows.
        if (request instanceof monitorSaveReqVO) {
            monitorSaveReqVO bird = (monitorSaveReqVO) request;
            if (StrUtil.isBlank(bird.getObserver())) {
                throw new ServiceException(INVALID_PAYLOAD.getCode(), "观测或记录者不能为空，请核对采集记录。");
            }
            if (StrUtil.isBlank(bird.getWeather())) {
                throw new ServiceException(INVALID_PAYLOAD.getCode(), "天气不能为空。历史资料无法确认时请注明未记录及原因。");
            }
        } else if (request instanceof EnvMeteorologyRecordCreateReqVO) {
            EnvMeteorologyRecordCreateReqVO record = (EnvMeteorologyRecordCreateReqVO) request;
            requireStation(record.getStationPkId(), record.getStationName(), "气象监测");
        } else if (request instanceof EnvHydrologyRecordCreateReqVO) {
            EnvHydrologyRecordCreateReqVO record = (EnvHydrologyRecordCreateReqVO) request;
            requireStation(record.getStationPkId(), record.getStationName(), "水文监测");
        } else if (request instanceof EnvWaterQualityRecordCreateReqVO) {
            EnvWaterQualityRecordCreateReqVO record = (EnvWaterQualityRecordCreateReqVO) request;
            requireStation(record.getStationPkId(), record.getStationName(), "水质监测");
        }
        return request;
    }

    private void requireStation(Long stationId, String name, String type) {
        QueryWrapper<EnvironmentalMonitoringStationDO> query = new QueryWrapper<EnvironmentalMonitoringStationDO>()
                .eq("tenant_id", TenantContextHolder.getRequiredTenantId()).eq("station_type", type);
        if (stationId != null) {
            query.eq("id", stationId);
        } else {
            // Match the station normalization used by the three environmental record services.
            String normalized = name == null ? "" : name.replace('\u00A0', ' ').replace('\u2007', ' ')
                    .replace('\u2009', ' ').replace('\u3000', ' ').trim();
            if (normalized.isEmpty()) {
                throw new ServiceException(INVALID_PAYLOAD.getCode(), "缺少" + type + "站点，请核对采集记录。");
            }
            query.eq("name", normalized);
        }
        long matches = stationMapper.selectCount(query);
        if (matches != 1) {
            String reason = matches == 0 ? "未找到可用的" + type + "站点，请核对站点名称、类型和访问权限。"
                    : "有多个同名的" + type + "站点，请先在站点管理中核对重名记录。";
            throw new ServiceException(INVALID_PAYLOAD.getCode(), reason);
        }
    }

    private String userName(Long userId) {
        if (userId == null) return "未知用户";
        AdminUserRespDTO user = adminUserApi.getUser(userId);
        return user == null || StrUtil.isBlank(user.getNickname()) ? String.valueOf(userId) : user.getNickname();
    }

    private String buildSubmissionNo() {
        return "APP" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + IdUtil.fastSimpleUUID().substring(0, 6).toUpperCase();
    }

    @SuppressWarnings("unchecked")
    private AppDataSubmissionRespVO toResp(AppDataSubmissionDO data) {
        AppDataSubmissionRespVO resp = new AppDataSubmissionRespVO();
        resp.setEditVersion(SubmissionEditor.revision(data));
        resp.setPayloadVersion(DigestUtil.sha256Hex(data.getPayload()));
        resp.setId(data.getId());
        resp.setSubmissionNo(data.getSubmissionNo());
        resp.setModuleType(data.getModuleType());
        resp.setBizTitle(data.getBizTitle());
        resp.setBizSummary(data.getBizSummary());
        resp.setPayload(JsonUtils.parseObject(data.getPayload(), Map.class));
        resp.setStatus(data.getStatus());
        resp.setSubmitterId(data.getSubmitterId());
        resp.setSubmitterName(data.getSubmitterName());
        resp.setSubmitTime(data.getSubmitTime());
        resp.setReviewerId(data.getReviewerId());
        resp.setReviewerName(data.getReviewerName());
        resp.setReviewTime(data.getReviewTime());
        resp.setReviewComment(data.getReviewComment());
        resp.setBizId(data.getBizId());
        resp.setCreateTime(data.getCreateTime());
        return resp;
    }
}
