package cn.iocoder.yudao.server.appsubmission.controller;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.server.appsubmission.controller.admin.AppDataSubmissionController;
import cn.iocoder.yudao.server.appsubmission.controller.vo.*;
import cn.iocoder.yudao.server.appsubmission.service.AppDataSubmissionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AppDataSubmissionControllerSecurityTest {
    private AnnotationConfigApplicationContext context;
    private AppDataSubmissionController controller;
    private AppDataSubmissionService service;
    private PermissionGate gate;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(Config.class);
        controller = context.getBean(AppDataSubmissionController.class);
        service = context.getBean(AppDataSubmissionService.class);
        gate = context.getBean(PermissionGate.class);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("reviewer", "n/a", List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        context.close();
    }

    @Test
    void deniesAllReviewOperationsWithoutPermission() {
        when(gate.hasPermission("app:submission:review")).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> controller.getPage(new AppDataSubmissionPageReqVO()));
        assertThrows(AccessDeniedException.class, () -> controller.get(1L));
        assertThrows(AccessDeniedException.class, () -> controller.edit(new AppDataSubmissionEditReqVO()));
        assertThrows(AccessDeniedException.class, () -> controller.review(new AppDataSubmissionReviewReqVO()));
        assertThrows(AccessDeniedException.class, () -> controller.replaceAttachment(new AppDataSubmissionAttachmentReqVO()));
        assertThrows(AccessDeniedException.class, () -> controller.checkReview(1L));
        assertThrows(AccessDeniedException.class, () -> controller.correctIdentity(new AppDataSubmissionIdentityReqVO()));
        verifyNoInteractions(service);
    }

    @Test
    void allowsReviewerToReadSubmissionList() {
        when(gate.hasPermission("app:submission:review")).thenReturn(true);
        AppDataSubmissionPageReqVO request = new AppDataSubmissionPageReqVO();
        PageResult<AppDataSubmissionRespVO> page = new PageResult<>(List.of(), 0L);
        when(service.getPage(request)).thenReturn(page);
        assertSame(page, controller.getPage(request).getData());
        verify(service).getPage(request);
    }

    @Test
    void receiptUsesAuthenticatedSubmitterAndDoesNotCreateAnything() {
        var request = new AppDataSubmissionCreateReqVO();
        try (var security = mockStatic(cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.class)) {
            security.when(cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils::getLoginUserId)
                    .thenReturn(7L);
            when(service.receipt(request, 7L)).thenReturn(233L);
            assertEquals(233L, controller.receipt(request).getData());
            verify(service).receipt(request, 7L);
            verifyNoMoreInteractions(service);
        }
    }

    @Test
    void myPageOverridesClientSuppliedSubmitter() {
        AppDataSubmissionPageReqVO request = new AppDataSubmissionPageReqVO();
        request.setSubmitterId(999L);
        try (org.mockito.MockedStatic<cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils> security =
                     mockStatic(cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.class)) {
            security.when(cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils::getLoginUserId)
                    .thenReturn(7L);
            controller.getMyPage(request);
            assertEquals(7L, request.getSubmitterId());
            verify(service).getPage(request);
        }
    }

    public interface PermissionGate {
        boolean hasPermission(String permission);
    }

    @Configuration
    @EnableGlobalMethodSecurity(prePostEnabled = true)
    static class Config {
        @Bean AppDataSubmissionController controller() { return new AppDataSubmissionController(); }
        @Bean AppDataSubmissionService service() { return mock(AppDataSubmissionService.class); }
        @Bean("ss") PermissionGate gate() { return mock(PermissionGate.class); }
    }
}
