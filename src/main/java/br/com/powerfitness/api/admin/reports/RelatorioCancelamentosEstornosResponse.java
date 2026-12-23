package br.com.powerfitness.api.admin.reports;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RelatorioCancelamentosEstornosResponse(
        LocalDate dataInicio,
        LocalDate dataFim,
        long quantidadePedidosCanceladosOuDevolvidos,
        BigDecimal valorPedidosCanceladosOuDevolvidos,
        long quantidadePagamentosRecusadosCanceladosEstornados,
        BigDecimal valorPagamentosRecusadosCanceladosEstornados,
        List<CancelamentoPedidoItem> pedidos,
        List<EstornoPagamentoItem> pagamentos) {
}