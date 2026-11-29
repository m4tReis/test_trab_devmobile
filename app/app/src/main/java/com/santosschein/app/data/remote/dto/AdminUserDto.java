package com.santosschein.app.data.remote.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public final class AdminUserDto {

    private Long id;
    private String name;
    private String email;
    private String role;
}
