package br.com.powerfitness.api.payment;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record IniciarPagamentoRequest(
        @NotNull(message = "Pedido é obrigatório") Long pedidoId,

        @NotBlank(message = "Método de pagamento é obrigatório") @Pattern(regexp = "PIX|CARTAO_CREDITO", message = "Método deve ser PIX ou CARTAO_CREDITO") String metodo,

        @Min(1) @Max(12) Integer parcelas,

        // Token gerado no frontend pelo gateway (nunca cartão cru ou CVV)
        String tokenCartao,

        @Size(max = 40) String cartaoBandeira,

        @Pattern(regexp = "\\d{4}", message = "Informe apenas os 4 últimos dígitos") String cartaoUltimosDigitos) {
}
