package br.com.powerfitness.api.cart;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CarrinhoItemRequest(
        @NotNull(message = "Variação é obrigatória") Long variacaoId,

        @Min(value = 1, message = "Quantidade mínima é 1") int quantidade) {
}