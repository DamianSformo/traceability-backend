package com.tatu.traceability.config;

import com.tatu.traceability.AuthTestProperties;
import com.tatu.traceability.supplier.SupplierController;
import com.tatu.traceability.supplier.SupplierService;
import com.tatu.traceability.version.VersionController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = SpringdocCompatibilityTest.TestApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SpringdocCompatibilityTest extends AuthTestProperties {
    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = DataSourceAutoConfiguration.class)
    @Import({SupplierController.class, VersionController.class, OpenApiConfig.class, SecurityConfig.class})
    static class TestApplication {
    }

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SupplierService supplierService;

    @Test
    void servesOpenApiAndSwaggerWithoutAuthentication() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Traceability API"))
                .andExpect(jsonPath("$.paths['/api/suppliers'].get.summary").value("List suppliers"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
        mvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/v3/api-docs"));
        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/swagger-ui/index.html")));
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Swagger UI")));
        mvc.perform(get("/api/suppliers")).andExpect(status().isUnauthorized());
    }

    @Test
    void requiresAuthenticationForVersion() throws Exception {
        mvc.perform(get("/api/version"))
                .andExpect(status().isUnauthorized());
    }
}
