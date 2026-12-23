package br.com.powerfitness.api.admin.users;

import java.time.OffsetDateTime;

public record AuditoriaLogResponse(
        Long id,
        OffsetDateTime dataHora,
        String atorEmail,
        String acao,
        String alvo,
        String detalhes) {
}