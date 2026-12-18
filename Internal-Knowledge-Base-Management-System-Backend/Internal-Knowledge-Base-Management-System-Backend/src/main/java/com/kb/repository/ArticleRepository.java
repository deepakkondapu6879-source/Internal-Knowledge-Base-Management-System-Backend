package com.kb.repository;

import com.kb.model.Article;
import com.kb.model.ArticleStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArticleRepository extends JpaRepository<Article, Long> {
    List<Article> findByAuthorIdOrderByCreatedAtDesc(Long authorId);
    List<Article> findByStatusOrderByPublishedAtDesc(ArticleStatus status);
    List<Article> findByStatusOrderByCreatedAtAsc(ArticleStatus status);
    List<Article> findAllByOrderByCreatedAtAsc();
}
