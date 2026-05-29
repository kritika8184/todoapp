package com.todo.application.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public final class PasswordHashGenerator {

    public static void main(String[] args) {
        System.out.println(new BCryptPasswordEncoder().encode(args.length > 0 ? args[0] : "Password123!"));
    }

    private PasswordHashGenerator() {
    }
}
