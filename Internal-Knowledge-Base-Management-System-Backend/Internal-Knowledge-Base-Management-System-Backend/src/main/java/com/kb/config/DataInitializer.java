package com.kb.config;

import com.kb.model.Article;
import com.kb.model.ArticleStatus;
import com.kb.model.Role;
import com.kb.model.User;
import com.kb.repository.ArticleRepository;
import com.kb.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Creates the first ADMIN (public registration only creates CONTRIBUTORS) and optional demo data. */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository users;
    private final ArticleRepository articles;
    private final PasswordEncoder encoder;

    @Value("${app.admin.name}") private String adminName;
    @Value("${app.admin.email}") private String adminEmail;
    @Value("${app.admin.password}") private String adminPassword;
    @Value("${app.seed-demo-data}") private boolean seedDemo;

    public DataInitializer(UserRepository users, ArticleRepository articles, PasswordEncoder encoder) {
        this.users = users;
        this.articles = articles;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        User admin = null;
        if (adminEmail != null && !adminEmail.isBlank() && adminPassword != null && !adminPassword.isBlank()) {
            String email = adminEmail.trim().toLowerCase();
            admin = users.findByEmail(email).orElseGet(() -> {
                User a = new User();
                a.setName(adminName);
                a.setEmail(email);
                a.setPasswordHash(encoder.encode(adminPassword));
                a.setRole(Role.ADMIN);
                log.info("Default admin created: {}", email);
                return users.save(a);
            });
        }

        if (seedDemo && articles.count() == 0) {
            User alice = users.findByEmail("contributor@kb.com").orElseGet(() -> {
                User u = new User();
                u.setName("Demo Contributor");
                u.setEmail("contributor@kb.com");
                u.setPasswordHash(encoder.encode("Contrib@123"));
                u.setRole(Role.CONTRIBUTOR);
                return users.save(u);
            });
            Instant now = Instant.now();

            Article a1 = new Article();
            a1.setTitle("How to request VPN access");
            a1.setContent("Raise a ticket on the IT portal, choose \"VPN Access\", add your manager as approver "
                    + "and wait for the confirmation email. Access is usually granted within one business day.");
            a1.setAuthor(alice);
            a1.setStatus(ArticleStatus.APPROVED);
            a1.setReviewedBy(admin);
            a1.setReviewedAt(now);
            a1.setPublishedAt(now);

            Article a2 = new Article();
            a2.setTitle("Onboarding checklist for new joiners");
            a2.setContent("1. Collect your laptop from IT. 2. Set up email and MFA. 3. Join the team chat "
                    + "channels. 4. Complete the security awareness course in your first week.");
            a2.setAuthor(alice);
            a2.setStatus(ArticleStatus.PENDING);

            Article a3 = new Article();
            a3.setTitle("My rough notes on deployments");
            a3.setContent("run the script and hope it works");
            a3.setAuthor(alice);
            a3.setStatus(ArticleStatus.REJECTED);
            a3.setRejectionReason("Too vague - please add the exact deployment steps and rollback plan.");
            a3.setReviewedBy(admin);
            a3.setReviewedAt(now);

            articles.save(a1);
            articles.save(a2);
            articles.save(a3);
            log.info("Demo data created. Contributor login: contributor@kb.com / Contrib@123");
        }
    }
}
