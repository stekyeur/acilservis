package com.hospital.service;

/**
 * Girdi Doğrulama Servisi
 *
 * Kullanıcı girdilerini doğrulayan ve sanitize eden yardımcı sınıf.
 * XSS, injection ve diğer güvenlik açıklarına karşı koruma sağlar.
 *
 * Temel işlevler:
 * - validateUsername: Kullanıcı adı doğrulama (uzunluk, karakter seti)
 * - validatePassword: Şifre doğrulama (minimum uzunluk)
 * - validateEmail: Email formatı doğrulama
 * - escapeHtml: XSS koruması için HTML escape
 * - validateNumericInput: Sayısal girdi doğrulama ve dönüştürme
 *
 * Tüm metodlar statik olup instance oluşturmadan kullanılabilir.
 */
public class ValidationService {

    private static final int MIN_USERNAME_LENGTH = 3;
    private static final int MAX_USERNAME_LENGTH = 50;
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MAX_PASSWORD_LENGTH = 100;

    public static ValidationResult validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return new ValidationResult(false, "Kullanıcı adı boş olamaz");
        }

        String trimmed = username.trim();

        if (trimmed.length() < MIN_USERNAME_LENGTH) {
            return new ValidationResult(false, "Kullanıcı adı en az " + MIN_USERNAME_LENGTH + " karakter olmalı");
        }

        if (trimmed.length() > MAX_USERNAME_LENGTH) {
            return new ValidationResult(false, "Kullanıcı adı en fazla " + MAX_USERNAME_LENGTH + " karakter olabilir");
        }

        if (!trimmed.matches("^[a-zA-Z0-9_]+$")) {
            return new ValidationResult(false, "Kullanıcı adı sadece harf, rakam ve alt çizgi içerebilir");
        }

        return new ValidationResult(true, null);
    }

    public static ValidationResult validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            return new ValidationResult(false, "Şifre boş olamaz");
        }

        if (password.length() < MIN_PASSWORD_LENGTH) {
            return new ValidationResult(false, "Şifre en az " + MIN_PASSWORD_LENGTH + " karakter olmalı");
        }

        if (password.length() > MAX_PASSWORD_LENGTH) {
            return new ValidationResult(false, "Şifre en fazla " + MAX_PASSWORD_LENGTH + " karakter olabilir");
        }

        return new ValidationResult(true, null);
    }

    public static String escapeHtml(String input) {
        if (input == null) {
            return null;
        }

        StringBuilder escaped = new StringBuilder(input.length());
        for (char c : input.toCharArray()) {
            switch (c) {
                case '<':
                    escaped.append("&lt;");
                    break;
                case '>':
                    escaped.append("&gt;");
                    break;
                case '&':
                    escaped.append("&amp;");
                    break;
                case '"':
                    escaped.append("&quot;");
                    break;
                case '\'':
                    escaped.append("&#x27;");
                    break;
                default:
                    escaped.append(c);
            }
        }
        return escaped.toString();
    }

    public static int validateNumericInput(String input, int defaultValue) {
        if (input == null || input.trim().isEmpty()) {
            return defaultValue;
        }

        try {
            return Integer.parseInt(input.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static int validateNumericInputInRange(String input, int min, int max, int defaultValue) {
        int value = validateNumericInput(input, defaultValue);
        if (value < min || value > max) {
            return defaultValue;
        }
        return value;
    }

    public static ValidationResult validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return new ValidationResult(false, "Email adresi boş olamaz");
        }

        String trimmed = email.trim();
        if (!trimmed.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            return new ValidationResult(false, "Geçersiz email formatı");
        }

        return new ValidationResult(true, null);
    }

    public static class ValidationResult {
        private final boolean valid;
        private final String errorMessage;

        public ValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }

        public boolean isValid() {
            return valid;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
