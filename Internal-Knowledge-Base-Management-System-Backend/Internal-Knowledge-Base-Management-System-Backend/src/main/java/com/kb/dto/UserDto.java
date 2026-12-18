package com.kb.dto;

import com.kb.model.Role;
import com.kb.model.User;

public record UserDto(Long id, String name, String email, Role role) {
    public static UserDto from(User u) {
        return new UserDto(u.getId(), u.getName(), u.getEmail(), u.getRole());
    }
}
