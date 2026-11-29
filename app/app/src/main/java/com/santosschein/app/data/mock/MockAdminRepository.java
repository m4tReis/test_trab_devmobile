package com.santosschein.app.data.mock;

import com.santosschein.app.core.util.Result;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogPage;
import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.domain.model.AccessSummary;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.model.User;
import com.santosschein.app.domain.repository.AdminRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Area administrativa sem backend: aplica sobre o historico em memoria as mesmas regras da API
 * (periodo em America/Sao_Paulo, filtros, mais recentes primeiro e paginacao).
 */
public final class MockAdminRepository implements AdminRepository {

    private static final ZoneId DISPLAY_ZONE = ZoneId.of("America/Sao_Paulo");

    private final MockDataStore dataStore;

    public MockAdminRepository(MockDataStore dataStore) {
        this.dataStore = dataStore;
    }

    @Override
    public Result<AccessLogPage> getAccessLogs(AccessLogFilter filter, int page, int size) {
        List<AccessLog> matching = new ArrayList<>();
        for (AccessLog log : dataStore.snapshotAccessLogs(Instant.now())) {
            if (inPeriod(log, filter.getFrom(), filter.getTo())
                    && (filter.getUserId() == null || filter.getUserId().equals(log.getUserId()))
                    && (filter.getStatus() == null || filter.getStatus() == log.getStatus())) {
                matching.add(log);
            }
        }
        matching.sort((first, second) -> second.getLoginAt().compareTo(first.getLoginAt()));

        int pageSize = Math.max(size, 1);
        int start = Math.max(page, 0) * pageSize;
        int end = Math.min(start + pageSize, matching.size());
        List<AccessLog> items = start < matching.size()
                ? new ArrayList<>(matching.subList(start, end))
                : Collections.emptyList();
        int totalPages = (matching.size() + pageSize - 1) / pageSize;
        return Result.success(new AccessLogPage(items, Math.max(page, 0), matching.size(), totalPages));
    }

    @Override
    public Result<AccessSummary> getAccessSummary(LocalDate from, LocalDate to) {
        long total = 0;
        long open = 0;
        long loggedOut = 0;
        long expired = 0;
        Set<String> users = new HashSet<>();
        for (AccessLog log : dataStore.snapshotAccessLogs(Instant.now())) {
            if (!inPeriod(log, from, to)) {
                continue;
            }
            total++;
            users.add(log.getUserId());
            if (log.getStatus() == AccessLogStatus.EM_ABERTO) {
                open++;
            } else if (log.getStatus() == AccessLogStatus.LOGOUT) {
                loggedOut++;
            } else {
                expired++;
            }
        }
        return Result.success(new AccessSummary(total, open, loggedOut, expired, users.size()));
    }

    @Override
    public Result<List<AdminUser>> getUsers() {
        List<AdminUser> users = new ArrayList<>();
        for (User user : dataStore.getUsers()) {
            users.add(new AdminUser(user.getId(), user.getFullName(), user.getEmail(), user.getRole()));
        }
        users.sort((first, second) -> first.getName().compareToIgnoreCase(second.getName()));
        return Result.success(users);
    }

    private static boolean inPeriod(AccessLog log, LocalDate from, LocalDate to) {
        LocalDate loginDate = log.getLoginAt().atZone(DISPLAY_ZONE).toLocalDate();
        return (from == null || !loginDate.isBefore(from)) && (to == null || !loginDate.isAfter(to));
    }
}
