package br.com.santosschein.complexo.interfaces.dto.response;

import java.time.LocalDate;

/**
 * Dados do proprio usuario autenticado.
 *
 * @param role CLIENTE ou ADMIN. O app usa esse valor so para escolher a area exibida
 *             (cliente ou administrador); a permissao continua sendo verificada no servidor.
 */
public record UserProfileResponse(
        String id,
        String firstName,
        String lastName,
        LocalDate birthDate,
        String document,
        String email,
        String role
) {
}
