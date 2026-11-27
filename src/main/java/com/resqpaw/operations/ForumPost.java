package com.resqpaw.operations;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "forum_posts")
public class ForumPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "author_email", nullable = false, length = 254)
    private String authorEmail;

    @Column(name = "author_name", nullable = false, length = 80)
    private String authorName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ForumCategory category;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 4000)
    private String body;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ForumReply> replies = new ArrayList<>();

    protected ForumPost() {
    }

    public ForumPost(String authorEmail, String authorName, ForumCategory category, String title, String body) {
        this.authorEmail = authorEmail;
        this.authorName = authorName;
        this.category = category;
        this.title = title;
        this.body = body;
    }

    @PrePersist
    void setCreatedAt() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public String getAuthorEmail() { return authorEmail; }
    public String getAuthorName() { return authorName; }
    public ForumCategory getCategory() { return category; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
    public List<ForumReply> getReplies() { return replies; }

    public void addReply(ForumReply reply) {
        replies.add(reply);
    }
}
