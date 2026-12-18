package cn.iocoder.yudao.server.appsubmission.service;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionEditReqVO;
import cn.iocoder.yudao.server.appsubmission.controller.vo.SpeciesFieldsVO;
import cn.iocoder.yudao.server.appsubmission.dal.AppDataSubmissionDO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import javax.validation.Validation;
import java.lang.reflect.Field;
import java.util.*;

import static cn.iocoder.yudao.server.appsubmission.service.SpeciesCatalog.Kind.*;
import static org.junit.jupiter.api.Assertions.*;

class SpeciesSubmissionServiceTest {
    private final SpeciesSubmissionService service = new SpeciesSubmissionService();
    private final FixtureCatalog catalog = new FixtureCatalog();
    private final SpeciesPhotos photos = new SpeciesPhotos() {
        @Override
        String resolve(SpeciesCatalog.Kind kind, long owner, String reference) {
            assertEquals(11L, owner);
            assertEquals(ANIMAL, kind);
            assertTrue("upload".equals(reference) || addedImage.equals(reference));
            return addedImage;
        }
    };
    private final String version = "snapshot-v1";
    private final String originalImage = "https://example.invalid/original.jpg";
    private final String addedImage = "https://example.invalid/new.jpg";

    private class FixtureCatalog extends SpeciesCatalog {
        boolean locked, deny, stale;
        Kind readKind, writtenKind;
        Long writtenId;
        Map<String, Object> written;

        @Override Kind requireRead(Kind kind) {
            if (deny) throw new AccessDeniedException("denied");
            return readKind = kind;
        }

        @Override String taxonomy(Kind kind, long id, boolean lock) {
            assertEquals(kind == ANIMAL ? 1 : 2, id);
            return kind == ANIMAL ? "鸟纲 › 啄木鸟属" : "禾本科 › 芦苇属";
        }

        @Override Map<String, Object> snapshot(Kind kind, long id, boolean lock) {
            assertEquals(ANIMAL, kind);
            assertEquals(8L, id);
            if (stale && lock) return Map.of("baseVersion", "new");
            return Map.of("speciesId", 8L, "genusId", 1L, "baseVersion", version, "chineseName", "测试鸟",
                    "speciesNameLatin", "Testus bird", "appearanceImageUrl", originalImage, "notes", "原记录");
        }

        @Override void ensureUnique(Kind kind, long id, String name, String latin, boolean lock) {
            assertFalse(name.isBlank());
            assertFalse(latin.isBlank());
            if (lock) assertTrue(locked);
        }

        @Override void lockCatalog() { locked = true; }

        @Override Long publish(Kind kind, Long id, Map<String, Object> values, String submitter) {
            assertTrue(locked);
            assertEquals("提交人", submitter);
            written = values;
            writtenKind = kind;
            writtenId = id;
            return id == null ? 12L : id;
        }
    }

    private void inject(String name, Object value) throws Exception {
        Field field = service.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(service, value);
    }

    @BeforeEach
    void setup() throws Exception {
        inject("catalog", catalog);
        inject("photos", photos);
        inject("validator", Validation.buildDefaultValidatorFactory().getValidator());
    }

    private AppDataSubmissionDO row(String module, Map<String, Object> payload) {
        AppDataSubmissionDO row = new AppDataSubmissionDO();
        row.setSubmitterId(11L);
        row.setClientRecordId("species-unit");
        row.setSubmitterName("提交人");
        row.setModuleType("SPECIES_" + module);
        row.setPayload(JsonUtils.toJsonString(payload));
        return row;
    }

    private AppDataSubmissionDO animalUpdate(Map<String, Object> changes) {
        Map<String, Object> input = new HashMap<>(changes);
        input.put("speciesId", 8);
        input.put("genusId", 1);
        input.putIfAbsent("baseVersion", version);
        return row("ANIMAL_UPDATE", input);
    }

    private List<Map<String, Object>> edit(AppDataSubmissionDO row, String key, String value) {
        AppDataSubmissionEditReqVO.Change change = new AppDataSubmissionEditReqVO.Change();
        change.setPath(key);
        change.setValue(value);
        AppDataSubmissionEditReqVO edit = new AppDataSubmissionEditReqVO();
        edit.setChanges(Collections.singletonList(change));
        return SubmissionEditor.apply(row, edit, SpeciesFieldsVO.class);
    }

    @Test
    void applicationAndPreviewNeverPublish() {
        AppDataSubmissionDO row = row("PLANT_CREATE", Map.of("genusId", 2, "chineseName", " 芦苇 ",
                "speciesNameLatin", "Phragmites australis", "protectionLevel", "0"));
        service.submit(row);
        service.verify(row);
        assertEquals("新增植物 · 芦苇", row.getBizTitle());
        assertEquals(PLANT, catalog.readKind);
        assertNull(catalog.written);
        assertEquals(12L, service.approve(row));
        assertEquals(PLANT, catalog.writtenKind);
        assertNull(catalog.writtenId);
        assertEquals("0", catalog.written.get("protectionLevel"));
        assertFalse(catalog.written.containsKey("taxonomy"));
    }

