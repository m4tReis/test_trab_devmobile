package com.santosschein.app.data.remote.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public final class AccessLogPageDto {

    private List<AccessLogDto> items;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
}
