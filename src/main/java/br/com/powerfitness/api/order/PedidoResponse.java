package br.com.powerfitness.api.order;

import java.math.BigDecimal;
import java.util.List;

public record PedidoResponse(
        Long id,
        String numeroPedido,
        String statusPedido,
        String statusPagamento,
        BigDecimal subtotal,
        BigDecimal valorDesconto,
        BigDecimal valorFrete,
        BigDecimal valorTotal,
        String enderecoResumo,
        List<PedidoItemResponse> itens) {
}
