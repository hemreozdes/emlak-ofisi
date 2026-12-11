package com.hemreozdes.emlak_ofisi.identity;

import org.springframework.core.env.Environment;

import java.util.ArrayList;
import java.util.List;

/**
 * İlk yöneticinin ortam değişkenlerinden okunan bilgileri. Yalnızca açılışta, yalnızca hiç ADMIN yokken kullanılır.
 * toString maskeli: şifre ve kişisel veri yanlışlıkla loglanırsa görünmesin.
 */
record AdminSettings(String username, String password, String firstName, String lastName, String email) {

    static final String USERNAME = "ADMIN_USERNAME";
    static final String PASSWORD = "ADMIN_PASSWORD";
    static final String FIRST_NAME = "ADMIN_FIRST_NAME";
    static final String LAST_NAME = "ADMIN_LAST_NAME";
    static final String EMAIL = "ADMIN_EMAIL";

    /** Değerleri Spring ortamından okur (gerçek ortam değişkenleri veya .env; DB_* ile aynı kaynak). */
    static AdminSettings from(Environment environment) {
        return new AdminSettings(
                environment.getProperty(USERNAME),
                environment.getProperty(PASSWORD),
                environment.getProperty(FIRST_NAME),
                environment.getProperty(LAST_NAME),
                environment.getProperty(EMAIL));
    }

    /** Boş veya tanımsız değişkenlerin ADLARI (değerler değil). */
    List<String> missingVariables() {
        List<String> missing = new ArrayList<>();
        addIfBlank(missing, USERNAME, username);
        addIfBlank(missing, PASSWORD, password);
        addIfBlank(missing, FIRST_NAME, firstName);
        addIfBlank(missing, LAST_NAME, lastName);
        addIfBlank(missing, EMAIL, email);
        return missing;
    }

    /**
     * Değeri tırnak veya köşeli parantez içine alınmış değişkenlerin ADLARI.
     * Eski projenin bilinen riski: ADMIN_PASSWORD="abc" yazılınca şifre tırnaklarıyla birlikte kaydediliyordu
     * ve yalnızca ilk açılışta yazıldığı için hata kalıcı oluyordu.
     */
    List<String> wrappedVariables() {
        List<String> wrapped = new ArrayList<>();
        addIfWrapped(wrapped, USERNAME, username);
        addIfWrapped(wrapped, PASSWORD, password);
        addIfWrapped(wrapped, FIRST_NAME, firstName);
        addIfWrapped(wrapped, LAST_NAME, lastName);
        addIfWrapped(wrapped, EMAIL, email);
        return wrapped;
    }

    private static void addIfBlank(List<String> target, String name, String value) {
        if (value == null || value.isBlank()) {
            target.add(name);
        }
    }

    private static void addIfWrapped(List<String> target, String name, String value) {
        if (value == null || value.length() < 2) {
            return;
        }
        String trimmed = value.trim();
        char first = trimmed.charAt(0);
        char last = trimmed.charAt(trimmed.length() - 1);
        boolean quoted = (first == '"' && last == '"') || (first == '\'' && last == '\'');
        boolean bracketed = first == '[' && last == ']';
        if (quoted || bracketed) {
            target.add(name);
        }
    }

    @Override
    public String toString() {
        return "AdminSettings[gizlendi]";
    }
}