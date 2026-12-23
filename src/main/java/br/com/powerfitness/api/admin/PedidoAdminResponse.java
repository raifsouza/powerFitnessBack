package br.com.powerfitness.api.admin;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import br.com.powerfitness.api.order.PedidoItemResponse;

public record PedidoAdminResponse(
        Long id,
        String numeroPedido,
        String clienteNome,
        String statusPedido,
        String statusPagamento,
        BigDecimal subtotal,
        BigDecimal valorDesconto,
        BigDecimal valorFrete,
        BigDecimal valorTotal,
        String enderecoResumo,
        OffsetDateTime criadoEm,
        List<PedidoItemResponse> itens) {
}