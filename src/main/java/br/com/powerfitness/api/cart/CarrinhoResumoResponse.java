package br.com.powerfitness.api.cart;

import java.math.BigDecimal;
import java.util.List;

public record CarrinhoResumoResponse(
        Long carrinhoId,
        String cupomAplicado,
        BigDecimal subtotal,
        BigDecimal desconto,
        BigDecimal totalSemFrete,
        List<CarrinhoItemView> itens) {
}