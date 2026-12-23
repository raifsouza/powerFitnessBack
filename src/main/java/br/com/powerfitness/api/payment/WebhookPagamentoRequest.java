package br.com.powerfitness.api.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record WebhookPagamentoRequest(
        @NotBlank(message = "ID do evento é obrigatório") String eventoId,

        @NotBlank(message = "ID da transação externa é obrigatório") String transacaoExternaId,

        @NotBlank(message = "Tipo de evento é obrigatório") String tipoEvento,

        @NotBlank(message = "Novo status é obrigatório") @Pattern(regexp = "PENDENTE|AUTORIZADO|APROVADO|RECUSADO|CANCELADO|ESTORNADO|EXPIRADO") String novoStatus,

        String resumo) {
}