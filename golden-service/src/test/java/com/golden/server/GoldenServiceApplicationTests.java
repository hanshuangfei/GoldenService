package com.golden.server;

import com.golden.server.auth.security.TokenService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// @SpringBootTest 启动完整Spring上下文；数据源指向独立H2，绝不写入开发MySQL。
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.sql.init.mode=always", "spring.sql.init.schema-locations=classpath:auth-schema.sql",
        "spring.flyway.enabled=false"
})
class GoldenServiceApplicationTests {
    // @Autowired 在测试中注入真实容器对象，以验证过滤器、事务、MyBatis和SQL的协作。
    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwords;
    @Autowired TokenService tokens;
    private MockMvc mvc;

    // @BeforeEach 每项测试前清理测试数据库并装配完整Security过滤器链。
    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        jdbc.update("DELETE FROM auth_session");
        jdbc.update("DELETE FROM account");
        jdbc.update("DELETE FROM player");
    }

    private MvcResult register(String username) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"testPass123!\",\"nickname\":\"向日葵\"}"))
                .andExpect(status().isCreated()).andReturn();
    }

    private String login(String username) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"testPass123!\"}"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(86400))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.accessToken");
    }

    // @Test 标记JUnit自动运行的测试方法。
    @Test
    void registrationLoginMeLogoutAndRevocation() throws Exception {
        var result = register("PlayerOne");
        Number playerId = JsonPath.read(result.getResponse().getContentAsString(), "$.playerId");
        String hash = jdbc.queryForObject("SELECT password_hash FROM account", String.class);
        assertNotEquals("testPass123!", hash);
        assertTrue(passwords.matches("testPass123!", hash));
        assertFalse(result.getResponse().getContentAsString().contains("password"));
        String token = login("PLAYERONE");
        assertEquals(43, token.length());
        assertEquals(tokens.hash(token), jdbc.queryForObject("SELECT token_hash FROM auth_session", String.class));
        mvc.perform(get("/api/players/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(playerId.intValue()))
                .andExpect(jsonPath("$.nickname").value("向日葵"));
        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/players/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateUsernameDoesNotCreateAnotherPlayer() throws Exception {
        register("duplicate");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"DUPLICATE\",\"password\":\"testPass123!\",\"nickname\":\"玩家\"}"))
                .andExpect(status().isConflict());
        assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM player", Long.class));
    }

    @Test
    void accountInsertFailureRollsBackNewPlayer() throws Exception {
        jdbc.execute("ALTER TABLE account ADD CONSTRAINT reject_test_name CHECK(username <> 'rollback_user')");
        try {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"rollback_user\",\"password\":\"testPass123!\",\"nickname\":\"玩家\"}"))
                    .andExpect(status().isServiceUnavailable());
            assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM player", Long.class));
            assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM account", Long.class));
        } finally {
            jdbc.execute("ALTER TABLE account DROP CONSTRAINT reject_test_name");
        }
    }

    @Test
    void wrongAndUnknownPasswordsHaveSameError() throws Exception {
        register("knownuser");
        String expected = null;
        for (String user : new String[]{"knownuser", "unknownuser"}) {
            String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + user + "\",\"password\":\"wrongPassword\"}"))
                    .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
            if (expected == null) expected = body;
            else assertEquals(expected, body);
        }
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM auth_session", Long.class));
    }

    @Test
    void expiredUnknownMalformedAndMissingTokensAreRejected() throws Exception {
        mvc.perform(get("/api/players/me")).andExpect(status().isUnauthorized());
        for (String header : new String[]{"Basic abc", "Bearer bad", "Bearer " + tokens.generate()}) {
            mvc.perform(get("/api/players/me").header("Authorization", header))
                    .andExpect(status().isUnauthorized());
        }
        register("expireduser");
        String token = login("expireduser");
        jdbc.update("UPDATE auth_session SET expires_at = '2000-01-01 00:00:00'");
        mvc.perform(get("/api/players/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void disablingAccountRevokesAccessAndPreventsLogin() throws Exception {
        register("disableduser");
        String token = login("disableduser");
        jdbc.update("UPDATE account SET status=0");
        mvc.perform(get("/api/players/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"disableduser\",\"password\":\"testPass123!\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokensOnlyAllowAccessToTheirOwnPlayer() throws Exception {
        register("firstuser");
        String first = login("firstuser");
        Number secondId = JsonPath.read(register("seconduser").getResponse().getContentAsString(), "$.playerId");
        String body = mvc.perform(get("/api/players/me").param("playerId", secondId.toString())
                        .header("Authorization", "Bearer " + first))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Number actual = JsonPath.read(body, "$.id");
        assertNotEquals(secondId.longValue(), actual.longValue());
        mvc.perform(get("/api/players/" + secondId).header("Authorization", "Bearer " + first))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/players").header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"玩家\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesInputsWithoutLeakingPassword() throws Exception {
        for (String body : new String[]{"{}", "{\"username\":\"ab\",\"password\":\"testPass123!\",\"nickname\":\"玩家\"}",
                "{\"username\":\"validuser\",\"password\":\"short\",\"nickname\":\"玩家\"}",
                "{\"username\":\"validuser\",\"password\":\"" + "密".repeat(25) + "\",\"nickname\":\"玩家\"}",
                "{\"username\":\"validuser\",\"password\":\"testPass123!\",\"nickname\":\"   \"}"}) {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM account", Long.class));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pingRemainsPublicAndContextDoesNotLeakBetweenRequests() throws Exception {
        mvc.perform(get("/api/players/ping")).andExpect(status().isOk())
                .andExpect(content().string("服务端已启动"));
        register("contextuser");
        String token = login("contextuser");
        mvc.perform(get("/api/players/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/api/players/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticationDatabaseFailureReturns503WithoutSql() throws Exception {
        jdbc.execute("ALTER TABLE auth_session RENAME TO session_unavailable");
        try {
            String body = mvc.perform(get("/api/players/me").header("Authorization", "Bearer " + tokens.generate()))
                    .andExpect(status().isServiceUnavailable()).andReturn().getResponse().getContentAsString();
            assertFalse(body.contains("SELECT"));
            assertFalse(body.contains("auth_session"));
        } finally {
            jdbc.execute("ALTER TABLE session_unavailable RENAME TO auth_session");
        }
    }
}
