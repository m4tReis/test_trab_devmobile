package com.santosschein.app.data.remote.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Uma linha de GET /api/v1/admin/access-logs. Os campos *At trazem o instante em UTC (ISO 8601).
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public final class AccessLogDto {

    private Long userId;
    private String userName;
    private String device;
    private String loginAt;
    private String logoutAt;
    private String expiresAt;
    private String closedAt;
    private String status;
}
