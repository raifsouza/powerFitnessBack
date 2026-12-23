package br.com.powerfitness.api.payment.infinitepay;

import jakarta.validation.constraints.NotBlank;

public record ConfirmarRetornoInfinitePayRequest(
        @NotBlank String orderNsu,
        @NotBlank String transactionNsu,
        @NotBlank String slug,
        String receiptUrl,
        String captureMethod) {
}
