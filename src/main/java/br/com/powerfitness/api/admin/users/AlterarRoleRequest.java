package br.com.powerfitness.api.admin.users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AlterarRoleRequest(
        @NotBlank(message = "Perfil é obrigatório") @Pattern(regexp = "ADMIN|LOGISTICA|ATENDIMENTO_FINANCEIRO|CLIENTE", message = "Perfil inválido") String role) {
}