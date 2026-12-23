package br.com.powerfitness.api.cart;

import java.math.BigDecimal;

public record CupomValidacaoResponse(
        String codigo,
        String descricao,
        String tipoDesconto,
        BigDecimal valorDesconto,
        BigDecimal valorCalculadoDesconto) {
}