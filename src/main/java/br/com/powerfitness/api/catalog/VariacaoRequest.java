package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record VariacaoRequest(
        @NotBlank(message = "SKU da variação é obrigatório") @Size(max = 80) String sku,

        @Size(max = 30) String tamanho,

        @Size(max = 50) String cor,

        @Size(max = 80) String modelo,

        @Size(max = 30) String numeracao,

        @DecimalMin(value = "0.0", message = "Preço adicional não pode ser negativo") BigDecimal precoAdicional,

        @DecimalMin(value = "0.0", message = "Preço promocional/override não pode ser negativo") BigDecimal precoOverride,

        @Positive Integer pesoGramas,

        @Positive Integer alturaCm,

        @Positive Integer larguraCm,

        @Positive Integer comprimentoCm,

        @Min(0) Integer estoqueInicial,

        @Min(0) Integer estoqueMinimo,

        Boolean ativo) {
}