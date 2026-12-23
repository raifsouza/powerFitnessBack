package br.com.powerfitness.api.shipping;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record FreteCotacaoItemRequest(
        @NotNull(message = "ID da variação é obrigatório") Long variacaoId,

        @Min(value = 1, message = "Quantidade mínima é 1") int quantidade) {
}