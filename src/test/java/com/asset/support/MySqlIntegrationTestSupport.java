package com.asset.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;

import com.asset.infra.redis.RedisCoordinator;
import com.asset.security.LoginUser;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;

@SpringBootTest
@ActiveProfiles("mysql-it")
@Sql(scripts = "/sql/v1_1_mysql_business_scenarios.sql")
@SqlConfig(encoding = "UTF-8")
public abstract class MySqlIntegrationTestSupport {
    protected static final long REQUESTER_ID = 920001L;
    protected static final long ADMIN_ID = 920002L;

    @MockBean
    protected RedisCoordinator redisCoordinator;

    @BeforeEach
    void setUpIntegrationContext() {
        doAnswer(invocation -> ((Supplier<?>) invocation.getArgument(2)).get())
            .when(redisCoordinator).withRequiredLock(anyString(), any(), any());
        doNothing().when(redisCoordinator).put(anyString(), anyString(), any());
        loginAs(ADMIN_ID, "mysql_it_admin", "集成测试管理员");
    }

    @AfterEach
    void clearIntegrationContext() {
        SecurityContextHolder.clearContext();
    }

    protected void loginAs(long userId, String username, String realName) {
        LoginUser loginUser = new LoginUser(userId, username, realName,
            List.of(new SimpleGrantedAuthority("ROLE_TEST")));
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities()));
    }
}
