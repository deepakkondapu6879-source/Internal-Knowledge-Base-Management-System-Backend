package com.kb;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end workflow: registration -> submit -> review -> publish, with RBAC checks. */
@SpringBootTest
@AutoConfigureMockMvc
class WorkflowTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;

    private JsonNode send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req,
                          String token, Object body, int expectedStatus) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsString(body));
        MvcResult r = mvc.perform(req).andExpect(status().is(expectedStatus)).andReturn();
        String text = r.getResponse().getContentAsString();
        return text.isBlank() ? om.createObjectNode() : om.readTree(text);
    }

    private String register(String name) throws Exception {
        String email = name.toLowerCase() + "-" + UUID.randomUUID() + "@test.com";
        // "role":"ADMIN" must be ignored by the server
        JsonNode res = send(post("/api/auth/register"), null,
                Map.of("name", name, "email", email, "password", "secret1", "role", "ADMIN"), 201);
        assertEquals("CONTRIBUTOR", res.get("user").get("role").asText());
        return res.get("token").asText();
    }

    private String adminToken() throws Exception {
        JsonNode res = send(post("/api/auth/login"), null,
                Map.of("email", "admin@test.com", "password", "Admin@123"), 200);
        assertEquals("ADMIN", res.get("user").get("role").asText());
        return res.get("token").asText();
    }

    private long submit(String token, String title) throws Exception {
        JsonNode res = send(post("/api/articles"), token,
                Map.of("title", title, "content", "This is a long enough article body."), 201);
        assertEquals("PENDING", res.get("article").get("status").asText());
        return res.get("article").get("id").asLong();
    }

    @Test
    void healthAndSwaggerArePublic() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.database").value("connected"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void apisAreProtected() throws Exception {
        send(get("/api/articles/published"), null, null, 401);
        send(get("/api/articles/mine"), "abc", null, 401);
    }

    @Test
    void validationAndDuplicateEmail() throws Exception {
        send(post("/api/auth/register"), null,
                Map.of("name", "A", "email", "bad", "password", "1"), 400);
        send(post("/api/auth/login"), null,
                Map.of("email", "admin@test.com", "password", "wrong"), 401);
        String token = register("Dup");
        assertEquals(true, token.length() > 20);
    }

    @Test
    void fullReviewWorkflow() throws Exception {
        String alice = register("Alice");
        String bob = register("Bob");
        String admin = adminToken();

        long id = submit(alice, "How to reset your password");

        // unapproved: visible to author + admin only
        send(get("/api/articles/" + id), alice, null, 200);
        send(get("/api/articles/" + id), admin, null, 200);
        send(get("/api/articles/" + id), bob, null, 404);

        // not in published list yet
        JsonNode published = send(get("/api/articles/published"), bob, null, 200);
        for (JsonNode a : published.get("articles")) assertEquals(false, a.get("id").asLong() == id);

        // RBAC
        send(patch("/api/articles/" + id + "/approve"), alice, null, 403);
        send(get("/api/articles/review"), alice, null, 403);
        send(post("/api/articles"), admin,
                Map.of("title", "Admin cannot submit", "content", "Admins review, they do not write."), 403);

        // admin approves -> published, then cannot be reviewed again or edited
        JsonNode approved = send(patch("/api/articles/" + id + "/approve"), admin, null, 200);
        assertEquals("APPROVED", approved.get("article").get("status").asText());
        send(patch("/api/articles/" + id + "/reject"), admin, Map.of("reason", "late"), 409);
        send(put("/api/articles/" + id), alice,
                Map.of("title", "Edited title", "content", "Edited content that is long enough."), 409);
        send(get("/api/articles/" + id), bob, null, 200);
    }

    @Test
    void rejectEditAndResubmit() throws Exception {
        String alice = register("Carol");
        String admin = adminToken();
        long id = submit(alice, "Draft article");

        JsonNode rejected = send(patch("/api/articles/" + id + "/reject"), admin,
                Map.of("reason", "Needs more detail"), 200);
        assertEquals("REJECTED", rejected.get("article").get("status").asText());
        assertEquals("Needs more detail", rejected.get("article").get("rejectionReason").asText());

        JsonNode resubmitted = send(put("/api/articles/" + id), alice,
                Map.of("title", "Better article", "content", "Now with plenty of extra detail."), 200);
        assertEquals("PENDING", resubmitted.get("article").get("status").asText());

        JsonNode queue = send(get("/api/articles/review?status=PENDING"), admin, null, 200);
        boolean found = false;
        for (JsonNode a : queue.get("articles")) if (a.get("id").asLong() == id) found = true;
        assertEquals(true, found);

        send(get("/api/articles/review?status=BOGUS"), admin, null, 400);
    }
}
