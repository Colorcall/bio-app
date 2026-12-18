package cn.iocoder.yudao.server.appsubmission.service;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.env.dal.mysql.station.EnvironmentalMonitoringStationMapper;
import cn.iocoder.yudao.module.plant.controller.admin.site.vo.PlantMonitorSiteCreateReqVO;
import cn.iocoder.yudao.module.plant.service.site.PlantMonitorSiteService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionEditReqVO;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionCreateReqVO;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionReviewReqVO;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionAttachmentReqVO;
import cn.iocoder.yudao.server.appsubmission.dal.AppDataSubmissionDO;
import cn.iocoder.yudao.server.appsubmission.dal.AppDataSubmissionMapper;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.mockito.ArgumentCaptor;

import javax.validation.Validation;
import javax.validation.Validator;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppDataSubmissionServiceImplTest {

    @org.junit.jupiter.api.BeforeEach
    void useProductionDateDeserializer() {
        var json = new com.fasterxml.jackson.databind.ObjectMapper();
        json.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        json.configure(com.fasterxml.jackson.databind.SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        var time = new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule();
        time.addDeserializer(LocalDateTime.class, cn.iocoder.yudao.framework.common.util.json.databind.TimestampLocalDateTimeDeserializer.INSTANCE);
        json.registerModule(time);
        cn.iocoder.yudao.framework.common.util.json.JsonUtils.init(json);
    }

    @org.junit.jupiter.api.AfterEach
    void clearTenant() {
        cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder.clear();
    }

    @Test
    void missingBirdWeatherBlocksPreviewWithoutChangingPendingStatus() throws Exception {
        Fixture f = fixture();
        var row = submission("ANIMAL_BIRD", "{\"eventDate\":\"2026-12-17\",\"observer\":\"测试观察员\"}");
        row.setStatus(0);
        when(f.mapper.selectById(1L)).thenReturn(row);
        var blocked = f.service.checkReview(1L);
        assertEquals(false, blocked.isCanApprove());
        assertTrue(blocked.getMessage().contains("天气"));
        assertEquals(0, row.getStatus());
        row.setPayload("{\"eventDate\":\"2026-12-17\",\"observer\":\"测试观察员\",\"weather\":\"晴\"}");
        assertTrue(f.service.checkReview(1L).isCanApprove());
        verify(f.mapper, never()).claimForReview(any());
        verify(f.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void birdApprovalCannotBypassMissingWeatherOrObserver() throws Exception {
        Fixture f = fixture();
        var row = submission("ANIMAL_BIRD", "{\"eventDate\":\"2026-12-17\",\"observer\":\"测试观察员\",\"weather\":\"  \"}");
        row.setStatus(0);
        when(f.mapper.selectById(1L)).thenReturn(row);
        when(f.mapper.claimForReview(1L)).thenReturn(1);
        var error = assertThrows(ServiceException.class, () -> f.service.review(reviewRequest(true, null), 7102L));
        assertTrue(error.getMessage().contains("天气"));
        row.setPayload("{\"eventDate\":\"2026-12-17\",\"weather\":\"晴\"}");
        var blocked = f.service.checkReview(1L);
        assertEquals(false, blocked.isCanApprove());
        assertTrue(blocked.getMessage().contains("记录者"));
        assertThrows(ServiceException.class, () -> f.service.review(reviewRequest(true, null), 7102L));
        verify(f.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void stationMustResolveExactlyOnceAndIsCheckedAgainAtApproval() throws Exception {
        Fixture f = fixture();
        var stations = mock(EnvironmentalMonitoringStationMapper.class);
        setField(f.service, "stationMapper", stations);
        TenantContextHolder.setTenantId(71L);
        var row = submission("ENV_METEOROLOGY",
                "{\"recordDate\":\"2026-12-17 12:00:00\",\"stationName\":\" 模拟站 \"}");
        row.setStatus(0);
        when(f.mapper.selectById(1L)).thenReturn(row);
        when(stations.selectCount(any())).thenReturn(0L, 2L, 1L, 0L);
        var missing = f.service.checkReview(1L);
        assertEquals(false, missing.isCanApprove());
        assertTrue(missing.getMessage().contains("未找到"));
        var ambiguous = f.service.checkReview(1L);
        assertEquals(false, ambiguous.isCanApprove());
        assertTrue(ambiguous.getMessage().contains("同名"));
        assertTrue(f.service.checkReview(1L).isCanApprove());
        verify(f.mapper, never()).claimForReview(any());
        when(f.mapper.claimForReview(1L)).thenReturn(1);
        var approval = new AppDataSubmissionReviewReqVO();
        approval.setId(1L);
        approval.setApproved(true);
        var error = assertThrows(ServiceException.class, () -> f.service.review(approval, 7102L));
        assertEquals(1_009_001_005, error.getCode());
        verify(stations, times(4)).selectCount(any());
        verify(f.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void mammalReviewReportsExistingRecordAndDifferencesWithoutWriting() throws Exception {
        Fixture f = fixture();
        var businessMapper = mock(cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalMonitorMapper.class);
        setField(f.service, "mammalMonitorMapper", businessMapper);
        cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder.setTenantId(1L);
        AppDataSubmissionDO data = submission("ANIMAL_MAMMAL", mammalPayload()); data.setStatus(0);
        when(f.mapper.selectById(1L)).thenReturn(data);
        var existing = new cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalMonitorDO();
        existing.setId(5L); existing.setRecordCode("1"); existing.setSurveyType("样线调查");
        existing.setSurveyDate(LocalDateTime.of(2026, 11, 3, 0, 0)); existing.setHabitat("原生境");
        when(businessMapper.selectByCompositeKeyIncludeDeleted(any(), any(), any(), any(), any(), any(), any())).thenReturn(existing);
        var check = f.service.checkReview(1L);
        assertEquals(false, check.isCanApprove()); assertEquals(5L, check.getConflictId());
        assertTrue(check.getMessage().contains("#5"));
        assertTrue(check.getFields().stream().anyMatch(field -> field.getLabel().equals("生境") && field.isDifferent()));
        verify(f.mapper, never()).claimForReview(any()); verify(f.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void conflictingApprovalRemainsAnExplicitBusinessError() throws Exception {
        Fixture f = fixture();
        var businessMapper = mock(cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalMonitorMapper.class);
        var businessService = mock(cn.iocoder.yudao.module.animal.service.mammalmonitor.MammalMonitorService.class);
        setField(f.service, "mammalMonitorMapper", businessMapper); setField(f.service, "mammalMonitorService", businessService);
        cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder.setTenantId(1L);
        when(f.mapper.claimForReview(1L)).thenReturn(1);
        when(f.mapper.selectById(1L)).thenReturn(submission("ANIMAL_MAMMAL", mammalPayload()));
        var existing = new cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalMonitorDO(); existing.setId(5L);
        when(businessMapper.selectByCompositeKeyIncludeDeleted(any(), any(), any(), any(), any(), any(), any())).thenReturn(existing);
        ServiceException ex = assertThrows(ServiceException.class, () -> f.service.review(reviewRequest(true, null), 9L));
        assertEquals(1_009_001_007, ex.getCode());
        verify(businessService, never()).createMammalMonitor(any()); verify(f.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void concurrentDatabaseDuplicateIsNotReportedAsServerError() throws Exception {
        Fixture f = fixture();
        var businessMapper = mock(cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalMonitorMapper.class);
        var businessService = mock(cn.iocoder.yudao.module.animal.service.mammalmonitor.MammalMonitorService.class);
        setField(f.service, "mammalMonitorMapper", businessMapper); setField(f.service, "mammalMonitorService", businessService);
        cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder.setTenantId(1L);
        when(f.mapper.claimForReview(1L)).thenReturn(1);
        when(f.mapper.selectById(1L)).thenReturn(submission("ANIMAL_MAMMAL", mammalPayload()));
        when(businessService.createMammalMonitor(any())).thenThrow(new org.springframework.dao.DuplicateKeyException("concurrent insert"));
        ServiceException ex = assertThrows(ServiceException.class, () -> f.service.review(reviewRequest(true, null), 9L));
        assertEquals(1_009_001_007, ex.getCode()); verify(f.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void identityCorrectionPreservesAttachmentsChildrenAndHistory() throws Exception {
        Fixture f = fixture();
        var businessMapper = mock(cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalMonitorMapper.class);
        setField(f.service, "mammalMonitorMapper", businessMapper);
        cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder.setTenantId(1L);
        AppDataSubmissionDO data = submission("ANIMAL_MAMMAL", mammalPayload()); data.setStatus(0);
        when(f.mapper.selectById(1L)).thenReturn(data);
        when(f.mapper.updatePendingPayload(any(), any(), any(), any())).thenReturn(1);
        var req = identityRequest(data.getPayload());
        f.service.correctIdentity(req, 9L);
        ArgumentCaptor<String> updated = ArgumentCaptor.forClass(String.class);
        verify(f.mapper).updatePendingPayload(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(data.getPayload()), updated.capture(), org.mockito.ArgumentMatchers.eq(9L));
        var result = cn.iocoder.yudao.framework.common.util.json.JsonUtils.parseObject(updated.getValue(), java.util.Map.class);
        assertEquals("CORRECTED-001", result.get("recordCode")); assertEquals("original-photo.png", result.get("attachmentUrls"));
        assertEquals(1, ((java.util.List<?>) result.get("monitorRecordSpeciess")).size());
        assertEquals(1, ((java.util.List<?>) result.get("identityCorrections")).size());
        assertTrue(updated.getValue().contains("核对原始纸质记录后修正编号"));
        assertEquals(0, data.getStatus());
    }

    @Test
    void staleCorrectionCannotOverwriteNewerSubmissionChanges() throws Exception {
        Fixture f = fixture();
        AppDataSubmissionDO data = submission("ANIMAL_MAMMAL", mammalPayload()); data.setStatus(0);
        when(f.mapper.selectById(1L)).thenReturn(data);
        var req = identityRequest("old payload");
        ServiceException ex = assertThrows(ServiceException.class, () -> f.service.correctIdentity(req, 9L));
        assertEquals(1_009_001_008, ex.getCode()); verify(f.mapper, never()).updatePendingPayload(any(), any(), any(), any());
    }

    private static String mammalPayload() {
        return "{\"recordCode\":\"1\",\"surveyType\":\"样线调查\",\"surveyDate\":\"2026-11-03 00:00:00\",\"noteTaker\":\"2\",\"surveyLocation\":\"3\",\"sampleLinenumber\":\"4\",\"habitat\":\"新生境\",\"attachmentUrls\":\"original-photo.png\",\"monitorRecordSpeciess\":[{\"speciesName\":\"测试物种\",\"individualCount\":0}]}";
    }

    private static cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionIdentityReqVO identityRequest(String originalPayload) {
        var req = new cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionIdentityReqVO();
        req.setId(1L); req.setRecordCode("CORRECTED-001"); req.setSurveyDate(LocalDateTime.of(2026, 11, 3, 0, 0));
        req.setNoteTaker("2"); req.setSurveyLocation("3"); req.setSampleLinenumber("4");
        req.setReason("核对原始纸质记录后修正编号"); req.setPayloadVersion(cn.hutool.crypto.digest.DigestUtil.sha256Hex(originalPayload));
        return req;
    }

    @Test
    void createStoresNormalizedPendingSubmission() throws Exception {
        Fixture fixture = fixture();
        when(fixture.mapper.insert(any(AppDataSubmissionDO.class))).thenAnswer(invocation -> {
            AppDataSubmissionDO data = invocation.getArgument(0);
            data.setId(101L);
            return 1;
        });

        AppDataSubmissionCreateReqVO reqVO = new AppDataSubmissionCreateReqVO();
        reqVO.setModuleType(" plant_site ");
        reqVO.setBizTitle("植物样地 · 测试样地");
        reqVO.setBizSummary("SITE-001");
        reqVO.setPayload(Map.of("name", "测试样地", "code", "SITE-001"));

        Long id = fixture.service.create(reqVO, 7L);

        assertEquals(101L, id);
        ArgumentCaptor<AppDataSubmissionDO> captor = ArgumentCaptor.forClass(AppDataSubmissionDO.class);
        verify(fixture.mapper).insert(captor.capture());
        AppDataSubmissionDO stored = captor.getValue();
        assertEquals("PLANT_SITE", stored.getModuleType());
        assertEquals(0, stored.getStatus());
        assertEquals(7L, stored.getSubmitterId());
        assertEquals("调查员", stored.getSubmitterName());
        assertTrue(stored.getPayload().contains("SITE-001"));
        assertNotNull(stored.getSubmissionNo());
        assertNotNull(stored.getSubmitTime());
    }

    @Test
    void createRejectsUnsupportedModule() throws Exception {
        Fixture fixture = fixture();
        AppDataSubmissionCreateReqVO reqVO = new AppDataSubmissionCreateReqVO();
        reqVO.setModuleType("ANIMAL_TRACE");
        reqVO.setBizTitle("动物痕迹");
        reqVO.setPayload(Map.of("name", "不支持"));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> fixture.service.create(reqVO, 7L));

        assertEquals(1_009_001_003, ex.getCode());
        verify(fixture.mapper, never()).insert(any(AppDataSubmissionDO.class));
    }

    @Test
    void reviewRequiresReasonWhenRejected() throws Exception {
        Fixture fixture = fixture();
        AppDataSubmissionReviewReqVO reqVO = reviewRequest(false, "  ");

        ServiceException ex = assertThrows(ServiceException.class,
                () -> fixture.service.review(reqVO, 9L));

        assertEquals(1_009_001_004, ex.getCode());
        verify(fixture.mapper, never()).claimForReview(1L);
    }

    @Test
    void reviewRejectsDuplicateClaim() throws Exception {
        Fixture fixture = fixture();
        when(fixture.mapper.claimForReview(1L)).thenReturn(0);
        when(fixture.mapper.selectById(1L)).thenReturn(submission("PLANT_SITE", "{}"));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> fixture.service.review(reviewRequest(true, null), 9L));

        assertEquals(1_009_001_002, ex.getCode());
        verify(fixture.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void reviewApprovalDispatchesAndStoresBusinessId() throws Exception {
        Fixture fixture = fixture();
        PlantMonitorSiteService siteService = mock(PlantMonitorSiteService.class);
        setField(fixture.service, "plantMonitorSiteService", siteService);
        when(siteService.createSite(any(PlantMonitorSiteCreateReqVO.class))).thenReturn(88L);
        when(fixture.mapper.claimForReview(1L)).thenReturn(1);
        when(fixture.mapper.selectById(1L)).thenReturn(submission(
                "PLANT_SITE", "{\"name\":\"测试样地\",\"code\":\"SITE-001\"}"));

        fixture.service.review(reviewRequest(true, "数据完整"), 9L);

        verify(siteService).createSite(any(PlantMonitorSiteCreateReqVO.class));
        ArgumentCaptor<AppDataSubmissionDO> captor = ArgumentCaptor.forClass(AppDataSubmissionDO.class);
        verify(fixture.mapper).updateById(captor.capture());
        AppDataSubmissionDO reviewed = captor.getValue();
        assertEquals(1, reviewed.getStatus());
        assertEquals(88L, reviewed.getBizId());
        assertEquals(9L, reviewed.getReviewerId());
        assertEquals("调查员", reviewed.getReviewerName());
        assertEquals("数据完整", reviewed.getReviewComment());
        assertNotNull(reviewed.getReviewTime());
    }

    @Test
    void reviewApprovalRejectsInvalidBusinessPayload() throws Exception {
        Fixture fixture = fixture();
        PlantMonitorSiteService siteService = mock(PlantMonitorSiteService.class);
        setField(fixture.service, "plantMonitorSiteService", siteService);
        when(fixture.mapper.claimForReview(1L)).thenReturn(1);
        when(fixture.mapper.selectById(1L)).thenReturn(submission("PLANT_SITE", "{}"));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> fixture.service.review(reviewRequest(true, null), 9L));

        assertEquals(1_009_001_005, ex.getCode());
        assertTrue(ex.getMessage().contains("名称不能为空") || ex.getMessage().contains("编码不能为空"));
        verify(siteService, never()).createSite(any(PlantMonitorSiteCreateReqVO.class));
        verify(fixture.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void reviewRejectionDoesNotWriteBusinessTable() throws Exception {
        Fixture fixture = fixture();
        PlantMonitorSiteService siteService = mock(PlantMonitorSiteService.class);
        setField(fixture.service, "plantMonitorSiteService", siteService);
        when(fixture.mapper.claimForReview(1L)).thenReturn(1);
        when(fixture.mapper.selectById(1L)).thenReturn(submission("PLANT_SITE", "{}"));

        fixture.service.review(reviewRequest(false, "坐标缺失"), 9L);

        verify(siteService, never()).createSite(any(PlantMonitorSiteCreateReqVO.class));
        ArgumentCaptor<AppDataSubmissionDO> captor = ArgumentCaptor.forClass(AppDataSubmissionDO.class);
        verify(fixture.mapper).updateById(captor.capture());
        assertEquals(2, captor.getValue().getStatus());
        assertEquals("坐标缺失", captor.getValue().getReviewComment());
    }

    @Test
    void attachmentChangeCannotOverwriteCompletedReview() throws Exception {
        Fixture fixture = fixture();
        AppDataSubmissionDO data = submission("PLANT_SITE", "{\"attachmentUrls\":\"blob:old\"}");
        data.setStatus(0);
        when(fixture.mapper.selectById(1L)).thenReturn(data);
        AppDataSubmissionAttachmentReqVO request = attachmentRequest("attachmentUrls");
        when(fixture.mapper.updatePendingPayload(1L, data.getPayload(),
                "{\"attachmentUrls\":\"https://example.com/photo.jpg\"}")).thenReturn(0);

        assertThrows(ServiceException.class, () -> fixture.service.replaceAttachment(request));
        verify(fixture.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void attachmentChangeRejectsBusinessField() throws Exception {
        Fixture fixture = fixture();
        AppDataSubmissionDO data = submission("PLANT_SITE", "{\"name\":\"Site\"}");
        data.setStatus(0);
        when(fixture.mapper.selectById(1L)).thenReturn(data);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> fixture.service.replaceAttachment(attachmentRequest("name")));
        assertEquals(1_009_001_006, ex.getCode());
        verify(fixture.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    @Test
    void attachmentChangeSupportsNestedPhotoArrays() throws Exception {
        Fixture fixture = fixture();
        String payload = "{\"surveyDetails\":[{\"remarkMedia\":[\"blob:old\",\"https://example.com/keep.jpg\"]}]}";
        AppDataSubmissionDO data = submission("ANIMAL_BIRD", payload);
        data.setStatus(0);
        when(fixture.mapper.selectById(1L)).thenReturn(data);
        when(fixture.mapper.updatePendingPayload(any(), any(), any())).thenReturn(1);

        fixture.service.replaceAttachment(attachmentRequest("surveyDetails[0].remarkMedia[0]"));

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(fixture.mapper).updatePendingPayload(org.mockito.ArgumentMatchers.eq(1L),
                org.mockito.ArgumentMatchers.eq(payload), captor.capture());
        com.fasterxml.jackson.databind.JsonNode photos = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(captor.getValue()).get("surveyDetails").get(0).get("remarkMedia");
        assertEquals("https://example.com/photo.jpg", photos.get(0).asText());
        assertEquals("https://example.com/keep.jpg", photos.get(1).asText());
        verify(fixture.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    private static AppDataSubmissionAttachmentReqVO attachmentRequest(String path) {
        AppDataSubmissionAttachmentReqVO request = new AppDataSubmissionAttachmentReqVO();
        request.setId(1L);
        request.setPath(path);
        request.setUrl("https://example.com/photo.jpg");
        return request;
    }

    private static AppDataSubmissionDO pendingEdit() {
        TenantContextHolder.setTenantId(1L);
        var row = submission("ANIMAL_BIRD", "{\"observer\":\"甲\",\"weather\":\"晴\",\"eventDate\":\"2026-12-17\","
                + "\"attachmentUrls\":\"/photo.jpg\",\"surveyDetails\":[{\"sampleCode\":\"A\",\"countAdult\":3}],"
                + "\"fieldLocationProof\":{\"source\":\"gps\"}}");
        row.setTenantId(1L);
        row.setStatus(0);
        row.setBizTitle("鸟类");
        row.setClientRequestHash("initial-receipt");
        return row;
    }

    private static AppDataSubmissionEditReqVO edits(AppDataSubmissionDO row, String... values) {
        var req = new AppDataSubmissionEditReqVO();
        req.setId(row.getId());
        req.setEditVersion(SubmissionEditor.revision(row));
        var fields = new java.util.ArrayList<AppDataSubmissionEditReqVO.Change>();
        for (int i = 0; i < values.length; i += 2) {
            var change = new AppDataSubmissionEditReqVO.Change();
            change.setPath(values[i]);
            change.setValue(values[i + 1]);
            fields.add(change);
        }
        req.setChanges(fields);
        return req;
    }

    @Test
    void editPendingSavesOnlyChangedValuesAndLogsAuthenticatedReviewer() throws Exception {
        Fixture f = fixture();
        var row = pendingEdit();
        when(f.mapper.lockForEdit(1L, 1L)).thenReturn(row);
        when(f.mapper.updatePendingDetails(row, 7L)).thenReturn(1);
        when(f.mapper.appendEdit(eq(1L),eq(1L),eq(7L),anyString(),any(),anyString())).thenReturn(1);
        var request = edits(row, "bizTitle", "更正", "weather", "小雨",
                "surveyDetails[0].countAdult", "6", "surveyDetails[0].scientificName", "测试鸟种");
        f.service.edit(request, 7L);
        assertEquals(0, row.getStatus());
        assertEquals("initial-receipt", row.getClientRequestHash());
        assertEquals("更正", row.getBizTitle());
        assertTrue(row.getPayload().contains("\"countAdult\":6"));
        assertTrue(row.getPayload().contains("测试鸟种"));
        assertTrue(row.getPayload().contains("/photo.jpg"));
        assertTrue(row.getPayload().contains("fieldLocationProof"));
        assertTrue(!request.getEditVersion().equals(SubmissionEditor.revision(row)));
        verify(f.mapper).appendEdit(eq(1L),eq(1L),eq(7L),eq("调查员"),isNull(),contains("\"before\":3"));
        verify(f.mapper, never()).claimForReview(any());
    }

    @Test
    void editRejectsOtherTenantAndCompletedAndOutdatedRows() throws Exception {
        Fixture f = fixture();
        var row = pendingEdit();
        when(f.mapper.lockForEdit(1L, 1L)).thenReturn(row);
        var request = edits(row, "observer", "乙");
        row.setTenantId(2L);
        assertThrows(ServiceException.class, () -> f.service.edit(request, 7L));
        row.setTenantId(1L);
        for (int status : new int[]{1,2,3}) {
            row.setStatus(status);
            assertThrows(ServiceException.class, () -> f.service.edit(request, 7L));
        }
        row.setStatus(0);
        row.setBizSummary("其他人已修改");
        assertThrows(ServiceException.class, () -> f.service.edit(request, 7L));
        verify(f.mapper, never()).updatePendingDetails(any(),any());
    }

    @Test
    void editBlocksSystemFieldsAttachmentPathsAndBadNumbers() throws Exception {
        Fixture f = fixture();
        for (String[] pair : new String[][]{
                {"tenantId","99"}, {"id","99"}, {"submitterId","99"}, {"attachmentUrls","other"},
                {"surveyDetails[0].id","1"}, {"surveyDetails[0].countAdult","-1"}, {"surveyDetails[5].countAdult","2"},
                {"observer","  "}, {"eventDate","2026-02-31"}, {"longitude","180.5"}, {"weather","晴"}
        }) {
            var row = pendingEdit();
            when(f.mapper.lockForEdit(1L, 1L)).thenReturn(row);
            assertThrows(ServiceException.class, () -> f.service.edit(edits(row, pair), 7L), pair[0]);
        }
        verify(f.mapper, never()).updatePendingDetails(any(),any());
    }

    @Test
    void staleReviewCannotApproveChangedTitleOrDetails() throws Exception {
        Fixture f = fixture();
        var row = pendingEdit();
        var request = reviewRequest(true, null);
        request.setEditVersion(SubmissionEditor.revision(row));
        row.setBizTitle("审核前被修改");
        when(f.mapper.claimForReview(1L)).thenReturn(1);
        when(f.mapper.selectById(1L)).thenReturn(row);
        assertThrows(ServiceException.class, () -> f.service.review(request, 7L));
        verify(f.mapper, never()).updateById(any(AppDataSubmissionDO.class));
    }

    private static Fixture fixture() throws Exception {
        AppDataSubmissionServiceImpl service = new AppDataSubmissionServiceImpl();
        AppDataSubmissionMapper mapper = mock(AppDataSubmissionMapper.class);
        AdminUserApi adminUserApi = mock(AdminUserApi.class);
        AdminUserRespDTO user = new AdminUserRespDTO();
        user.setNickname("调查员");
        when(adminUserApi.getUser(any())).thenReturn(user);
        setField(service, "mapper", mapper);
        when(mapper.updateById(any(AppDataSubmissionDO.class))).thenReturn(1);
        setField(service, "adminUserApi", adminUserApi);
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        setField(service, "validator", validator);
        return new Fixture(service, mapper);
    }

    private static AppDataSubmissionReviewReqVO reviewRequest(boolean approved, String comment) {
        AppDataSubmissionReviewReqVO reqVO = new AppDataSubmissionReviewReqVO();
        reqVO.setId(1L);
        reqVO.setApproved(approved);
        reqVO.setComment(comment);
        return reqVO;
    }

    private static AppDataSubmissionDO submission(String moduleType, String payload) {
        AppDataSubmissionDO data = new AppDataSubmissionDO();
        data.setId(1L);
        data.setModuleType(moduleType);
        data.setPayload(payload);
        data.setStatus(3);
        data.setSubmitTime(LocalDateTime.now());
        return data;
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private AppDataSubmissionCreateReqVO weather(String station) {
        AppDataSubmissionCreateReqVO request = new AppDataSubmissionCreateReqVO();
        request.setModuleType("ENV_METEOROLOGY");
        request.setBizTitle("气象监测");
        request.setBizSummary(station);
        request.setClientRecordId("TEST-ACK-02");
        request.setPayload(Map.of("stationName", station, "recordDate", "2026-12-17 00:00:00"));
        return request;
    }

    private AppDataSubmissionDO firstSubmission(Fixture f) {
        TenantContextHolder.setTenantId(72L);
        when(f.mapper.insert(any(AppDataSubmissionDO.class))).thenAnswer(call -> {
            AppDataSubmissionDO row = call.getArgument(0);
            row.setId(91002L);
            return 1;
        });
        assertEquals(91002L, f.service.create(weather("STATION"), 7101L));
        ArgumentCaptor<AppDataSubmissionDO> saved = ArgumentCaptor.forClass(AppDataSubmissionDO.class);
        verify(f.mapper).insert(saved.capture());
        assertNotNull(saved.getValue().getClientRequestHash());
        return saved.getValue();
    }

    @Test
    void lostResponseReturnsSameReceiptWithoutCreatingAgain() throws Exception {
        Fixture f = fixture();
        AppDataSubmissionDO prior = firstSubmission(f);
        when(f.mapper.selectByClientRecordId(72L, 7101L, "TEST-ACK-02")).thenReturn(prior);
        assertEquals(91002L, f.service.create(weather("STATION"), 7101L));
        assertEquals(91002L, f.service.receipt(weather("STATION"), 7101L));
        verify(f.mapper, times(1)).insert(any(AppDataSubmissionDO.class));
    }

    @Test
    void sameIdDoesNotApproveDifferentContent() throws Exception {
        Fixture f = fixture();
        AppDataSubmissionDO prior = firstSubmission(f);
        when(f.mapper.selectByClientRecordId(72L, 7101L, "TEST-ACK-02")).thenReturn(prior);
        assertThrows(ServiceException.class, () -> f.service.create(weather("CHANGED"), 7101L));
        AppDataSubmissionCreateReqVO changed = weather("STATION");
        changed.setBizTitle("变更标题");
        assertThrows(ServiceException.class, () -> f.service.receipt(changed, 7101L));
        changed.setBizTitle("气象监测");
        changed.setPayload(Map.of("stationName", "CHANGED"));
        assertThrows(ServiceException.class, () -> f.service.receipt(changed, 7101L));
        verify(f.mapper, times(1)).insert(any(AppDataSubmissionDO.class));
    }

    @Test
    void duplicateInsertReReadsWinningReceipt() throws Exception {
        AppDataSubmissionDO prior = firstSubmission(fixture());
        Fixture f = fixture();
        when(f.mapper.selectByClientRecordId(72L, 7101L, "TEST-ACK-02")).thenReturn(null, prior);
        when(f.mapper.insert(any(AppDataSubmissionDO.class))).thenThrow(new DuplicateKeyException("duplicate"));
        assertEquals(91002L, f.service.create(weather("STATION"), 7101L));
        verify(f.mapper, times(2)).selectByClientRecordId(72L, 7101L, "TEST-ACK-02");
    }

    @Test
    void receiptChecksOriginalHashAfterReviewAndIgnoresMapOrder() throws Exception {
        AppDataSubmissionDO prior = firstSubmission(fixture());
        prior.setPayload("{}");
        Fixture f = fixture();
        when(f.mapper.selectByClientRecordId(72L, 7101L, "TEST-ACK-02")).thenReturn(prior);
        AppDataSubmissionCreateReqVO same = weather("STATION");
        Map<String, Object> reordered = new java.util.LinkedHashMap<>();
        reordered.put("stationName", "STATION");
        reordered.put("recordDate", "2026-12-17 00:00:00");
        same.setPayload(reordered);
        assertEquals(91002L, f.service.receipt(same, 7101L));
        verify(f.mapper, never()).insert(any(AppDataSubmissionDO.class));
    }

    @Test
    void missingReceiptIsReadOnlyAndScopedToTenantAndSubmitter() throws Exception {
        AppDataSubmissionDO prior = firstSubmission(fixture());
        Fixture f = fixture();
        when(f.mapper.selectByClientRecordId(72L, 7101L, "TEST-ACK-02")).thenReturn(prior);
        assertEquals(0L, f.service.receipt(weather("STATION"), 7202L));
        TenantContextHolder.setTenantId(71L);
        assertEquals(0L, f.service.receipt(weather("STATION"), 7101L));
        verify(f.mapper).selectByClientRecordId(72L, 7202L, "TEST-ACK-02");
        verify(f.mapper).selectByClientRecordId(71L, 7101L, "TEST-ACK-02");
        verify(f.mapper, never()).insert(any(AppDataSubmissionDO.class));
    }

    @Test
    void retryDoesNotAcknowledgeOrReplaceAnUnverifiableRecord() throws Exception {
        AppDataSubmissionDO prior = firstSubmission(fixture());
        Fixture f = fixture();
        var req = weather("STATION");
        assertThrows(ServiceException.class, () -> f.service.create(req, null));
        when(f.mapper.selectByClientRecordId(72L, 7101L, "TEST-ACK-02")).thenReturn(prior);
        prior.setId(0L);
        assertThrows(ServiceException.class, () -> f.service.create(req, 7101L));
        assertThrows(ServiceException.class, () -> f.service.receipt(req, 7101L));
        prior.setId(91002L);
        prior.setClientRequestHash(null);
        assertEquals(1_009_001_010, assertThrows(ServiceException.class, () -> f.service.create(req, 7101L)).getCode());
        verify(f.mapper, never()).insert(any(AppDataSubmissionDO.class));
    }

    @Test
    void receiptRefusesInvalidIdentifiersAndUnverifiableSnapshots() throws Exception {
        AppDataSubmissionDO prior = firstSubmission(fixture());
        Fixture f = fixture();
        AppDataSubmissionCreateReqVO request = weather("STATION");
        request.setClientRecordId(null);
        assertThrows(ServiceException.class, () -> f.service.receipt(request, 7101L));
        assertThrows(ServiceException.class, () -> f.service.receipt(weather("STATION"), null));
        when(f.mapper.selectByClientRecordId(72L, 7101L, "TEST-ACK-02")).thenReturn(prior);
        prior.setClientRequestHash(null);
        assertThrows(ServiceException.class, () -> f.service.receipt(weather("STATION"), 7101L));
        verify(f.mapper, never()).insert(any(AppDataSubmissionDO.class));
    }

    private record Fixture(AppDataSubmissionServiceImpl service, AppDataSubmissionMapper mapper) {
    }
}
