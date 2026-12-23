package br.com.powerfitness.api.cart;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CupomRequest(
        @NotBlank(message = "Código é obrigatório") @Size(max = 40, message = "Código deve ter no máximo 40 caracteres") String codigo,

        @Size(max = 200, message = "Descrição deve ter no máximo 200 caracteres") String descricao,

        @NotBlank(message = "Tipo de desconto é obrigatório") @Pattern(regexp = "PERCENTUAL|VALOR_FIXO", message = "Tipo de desconto deve ser PERCENTUAL ou VALOR_FIXO") String tipoDesconto,

        @NotNull(message = "Valor do desconto é obrigatório") @DecimalMin(value = "0.01", message = "Valor do desconto deve ser maior que zero") BigDecimal valorDesconto,

        @DecimalMin(value = "0.00", message = "Valor mínimo do pedido não pode ser negativo") BigDecimal valorMinimoPedido,

        @Min(value = 1, message = "Uso máximo deve ser ao menos 1") Integer usoMaximo,

        OffsetDateTime validoDe,
        OffsetDateTime validoAte,
        Boolean ativo) {
}