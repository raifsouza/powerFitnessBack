package br.com.powerfitness.api.admin.reports;

import java.math.BigDecimal;

public record EstornoPagamentoItem(
        Long pagamentoId,
        String numeroPedido,
        String metodo,
        String status,
        BigDecimal valor,
        String transacaoExternaId) {
}