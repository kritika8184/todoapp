package com.todo.application.web;

public record ErrorResponse(int status, String code, String message) {
}
