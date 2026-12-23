package br.com.powerfitness.api.admin.reports;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VendasPeriodoItem(
        LocalDate data,
        long totalPedidos,
        long pedidosPagos,
        BigDecimal faturamentoBruto,
        BigDecimal descontos,
        BigDecimal fretes,
        BigDecimal faturamentoTotal,
        long pagamentosAprovados,
        long pagamentosRecusadosOuEstornados) {
}