package com.asset.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.asset.security.LoginUser;
import com.asset.support.MySqlIntegrationTestSupport;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class ControllerSecurityMySqlIT extends MySqlIntegrationTestSupport {
    private static final List<Endpoint> ENDPOINTS = List.of(
        new Endpoint("/admin/data/backup/920001", "admin:data:backup", ADMIN_ID, true),
        new Endpoint("/admin/data/export", "admin:data:export", ADMIN_ID, false),
        new Endpoint("/asset/assets?page=1&pageSize=1", "asset:asset:list", ADMIN_ID, true),
        new Endpoint("/asset/applies?page=1&pageSize=1", "asset:apply:list", ADMIN_ID, true),
        new Endpoint("/user/assets?page=1&pageSize=1", "user:asset:view", REQUESTER_ID, true),
        new Endpoint("/ai/tools", "ai:assistant:use", ADMIN_ID, true)
    );

    @Autowired
    private MockMvc mockMvc;

    @Test
    void should_returnUnauthorizedForProtectedEndpoints_whenRequestIsAnonymous() throws Exception {
        for (Endpoint endpoint : ENDPOINTS) {
            mockMvc.perform(get(endpoint.path()).with(anonymous()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        }
    }

    @Test
    void should_returnForbiddenForProtectedEndpoints_whenAuthorityIsMissing() throws Exception {
        for (Endpoint endpoint : ENDPOINTS) {
            mockMvc.perform(get(endpoint.path()).with(authentication(auth(ADMIN_ID, "test:unrelated"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        }
    }

    @Test
    void should_allowProtectedEndpoints_whenRequiredAuthorityIsPresent() throws Exception {
        for (Endpoint endpoint : ENDPOINTS) {
            var result = mockMvc.perform(get(endpoint.path())
                    .with(authentication(auth(endpoint.userId(), endpoint.authority()))))
                .andExpect(status().isOk());
            if (endpoint.hasResultEnvelope()) {
                result.andExpect(jsonPath("$.code").value(200));
            }
        }
    }

    private Authentication auth(long userId, String authority) {
        LoginUser user = new LoginUser(userId, "mysql_it_" + userId, "MySQL IT User",
            List.of(new SimpleGrantedAuthority(authority)));
        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }

    private record Endpoint(String path, String authority, long userId, boolean hasResultEnvelope) {
    }
}
