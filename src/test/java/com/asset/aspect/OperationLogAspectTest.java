package com.asset.aspect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.asset.annotation.OperationLog;
import com.asset.entity.sys.SysLogOperation;
import com.asset.security.LoginUser;
import com.asset.service.sys.SysLogOperationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;

class OperationLogAspectTest {
    private SysLogOperationService logService;
    private OperationLogAspect aspect;

    @BeforeEach
    void setUp() {
        logService = mock(SysLogOperationService.class);
        aspect = new OperationLogAspect(logService, new ObjectMapper());
        LoginUser user = new LoginUser(99L, "tester", "测试用户", List.of());
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void should_redactSensitiveValues_when_operationIsLogged() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        OperationLog operationLog = mock(OperationLog.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getParameterNames()).thenReturn(new String[] {"payload"});
        when(joinPoint.getArgs()).thenReturn(new Object[] {Map.of(
            "password", "plain-secret",
            "api_key", "key-value",
            "note", "Bearer token-value",
            "phone", "13800138000")});
        when(joinPoint.proceed()).thenReturn(Map.of("accessToken", "response-token", "message", "token=abc"));
        when(operationLog.operation()).thenReturn("测试操作");
        when(operationLog.module()).thenReturn("测试模块");
        when(operationLog.target()).thenReturn("test_target");
        when(operationLog.targetIdParam()).thenReturn("");

        aspect.around(joinPoint, operationLog);

        ArgumentCaptor<SysLogOperation> captor = ArgumentCaptor.forClass(SysLogOperation.class);
        verify(logService).save(captor.capture());
        SysLogOperation log = captor.getValue();
        assertThat(log.getRequestParams()).contains("\"password\":\"***\"");
        assertThat(log.getRequestParams()).contains("\"api_key\":\"***\"");
        assertThat(log.getRequestParams()).contains("Bearer ***");
        assertThat(log.getRequestParams()).doesNotContain("13800138000", "plain-secret", "key-value");
        assertThat(log.getResponseResult()).doesNotContain("response-token", "token=abc");
    }

    @Test
    void should_redactSensitiveText_when_operationFails() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        OperationLog operationLog = mock(OperationLog.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getParameterNames()).thenReturn(new String[0]);
        when(joinPoint.getArgs()).thenReturn(new Object[0]);
        when(joinPoint.proceed()).thenThrow(new IllegalStateException("Bearer secret-token password=plain"));
        when(operationLog.operation()).thenReturn("测试操作");
        when(operationLog.module()).thenReturn("测试模块");
        when(operationLog.target()).thenReturn("test_target");
        when(operationLog.targetIdParam()).thenReturn("");

        try {
            aspect.around(joinPoint, operationLog);
        } catch (IllegalStateException ignored) {
        }

        ArgumentCaptor<SysLogOperation> captor = ArgumentCaptor.forClass(SysLogOperation.class);
        verify(logService).save(captor.capture());
        assertThat(captor.getValue().getErrorMsg()).doesNotContain("secret-token", "password=plain");
    }
}
