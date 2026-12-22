package se.kimmoritz.hvac.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HvacControllerSecurityTest {

    private static Path tempDb;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) throws Exception {
        tempDb = Files.createTempFile("hvac-test-", ".db");
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDb.toAbsolutePath() + "?journal_mode=WAL&busy_timeout=5000");
        registry.add("server.servlet.session.cookie.secure", () -> "false");
        registry.add("hvac.ir.mode", () -> "mock");
        registry.add("hvac.security.admin-email", () -> "admin@test.local");
        registry.add("hvac.security.admin-password", () -> "TestStrongPass123!");
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void homeAndLoginAreAccessibleWithSecurityHeaders() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedRoutesRedirectToLoginWhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/settings")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/register")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/reset-password")).andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "admin@test.local", roles = "ADMIN")
    void postSettingsWithoutCsrfIsForbidden() throws Exception {
        mockMvc.perform(post("/settings")
                        .param("temp", "21")
                        .param("fanMode", "Speed2")
                        .param("climateMode", "Hot")
                        .param("vanneHorizontalMode", "Middle")
                        .param("vanneVerticalMode", "Middle"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@test.local", roles = "ADMIN")
    void postSettingsAndPowerWithCsrfSucceed() throws Exception {
        mockMvc.perform(post("/settings")
                        .with(csrf())
                        .param("temp", "22")
                        .param("fanMode", "Speed3")
                        .param("climateMode", "Hot")
                        .param("vanneHorizontalMode", "Middle")
                        .param("vanneVerticalMode", "Auto"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/settings"));

        mockMvc.perform(post("/power").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/settings"));
    }

    @Test
    @WithMockUser(username = "admin@test.local", roles = "ADMIN")
    void getPowerIsNotAllowed() throws Exception {
        mockMvc.perform(get("/power"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void registerIsForbiddenForNonAdmin() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@test.local", roles = "ADMIN")
    void registerIsAllowedForAdmin() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk());
    }
}
