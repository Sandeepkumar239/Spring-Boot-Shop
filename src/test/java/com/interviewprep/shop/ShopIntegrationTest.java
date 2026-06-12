package com.interviewprep.shop;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Full end-to-end integration test: real Spring context, real H2 DB, real Security,
 * real JWT issuance + validation, real AOP, real caching. Hits the API through MockMvc.
 *
 * Demonstrates a complete "register -> login -> place order -> view order" journey
 * and a separate admin product-create flow with permission checks.
 *
 * @DirtiesContext at CLASS keeps the test isolated; @TestMethodOrder lets us reuse
 *  the JWT obtained in earlier methods.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ShopIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    static String aliceToken;
    static String adminToken;

    @Test @Order(1)
    void unauthenticated_protected_endpoint_returns_401() throws Exception {
        mvc.perform(get("/api/orders/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test @Order(2)
    void public_endpoint_lists_seeded_products() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].sku").exists());
    }

    @Test @Order(3)
    void login_admin_returns_jwt() throws Exception {
        MvcResult res = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@shop.local","password":"admin123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();
        adminToken = mapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test @Order(4)
    void login_alice_returns_jwt() throws Exception {
        MvcResult res = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"alice@shop.local","password":"alice123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        aliceToken = mapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test @Order(5)
    void alice_cannot_create_product_with_user_role() throws Exception {
        mvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Headphones","sku":"HDP-001","price":49.99,"stock":30}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test @Order(6)
    void admin_creates_product() throws Exception {
        mvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Headphones","sku":"HDP-001","price":49.99,"stock":30}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("HDP-001"));
    }

    @Test @Order(7)
    void alice_places_order_then_views_it() throws Exception {
        MvcResult placed = mvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"lines":[{"productId":1,"quantity":2}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(50.00))
                .andReturn();
        long orderId = mapper.readTree(placed.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/orders/" + orderId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerEmail").value("alice@shop.local"))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test @Order(8)
    void alice_cannot_order_more_than_stock() throws Exception {
        mvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"lines":[{"productId":1,"quantity":99999}]}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Business rule violated"));
    }

    @Test @Order(9)
    void invalid_body_returns_problem_detail_with_field_errors() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"not-an-email","password":"123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation error"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }
}
