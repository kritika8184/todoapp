package com.todo.application.auth.dto;

public record TokenResponse(String accessToken, String refreshToken, long expiresIn) {
}
