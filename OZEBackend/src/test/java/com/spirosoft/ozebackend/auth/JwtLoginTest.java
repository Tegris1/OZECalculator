package com.spirosoft.ozebackend.auth;

import com.spirosoft.ozebackend.auth.adapters.inbound.security.SecurityConfiguration;
import com.spirosoft.ozebackend.auth.adapters.inbound.web.AuthController;
import com.spirosoft.ozebackend.auth.adapters.outbound.security.JwtTokenAdapter;
import com.spirosoft.ozebackend.auth.adapters.outbound.security.SpringCredentialVerifier;
import com.spirosoft.ozebackend.auth.application.port.outbound.AccountStore;
import com.spirosoft.ozebackend.auth.config.AuthConfiguration;
import com.spirosoft.ozebackend.auth.domain.model.Account;
import com.spirosoft.ozebackend.auth.domain.model.EmailAlreadyRegisteredException;
import com.spirosoft.ozebackend.energy.adapters.inbound.web.ChargingWindowController;
import com.spirosoft.ozebackend.energy.adapters.inbound.web.ChargingWindowHttpPresenter;
import com.spirosoft.ozebackend.energy.adapters.inbound.web.DailyGenerationSummaryController;
import com.spirosoft.ozebackend.energy.adapters.inbound.web.DailyMixController;
import com.spirosoft.ozebackend.energy.application.port.inbound.FindChargingWindow;
import com.spirosoft.ozebackend.energy.application.port.inbound.FindDailyGenerationSummary;
import com.spirosoft.ozebackend.energy.application.port.inbound.FindDailyMix;
import com.spirosoft.ozebackend.energy.domain.model.DailyGenerationSummary;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.SecretKey;
import java.security.Principal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AuthController.class, DailyMixController.class, ChargingWindowController.class,
        DailyGenerationSummaryController.class})
@Import({AuthConfiguration.class, SecurityConfiguration.class, JwtTokenAdapter.class, SpringCredentialVerifier.class,
        ChargingWindowHttpPresenter.class, JwtLoginTest.ProtectedEndpoint.class})
class JwtLoginTest {
    private static final String EMAIL = "rider@example.com";
    private static final String PASSWORD = "example-test-password";
    private static final String AUTHENTICATED_PATH = "/api/test/principal";
    private static final SecretKey SIGNING_KEY = Jwts.SIG.HS512.key().build();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder passwords;

    @MockitoBean
    private AccountStore accounts;

    @MockitoBean
    private FindDailyMix findDailyMix;

    @MockitoBean
    private FindDailyGenerationSummary summaries;

    @MockitoBean
    private FindChargingWindow findChargingWindow;

    @DynamicPropertySource
    static void signingSecret(DynamicPropertyRegistry properties) {
        properties.add("JWT_SECRET", () -> Base64.getEncoder().encodeToString(SIGNING_KEY.getEncoded()));
    }

    @Test
    void registrationHashesThePasswordAndOmitsItFromTheResponse() throws Exception {
        when(accounts.create(anyString(), anyString(), anyString())).thenAnswer(invocation -> {
            String passwordHash = invocation.getArgument(2);
            assertTrue(passwords.matches(PASSWORD, passwordHash));
            return new Account(1L, invocation.getArgument(0), invocation.getArgument(1), passwordHash);
        });

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"Rider","email":"RIDER@example.com","password":"example-test-password"}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.passwordHash").doesNotHaveJsonPath());
    }

    @Test
    void registrationReportsPolishMessagesForBlankFields() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"","email":"","password":""}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.username").value("Nazwa użytkownika jest wymagana"))
                .andExpect(jsonPath("$.email").value("Adres e-mail jest wymagany"))
                .andExpect(jsonPath("$.password").value("Hasło nie może być puste"));
    }

    @Test
    void registrationReportsInvalidEmail() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"Rider","email":"invalid","password":"example-test-password"}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.email").value("Podaj poprawny adres e-mail"));
    }

    @Test
    void duplicateEmailReturnsConflict() throws Exception {
        when(accounts.create(eq("Rider"), eq(EMAIL), anyString()))
                .thenThrow(new EmailAlreadyRegisteredException(null));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"Rider","email":"RIDER@example.com","password":"example-test-password"}
                """))
                .andExpect(status().isConflict());
    }

    @Test
    void validCredentialsReturnABearerTokenForProtectedRequests() throws Exception {
        stubAccount();
        var response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"RIDER@example.com","password":"example-test-password"}
                """))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andReturn().getResponse();
        String token = JsonMapper.builder().build().readTree(response.getContentAsString()).get("token").asString();

        mvc.perform(get(AUTHENTICATED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(EMAIL));
        mvc.perform(get("/api/auth/me").param("email", "another@example.com")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.username").value("Rider"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.passwordHash").doesNotHaveJsonPath());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get(AUTHENTICATED_PATH)).andExpect(status().isUnauthorized());
        when(accounts.findByEmail(EMAIL)).thenReturn(Optional.empty());
        mvc.perform(get(AUTHENTICATED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsWrongCredentialsAndInvalidBearerTokens() throws Exception {
        stubAccount();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"rider@example.com","password":"wrong"}
                """))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"missing@example.com","password":"wrong"}
                """))
                .andExpect(status().isUnauthorized());

        String wrongSignature = new JwtTokenAdapter("").issue(EMAIL);
        String expired = Jwts.builder().issuer("OZEBackend").subject(EMAIL)
                .expiration(Date.from(Instant.now().minusSeconds(1)))
                .signWith(SIGNING_KEY, Jwts.SIG.HS512)
                .compact();
        for (String token : List.of(wrongSignature, expired, "malformed")) {
            mvc.perform(get(AUTHENTICATED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void energyEndpointsRemainPublic() throws Exception {
        when(findDailyMix.getSlotsForDays()).thenReturn(List.of());
        doReturn(ResponseEntity.noContent().build()).when(findChargingWindow).execute(anyInt(), anyInt(), any());
        LocalDate date = LocalDate.of(2026, 12, 5);
        when(summaries.find(Optional.of(date)))
                .thenReturn(Optional.of(new DailyGenerationSummary(date, Map.of("wind", 60.0, "gas", 40.0), 60.0)));
        mvc.perform(get("/api/getMix")).andExpect(status().isOk());
        mvc.perform(get("/api/energy/charging-window").param("hours", "1").param("days", "1"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/energy/daily-mix").param("date", date.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(date.toString()))
                .andExpect(jsonPath("$.percentageBySource.wind").value(60.0));
        mvc.perform(get("/api/energy/daily-clean-percentage").param("date", date.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(date.toString()))
                .andExpect(jsonPath("$.cleanPercentage").value(60.0));
        mvc.perform(get("/api/energy/daily-mix")).andExpect(status().isNoContent());
        mvc.perform(get("/api/energy/daily-clean-percentage").param("date", "invalid"))
                .andExpect(status().isBadRequest());
    }

    private void stubAccount() {
        Account account = new Account(1L, "Rider", EMAIL, passwords.encode(PASSWORD));
        when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(account));
    }

    @RestController
    static class ProtectedEndpoint {
        @GetMapping(AUTHENTICATED_PATH)
        String principal(Principal principal) {
            return principal.getName();
        }
    }
}
