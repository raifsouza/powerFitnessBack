package br.com.powerfitness.api.admin.reports;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RelatorioVendasResponse(
        LocalDate dataInicio,
        LocalDate dataFim,
        long totalPedidos,
        long totalPedidosPagos,
        BigDecimal faturamentoTotal,
        BigDecimal ticketMedio,
        long pagamentosAprovados,
        long pagamentosRecusadosOuEstornados,
        List<VendasPeriodoItem> serieDiaria) {
}