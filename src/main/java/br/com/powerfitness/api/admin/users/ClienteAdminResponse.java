package br.com.powerfitness.api.admin.users;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ClienteAdminResponse(
                Long id,
                Long clienteId,
                String nome,
                String email,
                String cpf,
                String telefone,
                LocalDate dataNascimento,
                boolean consentimentoLgpd,
                OffsetDateTime consentimentoLgpdEm,
                String tipoUsuario,
                boolean ativo,
                boolean bloqueado,
                OffsetDateTime ultimoAcesso,
                OffsetDateTime criadoEm,
                long pedidos,
                double ltv) {
}