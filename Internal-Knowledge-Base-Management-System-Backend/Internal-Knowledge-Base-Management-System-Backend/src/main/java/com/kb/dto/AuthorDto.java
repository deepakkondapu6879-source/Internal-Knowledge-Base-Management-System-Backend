package com.kb.dto;

import com.kb.model.User;

// Only id + name are exposed: author emails / hashes are never leaked.
public record AuthorDto(Long id, String name) {
    public static AuthorDto from(User u) {
        return new AuthorDto(u.getId(), u.getName());
    }
}
