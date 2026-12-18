package com.kb.dto;

import com.kb.model.Article;
import com.kb.model.ArticleStatus;

import java.time.Instant;

public record ArticleDto(
        Long id,
        String title,
        String content,
        ArticleStatus status,
        String rejectionReason,
        AuthorDto author,
        Instant createdAt,
        Instant updatedAt,
        Instant reviewedAt,
        Instant publishedAt) {

    public static ArticleDto from(Article a) {
        return new ArticleDto(a.getId(), a.getTitle(), a.getContent(), a.getStatus(),
                a.getRejectionReason(), AuthorDto.from(a.getAuthor()),
                a.getCreatedAt(), a.getUpdatedAt(), a.getReviewedAt(), a.getPublishedAt());
    }
}
