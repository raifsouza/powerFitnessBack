package br.com.powerfitness.api.admin.reports;

import java.math.BigDecimal;

public record CancelamentoPedidoItem(
        Long pedidoId,
        String numeroPedido,
        String statusPedido,
        String statusPagamento,
        BigDecimal valorTotal,
        String criadoEm) {
}