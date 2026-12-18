package com.kb.service;

import com.kb.dto.ArticleDto;
import com.kb.dto.ArticleRequest;
import com.kb.exception.ApiException;
import com.kb.model.Article;
import com.kb.model.ArticleStatus;
import com.kb.model.Role;
import com.kb.model.User;
import com.kb.repository.ArticleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class ArticleService {

    private final ArticleRepository articles;

    public ArticleService(ArticleRepository articles) {
        this.articles = articles;
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Article not found");
    }

    private static List<ArticleDto> toDtos(List<Article> list) {
        return list.stream().map(ArticleDto::from).toList();
    }

    /** CONTRIBUTOR: always saved as PENDING - the status is decided by the server, never the client. */
    public ArticleDto create(ArticleRequest req, User author) {
        Article a = new Article();
        a.setTitle(req.title().trim());
        a.setContent(req.content().trim());
        a.setStatus(ArticleStatus.PENDING);
        a.setAuthor(author);
        return ArticleDto.from(articles.save(a));
    }

    @Transactional(readOnly = true)
    public List<ArticleDto> mine(User user) {
        return toDtos(articles.findByAuthorIdOrderByCreatedAtDesc(user.getId()));
    }

    @Transactional(readOnly = true)
    public List<ArticleDto> published() {
        return toDtos(articles.findByStatusOrderByPublishedAtDesc(ArticleStatus.APPROVED));
    }

    @Transactional(readOnly = true)
    public List<ArticleDto> reviewQueue(String statusParam) {
        String status = (statusParam == null || statusParam.isBlank() ? "PENDING" : statusParam).toUpperCase();
        if (status.equals("ALL")) {
            return toDtos(articles.findAllByOrderByCreatedAtAsc());
        }
        try {
            return toDtos(articles.findByStatusOrderByCreatedAtAsc(ArticleStatus.valueOf(status)));
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
        }
    }

    /** Business rule: an unapproved article is visible ONLY to its author and to admins. */
    @Transactional(readOnly = true)
    public ArticleDto get(Long id, User user) {
        Article a = articles.findById(id).orElseThrow(ArticleService::notFound);
        boolean owner = a.getAuthor().getId().equals(user.getId());
        boolean admin = user.getRole() == Role.ADMIN;
        if (a.getStatus() != ArticleStatus.APPROVED && !owner && !admin) {
            throw notFound(); // 404 so existence is not leaked
        }
        return ArticleDto.from(a);
    }

    /** CONTRIBUTOR (owner): edit and resubmit. Approved articles are locked. */
    public ArticleDto update(Long id, ArticleRequest req, User user) {
        Article a = articles.findById(id).orElseThrow(ArticleService::notFound);
        if (!a.getAuthor().getId().equals(user.getId())) throw notFound();
        if (a.getStatus() == ArticleStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Published articles cannot be edited");
        }
        a.setTitle(req.title().trim());
        a.setContent(req.content().trim());
        a.setStatus(ArticleStatus.PENDING); // any edit sends it back to the review queue
        a.setRejectionReason(null);
        a.setReviewedAt(null);
        a.setReviewedBy(null);
        return ArticleDto.from(articles.save(a));
    }

    /** ADMIN: only a PENDING article can be reviewed (and only once). */
    public ArticleDto approve(Long id, User admin) {
        Article a = pendingOrFail(id);
        Instant now = Instant.now();
        a.setStatus(ArticleStatus.APPROVED);
        a.setPublishedAt(now);
        a.setRejectionReason(null);
        a.setReviewedAt(now);
        a.setReviewedBy(admin);
        return ArticleDto.from(articles.saveAndFlush(a));
    }

    public ArticleDto reject(Long id, String reason, User admin) {
        Article a = pendingOrFail(id);
        String clean = reason == null ? "" : reason.trim();
        if (clean.length() > 500) clean = clean.substring(0, 500);
        a.setStatus(ArticleStatus.REJECTED);
        a.setRejectionReason(clean.isEmpty() ? null : clean);
        a.setReviewedAt(Instant.now());
        a.setReviewedBy(admin);
        return ArticleDto.from(articles.saveAndFlush(a));
    }

    private Article pendingOrFail(Long id) {
        Article a = articles.findById(id).orElseThrow(ArticleService::notFound);
        if (a.getStatus() != ArticleStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Article was already " + a.getStatus().name().toLowerCase());
        }
        return a;
    }
}