    @Test
    void manualGenusRequiresFormalMatchingAndPreservesEnteredText() {
        AppDataSubmissionDO row = row("PLANT_CREATE", Map.of("suggestedGenus", "芦苇属",
                "chineseName", "芦苇", "speciesNameLatin", "Phragmites australis"));
        service.submit(row);
        assertThrows(ServiceException.class, () -> service.verify(row));
        assertThrows(ServiceException.class, () -> service.approve(row));
        assertNull(catalog.written);
        List<Map<String, Object>> edits = edit(row, "genusId", "2");
        service.amend(row, edits);
        assertEquals("taxonomy", edits.get(0).get("path"));
        assertEquals("禾本科 › 芦苇属", edits.get(0).get("after"));
        assertEquals("芦苇属", JsonUtils.parseObject(row.getPayload(), Map.class).get("suggestedGenus"));
        service.verify(row);
        service.approve(row);
        assertEquals(2L, catalog.written.get("genusId"));
        assertFalse(catalog.written.containsKey("suggestedGenus"));
    }

    @Test
    void imagesAppendWithoutRewritingOtherFieldsOrAcceptingUntrustedUrls() {
        AppDataSubmissionDO row = animalUpdate(Map.of("addedPhotos", List.of(
                Map.of("part", "appearanceImageUrl", "imageUrl", "upload"))));
        service.submit(row);
        assertTrue(row.getPayload().contains("原记录"));
        service.approve(row);
        assertEquals(8L, catalog.writtenId);
        assertEquals(ANIMAL, catalog.writtenKind);
        assertEquals(originalImage + "," + addedImage, catalog.written.get("appearanceImageUrl"));
        for (String hidden : List.of("original", "notes", "speciesId", "baseVersion"))
            assertFalse(catalog.written.containsKey(hidden));
        assertThrows(ServiceException.class, () -> service.submit(animalUpdate(Map.of("addedPhotos",
                List.of(Map.of("part", "rootImageUrl", "imageUrl", "upload"))))));
    }

    @Test
    void staleSnapshotAtApprovalCannotOverwriteMoreRecentSpecies() {
        AppDataSubmissionDO row = animalUpdate(Map.of("notes", "修订建议"));
        service.submit(row);
        service.verify(row);
        catalog.stale = true;
        assertThrows(ServiceException.class, () -> service.approve(row));
        assertNull(catalog.written);
    }

    @Test
    void onlyAllowedFieldsCanBeSubmittedOrEdited() {
        for (String key : List.of("tenantId", "displayed", "status", "original", "creatorName", "animalId",
                "reviewerId", "videoUrls", "appearanceImageUrl", "suggestedGenus")) {
            assertThrows(ServiceException.class, () -> service.submit(animalUpdate(Map.of(key, "fake"))));
        }
        AppDataSubmissionDO row = animalUpdate(Map.of("alias", "候选名"));
        service.submit(row);
        for (String key : List.of("speciesId", "baseVersion", "original", "bizTitle", "bizSummary", "genus",
                "addedPhotos[0].imageUrl", "status", "displayed", "creatorName", "suggestedGenus")) {
            assertThrows(ServiceException.class, () -> edit(row, key, "unsafe"));
        }
        assertNull(catalog.written);
    }

    @Test
    void rejectsNoOpMissingPermissionAndWrongSpeciesKind() {
        assertThrows(ServiceException.class, () -> service.submit(animalUpdate(Collections.emptyMap())));
        assertThrows(ServiceException.class, () -> service.submit(animalUpdate(Map.of("protectionLevel", "9"))));
        assertThrows(ServiceException.class, () -> service.submit(animalUpdate(Map.of("baseVersion", "old"))));
        assertThrows(ServiceException.class, () -> service.submit(row("ALIEN_CREATE", Map.of("genusId", 1))));
        catalog.deny = true;
        assertThrows(AccessDeniedException.class, () -> service.submit(animalUpdate(Map.of("notes", "changed"))));
    }

    @Test
    void refusesImageCorruptionDuplicatesAndOverflow() {
        assertThrows(ServiceException.class, () -> SpeciesPhotos.imageExtension(new byte[]{0, 1, 2, 3}));
        assertThrows(ServiceException.class, () -> SpeciesSubmissionService.append(originalImage, originalImage));
        assertThrows(ServiceException.class, () -> SpeciesSubmissionService.append("x".repeat(510), addedImage));
        assertEquals(originalImage + "," + addedImage,
                SpeciesSubmissionService.append("[\"" + originalImage + "\"]", addedImage));
    }
}
