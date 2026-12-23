package br.com.powerfitness.api.admin.users;

import java.time.OffsetDateTime;

public record UsuarioAdminResponse(
        Long id,
        String nome,
        String email,
        String role,
        boolean ativo,
        OffsetDateTime ultimoAcesso) {
}