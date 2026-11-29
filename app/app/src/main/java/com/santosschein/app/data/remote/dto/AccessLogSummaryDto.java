package com.santosschein.app.data.remote.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public final class AccessLogSummaryDto {

    private long total;
    private long open;
    private long loggedOut;
    private long expired;
    private long activeUsers;
}
