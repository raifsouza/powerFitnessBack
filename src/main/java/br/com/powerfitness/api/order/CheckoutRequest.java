package br.com.powerfitness.api.order;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(
        @NotNull(message = "Endereço de entrega é obrigatório") Long enderecoId,

        @NotNull(message = "Valor do frete cotado é obrigatório") @DecimalMin(value = "0.0") BigDecimal valorFrete) {
}