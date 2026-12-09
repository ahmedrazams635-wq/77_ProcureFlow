package com.procureflow;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** API test of the full requisition -> order -> receipt -> invoice path against a real PostgreSQL. */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"app.jwt.secret=integration-test-secret-0123456789abcdef", "DEMO_PASSWORD=Integration-Test-1",
        "spring.datasource.password=unused", "app.upload-dir=target/uploads"})
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class ProcurementFlowIT {
    @Container @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String login(String who) throws Exception {
        String body = "{\"email\":\"" + who + "@procureflow.example\",\"password\":\"Integration-Test-1\"}";
        return send(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body), null, 200).get("accessToken").asText();
    }

    private JsonNode send(MockHttpServletRequestBuilder request, String token, int expected) throws Exception {
        if (token != null) request.header("Authorization", "Bearer " + token);
        String text = mvc.perform(request).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
        return text.isBlank() ? json.nullNode() : json.readTree(text);
    }

    private JsonNode call(String url, String body, String token, int expected) throws Exception {
        return send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON).content(body), token, expected);
    }

    @Test
    void anonymousAndCrossRoleAccessIsRefused() throws Exception {
        send(get("/api/v1/requisitions"), null, 401);
        String supplier = send(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"supplier@contoso.example\",\"password\":\"Integration-Test-1\"}"), null, 200).get("accessToken").asText();
        send(get("/api/v1/requisitions"), supplier, 403);
        send(get("/api/v1/suppliers/1"), supplier, 404);
        send(get("/api/v1/users"), login("employee.it"), 403);
    }

    @Test
    void requisitionToMatchedInvoice() throws Exception {
        String employee = login("employee.it"), manager = login("manager.it"), buyer = login("procurement");
        JsonNode pr = call("/api/v1/requisitions", """
                {"title":"Keyboards","items":[{"sku":"KB-1","description":"Keyboard","quantity":10,"estimatedUnitPrice":50}]}""", employee, 201);
        long prId = pr.at("/summary/id").asLong();
        pr = call("/api/v1/requisitions/" + prId + "/submit", "{\"version\":" + pr.at("/summary/version") + "}", employee, 200);
        String approve = "{\"approve\":true,\"version\":" + pr.at("/summary/version") + "}";
        call("/api/v1/requisitions/" + prId + "/decision", approve, employee, 403);
        call("/api/v1/requisitions/" + prId + "/decision", approve, manager, 200);

        JsonNode po = call("/api/v1/orders", "{\"requisitionId\":" + prId
                + ",\"supplierId\":2,\"prices\":[{\"sku\":\"KB-1\",\"unitPrice\":50,\"taxRate\":10}]}", buyer, 201);
        long poId = po.at("/summary/id").asLong();
        po = call("/api/v1/orders/" + poId + "/status", "{\"status\":\"ISSUED\",\"version\":" + po.at("/summary/version") + "}", buyer, 200);
        long item = po.at("/items/0/id").asLong();
        po = call("/api/v1/orders/" + poId + "/receipts", "{\"version\":" + po.at("/summary/version")
                + ",\"lines\":[{\"orderItemId\":" + item + ",\"accepted\":10,\"damaged\":0,\"rejected\":0}]}", buyer, 201);

        String invoice = "{\"purchaseOrderId\":" + poId + ",\"supplierInvoiceNo\":\"%s\",\"invoiceDate\":\"2026-01-01\",\"dueDate\":\"2026-02-01\","
                + "\"receiptIds\":[" + po.at("/receipts/0/id") + "],\"lines\":[{\"orderItemId\":" + item + ",\"quantity\":10,\"unitPrice\":50,\"taxRate\":10}]}";
        org.junit.jupiter.api.Assertions.assertEquals("MATCHED", call("/api/v1/invoices", invoice.formatted("A-1"), buyer, 201).at("/summary/status").asText());
        // the same goods cannot be billed twice
        org.junit.jupiter.api.Assertions.assertEquals("DISCREPANCY", call("/api/v1/invoices", invoice.formatted("A-2"), buyer, 201).at("/summary/status").asText());
        send(get("/api/v1/reports/SUPPLIER_PERFORMANCE"), buyer, 200);
    }
}
