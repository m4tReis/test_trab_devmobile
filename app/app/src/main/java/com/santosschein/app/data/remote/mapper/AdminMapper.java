package com.santosschein.app.data.remote.mapper;

import com.santosschein.app.data.remote.dto.AccessLogDto;
import com.santosschein.app.data.remote.dto.AccessLogPageDto;
import com.santosschein.app.data.remote.dto.AccessLogSummaryDto;
import com.santosschein.app.data.remote.dto.AdminUserDto;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessLogPage;
import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.domain.model.AccessSummary;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.model.UserRole;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Converte as respostas de /api/v1/admin para o dominio.
 */
public final class AdminMapper {

    public AccessLogPage toDomain(AccessLogPageDto dto) {
        List<AccessLog> items = new ArrayList<>();
        if (dto.getItems() != null) {
            for (AccessLogDto item : dto.getItems()) {
                items.add(toDomain(item));
            }
        }
        return new AccessLogPage(items, dto.getPage(), dto.getTotalElements(), dto.getTotalPages());
    }

    public AccessLog toDomain(AccessLogDto dto) {
        return new AccessLog(
                dto.getUserId() == null ? null : String.valueOf(dto.getUserId()),
                dto.getUserName(),
                blankToNull(dto.getDevice()),
                instant(dto.getLoginAt()),
                instant(dto.getLogoutAt()),
                instant(dto.getExpiresAt()),
                instant(dto.getClosedAt()),
                AccessLogStatus.from(dto.getStatus())
        );
    }

    public AccessSummary toDomain(AccessLogSummaryDto dto) {
        return new AccessSummary(
                dto.getTotal(),
                dto.getOpen(),
                dto.getLoggedOut(),
                dto.getExpired(),
                dto.getActiveUsers()
        );
    }

    public AdminUser toDomain(AdminUserDto dto) {
        return new AdminUser(
                dto.getId() == null ? null : String.valueOf(dto.getId()),
                dto.getName(),
                dto.getEmail(),
                UserRole.from(dto.getRole())
        );
    }

    private static Instant instant(String value) {
        return value == null || value.trim().isEmpty() ? null : Instant.parse(value.trim());
    }

    private static String blankToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
