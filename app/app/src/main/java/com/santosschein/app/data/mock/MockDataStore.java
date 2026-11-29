package com.santosschein.app.data.mock;

import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.domain.model.Reservation;
import com.santosschein.app.domain.model.ReservationSlot;
import com.santosschein.app.domain.model.ReservationStatus;
import com.santosschein.app.domain.model.User;
import com.santosschein.app.domain.model.UserRole;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MockDataStore {

    public static final String VALID_EMAIL = "usuario@teste.com";
    public static final String VALID_PASSWORD = "123456";
    /** Conta de demonstracao com perfil ADMIN (area administrativa no modo mock). */
    public static final String ADMIN_EMAIL = "admin@teste.com";
    public static final String ADMIN_PASSWORD = "123456";
    public static final String MOCK_TOKEN = "mock-jwt-token";
    /** Aparelho registrado no historico para os logins feitos no proprio app (modo mock). */
    public static final String CURRENT_DEVICE = "Este aparelho";
    static final Duration SESSION_VALIDITY = Duration.ofHours(1);

    private final List<User> users = new ArrayList<>();
    /** Senhas das contas criadas no cadastro simulado (e-mail em minusculas -> senha). */
    private final Map<String, String> passwordsByEmail = new HashMap<>();
    private final List<Reservation> upcomingReservations = new ArrayList<>();
    private final List<Reservation> pastReservations = new ArrayList<>();
    private final Map<LocalDate, List<ReservationSlot>> slotsByDate = new HashMap<>();
    /** Historico de acessos (acesso_usuario), na ordem em que os logins aconteceram. */
    private final List<AccessLog> accessLogs = new ArrayList<>();

    private User currentUser;
    private int currentSessionIndex = -1;

    public MockDataStore() {
        this(Instant.now());
    }

    MockDataStore(Instant now) {
        User defaultUser = new User(
                "user_123",
                "Usuario",
                "Teste",
                LocalDate.of(1995, 4, 20),
                "12345678900",
                VALID_EMAIL
        );
        users.add(defaultUser);
        passwordsByEmail.put(VALID_EMAIL, VALID_PASSWORD);

        User admin = new User(
                "user_admin",
                "Admin",
                "Complexo",
                LocalDate.of(1990, 1, 15),
                "10000000001",
                ADMIN_EMAIL,
                UserRole.ADMIN
        );
        users.add(admin);
        passwordsByEmail.put(ADMIN_EMAIL, ADMIN_PASSWORD);

        User ana = client("user_ana", "Ana", "Silva", "31415926535", "ana.silva@exemplo.com");
        User bruno = client("user_bruno", "Bruno", "Souza", "27182818284", "bruno.souza@exemplo.com");
        User carla = client("user_carla", "Carla", "Mendes", "16180339887", "carla.mendes@exemplo.com");
        User diego = client("user_diego", "Diego", "Rocha", "14142135623", "diego.rocha@exemplo.com");

        seedAccessLogs(now, defaultUser, admin, ana, bruno, carla, diego);

        LocalDate firstDate = LocalDate.now().plusDays(7);
        LocalDate secondDate = firstDate.plusDays(1);
        LocalDate thirdDate = firstDate.plusDays(3);

        addSlots(firstDate);
        addSlots(secondDate);
        addSlots(thirdDate);

        upcomingReservations.add(new Reservation(
                "res_123",
                "Campo 1",
                firstDate,
                LocalTime.of(19, 0),
                LocalTime.of(20, 0),
                new BigDecimal("150.00"),
                ReservationStatus.ACTIVE
        ));

        pastReservations.add(new Reservation(
                "res_001",
                "Campo 2",
                LocalDate.now().minusDays(7),
                LocalTime.of(18, 0),
                LocalTime.of(19, 0),
                new BigDecimal("150.00"),
                ReservationStatus.COMPLETED
        ));
    }

    public List<User> getUsers() {
        return users;
    }

    public User getDefaultUser() {
        return users.get(0);
    }

    public User findUserByEmail(String email) {
        if (email == null) {
            return null;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        for (User user : users) {
            if (user.getEmail().equalsIgnoreCase(normalized)) {
                return user;
            }
        }
        return null;
    }

    /**
     * Conta do ultimo login no modo mock; sem login, a conta de demonstracao do cliente.
     */
    public synchronized User getCurrentUser() {
        return currentUser != null ? currentUser : getDefaultUser();
    }

    public synchronized void setCurrentUser(User user) {
        currentUser = user;
    }

    public Map<String, String> getPasswordsByEmail() {
        return passwordsByEmail;
    }

    public List<Reservation> getUpcomingReservations() {
        return upcomingReservations;
    }

    public List<Reservation> getPastReservations() {
        return pastReservations;
    }

    public Map<LocalDate, List<ReservationSlot>> getSlotsByDate() {
        return slotsByDate;
    }

    public void clearUpcomingReservations() {
        upcomingReservations.clear();
    }

    /**
     * Login no modo mock: registra um novo acesso em aberto, como o servidor faria.
     */
    public synchronized void startSession(User user, String device, Instant now) {
        currentUser = user;
        accessLogs.add(new AccessLog(
                user.getId(),
                user.getFullName(),
                device,
                now,
                null,
                now.plus(SESSION_VALIDITY),
                null,
                AccessLogStatus.EM_ABERTO
        ));
        currentSessionIndex = accessLogs.size() - 1;
    }

    /**
     * Logout no modo mock: confirma a saida do acesso atual (se ainda estiver aberto).
     */
    public synchronized void endCurrentSession(Instant now) {
        if (currentSessionIndex >= 0 && currentSessionIndex < accessLogs.size()) {
            AccessLog session = accessLogs.get(currentSessionIndex);
            if (session.getStatus() == AccessLogStatus.EM_ABERTO && session.getExpiresAt().isAfter(now)) {
                accessLogs.set(currentSessionIndex, loggedOut(session, now));
            }
        }
        currentSessionIndex = -1;
        currentUser = null;
    }

    /**
     * Copia do historico, encerrando antes como expiradas as sessoes vencidas (como a API).
     */
    public synchronized List<AccessLog> snapshotAccessLogs(Instant now) {
        for (int i = 0; i < accessLogs.size(); i++) {
            AccessLog log = accessLogs.get(i);
            if (log.getStatus() == AccessLogStatus.EM_ABERTO && !log.getExpiresAt().isAfter(now)) {
                accessLogs.set(i, expired(log));
            }
        }
        return new ArrayList<>(accessLogs);
    }

    private User client(String id, String firstName, String lastName, String document, String email) {
        User user = new User(id, firstName, lastName, LocalDate.of(1996, 3, 8), document, email);
        users.add(user);
        return user;
    }

    private void seedAccessLogs(
            Instant now,
            User defaultUser,
            User admin,
            User ana,
            User bruno,
            User carla,
            User diego
    ) {
        // Exemplo da Parte 3: a mesma conta em dois aparelhos, com sessoes independentes.
        addLoggedOut(ana, "Android A", now.minus(Duration.ofMinutes(50)), Duration.ofMinutes(30));
        addOpen(ana, "Android B", now.minus(Duration.ofMinutes(40)));
        addExpired(bruno, "Moto G84", now.minus(Duration.ofHours(3)));
        addLoggedOut(carla, "Galaxy A54", now.minus(Duration.ofHours(26)), Duration.ofMinutes(45));
        addExpired(diego, "Pixel 8", now.minus(Duration.ofHours(49)));
        addLoggedOut(defaultUser, "Android A", now.minus(Duration.ofHours(72)), Duration.ofMinutes(30));
        addLoggedOut(ana, "Android A", now.minus(Duration.ofHours(97)), Duration.ofMinutes(50));
        addLoggedOut(admin, "Moto Edge 40", now.minus(Duration.ofHours(120)), Duration.ofMinutes(25));
        addLoggedOut(bruno, "Moto G84", now.minus(Duration.ofHours(141)), Duration.ofMinutes(40));
        addExpired(carla, "Galaxy A54", now.minus(Duration.ofDays(9)));
        addLoggedOut(diego, null, now.minus(Duration.ofDays(12)), Duration.ofMinutes(15));
        addExpired(defaultUser, "Android B", now.minus(Duration.ofDays(20)));
        accessLogs.sort((first, second) -> first.getLoginAt().compareTo(second.getLoginAt()));
    }

    private void addOpen(User user, String device, Instant loginAt) {
        accessLogs.add(new AccessLog(
                user.getId(), user.getFullName(), device, loginAt, null,
                loginAt.plus(SESSION_VALIDITY), null, AccessLogStatus.EM_ABERTO
        ));
    }

    private void addLoggedOut(User user, String device, Instant loginAt, Duration duration) {
        AccessLog open = new AccessLog(
                user.getId(), user.getFullName(), device, loginAt, null,
                loginAt.plus(SESSION_VALIDITY), null, AccessLogStatus.EM_ABERTO
        );
        accessLogs.add(loggedOut(open, loginAt.plus(duration)));
    }

    private void addExpired(User user, String device, Instant loginAt) {
        AccessLog open = new AccessLog(
                user.getId(), user.getFullName(), device, loginAt, null,
                loginAt.plus(SESSION_VALIDITY), null, AccessLogStatus.EM_ABERTO
        );
        accessLogs.add(expired(open));
    }

    private static AccessLog loggedOut(AccessLog session, Instant logoutAt) {
        return new AccessLog(
                session.getUserId(), session.getUserName(), session.getDevice(), session.getLoginAt(),
                logoutAt, session.getExpiresAt(), logoutAt, AccessLogStatus.LOGOUT
        );
    }

    private static AccessLog expired(AccessLog session) {
        return new AccessLog(
                session.getUserId(), session.getUserName(), session.getDevice(), session.getLoginAt(),
                null, session.getExpiresAt(), session.getExpiresAt(), AccessLogStatus.EXPIRADA
        );
    }

    private void addSlots(LocalDate date) {
        List<ReservationSlot> slots = new ArrayList<>();
        slots.add(new ReservationSlot("slot_1", LocalTime.of(18, 0), LocalTime.of(19, 0), new BigDecimal("150.00")));
        slots.add(new ReservationSlot("slot_2", LocalTime.of(19, 0), LocalTime.of(20, 0), new BigDecimal("150.00")));
        slots.add(new ReservationSlot("slot_3", LocalTime.of(20, 0), LocalTime.of(21, 0), new BigDecimal("150.00")));
        slotsByDate.put(date, slots);
    }
}
