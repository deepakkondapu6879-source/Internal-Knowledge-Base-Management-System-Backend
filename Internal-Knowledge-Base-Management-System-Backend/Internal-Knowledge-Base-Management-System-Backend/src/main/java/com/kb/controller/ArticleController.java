package com.kb.controller;

import com.kb.config.OpenApiConfig;
import com.kb.dto.*;
import com.kb.model.User;
import com.kb.service.ArticleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/articles")
@Tag(name = "Articles")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class ArticleController {

    private final ArticleService service;

    public ArticleController(ArticleService service) {
        this.service = service;
    }

    // ------------------------- CONTRIBUTOR -------------------------

    @Operation(summary = "Submit a new article (saved as PENDING)")
    @PostMapping
    @PreAuthorize("hasRole('CONTRIBUTOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public ArticleResponse create(@Valid @RequestBody ArticleRequest req,
                                  @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        return new ArticleResponse(service.create(req, user));
    }

    @Operation(summary = "My own articles with their review status")
    @GetMapping("/mine")
    @PreAuthorize("hasRole('CONTRIBUTOR')")
    public ArticleListResponse mine(@Parameter(hidden = true) @AuthenticationPrincipal User user) {
        return new ArticleListResponse(service.mine(user));
    }

    @Operation(summary = "Edit and resubmit my article (approved articles are locked)")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CONTRIBUTOR')")
    public ArticleResponse update(@PathVariable Long id, @Valid @RequestBody ArticleRequest req,
                                  @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        return new ArticleResponse(service.update(id, req, user));
    }

    // ----------------------------- ADMIN ----------------------------

    @Operation(summary = "Review queue. status = PENDING (default) | APPROVED | REJECTED | ALL")
    @GetMapping("/review")
    @PreAuthorize("hasRole('ADMIN')")
    public ArticleListResponse review(@RequestParam(required = false) String status) {
        return new ArticleListResponse(service.reviewQueue(status));
    }

    @Operation(summary = "Approve a pending article (publishes it)")
    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ArticleResponse approve(@PathVariable Long id,
                                   @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        return new ArticleResponse(service.approve(id, user));
    }

    @Operation(summary = "Reject a pending article with an optional reason")
    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ArticleResponse reject(@PathVariable Long id,
                                  @RequestBody(required = false) RejectRequest body,
                                  @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        return new ArticleResponse(service.reject(id, body == null ? null : body.reason(), user));
    }

    // ----------------------- ANY LOGGED-IN USER ----------------------

    @Operation(summary = "All published (APPROVED) articles")
    @GetMapping("/published")
    public ArticleListResponse published() {
        return new ArticleListResponse(service.published());
    }

    @Operation(summary = "Get one article (unapproved ones only for their author and admins)")
    @GetMapping("/{id}")
    public ArticleResponse get(@PathVariable Long id,
                               @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        return new ArticleResponse(service.get(id, user));
    }
}
