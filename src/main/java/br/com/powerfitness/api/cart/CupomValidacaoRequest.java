package br.com.powerfitness.api.cart;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CupomValidacaoRequest(
        @NotBlank(message = "Código do cupom é obrigatório") String codigo,
        @NotNull(message = "Subtotal é obrigatório") @DecimalMin(value = "0.00", message = "Subtotal inválido") BigDecimal subtotal) {
}