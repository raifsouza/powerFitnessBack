package br.com.powerfitness.api.inventory;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MovimentacaoEstoqueRequest(
        @NotNull(message = "Variação é obrigatória") Long variacaoId,

        @NotBlank(message = "Tipo de movimentação é obrigatório") @Pattern(regexp = "ENTRADA|SAIDA|AJUSTE", message = "Tipo deve ser ENTRADA, SAIDA ou AJUSTE") String tipo,

        @Min(value = 1, message = "Quantidade deve ser maior que zero") int quantidade,

        @NotBlank(message = "Motivo é obrigatório") @Size(max = 255) String motivo) {
}