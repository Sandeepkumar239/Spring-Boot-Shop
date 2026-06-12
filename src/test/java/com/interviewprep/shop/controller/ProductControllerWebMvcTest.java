package com.interviewprep.shop.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interviewprep.shop.config.SecurityConfig;
import com.interviewprep.shop.entity.Product;
import com.interviewprep.shop.repository.CustomerRepository;
import com.interviewprep.shop.service.ProductService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Slice test for the web layer — loads only ProductController + MVC infra + Security.
 * Services & repositories are replaced with @MockBean.
 *
 * Import(SecurityConfig.class) so @PreAuthorize is exercised.
 * MockBean(JwtDecoder.class) prevents the JWT bean wiring from blowing up
 * (we still mock the authentication on the request via .with(jwt())).
 */
@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
class ProductControllerWebMvcTest {

    @Autowired MockMvc mvc;
    @MockBean ProductService service;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean CustomerRepository customerRepository;

    @Test
    void list_is_public_and_returns_page() throws Exception {
        when(service.search(any(), any())).thenReturn(new PageImpl<>(java.util.List.of(
                new Product("Mouse", "M-1", new BigDecimal("25.00"), 10))));

        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].sku").value("M-1"));
    }

    @Test
    void create_without_auth_returns_401() throws Exception {
        String body = """
                {"name":"Cable","sku":"C-1","price":9.50,"stock":10}
                """;
        mvc.perform(post("/api/products").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void create_as_user_returns_403() throws Exception {
        String body = """
                {"name":"Cable","sku":"C-1","price":9.50,"stock":10}
                """;
        mvc.perform(post("/api/products").with(csrf())
                        .with(jwt().jwt(j -> j.subject("u")).authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_as_admin_with_invalid_body_returns_400_problem_detail() throws Exception {
        String invalid = """
                {"name":"","sku":"","price":-1,"stock":-1}
                """;
        mvc.perform(post("/api/products").with(csrf())
                        .with(jwt().jwt(j -> j.subject("admin")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation error"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.sku").exists())
                .andExpect(jsonPath("$.errors.price").exists())
                .andExpect(jsonPath("$.errors.stock").exists());
    }

    @Test
    void create_as_admin_with_valid_body_returns_201() throws Exception {
        Product saved = new Product("Cable", "C-1", new BigDecimal("9.50"), 10);
        when(service.create(any())).thenReturn(saved);

        String body = """
                {"name":"Cable","sku":"C-1","price":9.50,"stock":10}
                """;
        mvc.perform(post("/api/products").with(csrf())
                        .with(jwt().jwt(j -> j.subject("admin")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("C-1"));
        verify(service).create(any());
    }
}
