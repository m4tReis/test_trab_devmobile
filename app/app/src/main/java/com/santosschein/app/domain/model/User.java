package com.santosschein.app.domain.model;

import lombok.Getter;

import java.time.LocalDate;

@Getter
public final class User {

    private final String id;
    private final String firstName;
    private final String lastName;
    private final LocalDate birthDate;
    private final String document;
    private final String email;
    private final UserRole role;

    /**
     * Conta de cliente (perfil padrao).
     */
    public User(String id, String firstName, String lastName, LocalDate birthDate, String document, String email) {
        this(id, firstName, lastName, birthDate, document, email, UserRole.CLIENTE);
    }

    public User(
            String id,
            String firstName,
            String lastName,
            LocalDate birthDate,
            String document,
            String email,
            UserRole role
    ) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthDate = birthDate;
        this.document = document;
        this.email = email;
        this.role = role != null ? role : UserRole.CLIENTE;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public String getFullName() {
        String first = firstName == null ? "" : firstName.trim();
        String last = lastName == null ? "" : lastName.trim();
        return (first + " " + last).trim();
    }
}
