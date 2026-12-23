package br.com.powerfitness.api.admin;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record DashboardResumoResponse(
                long totalPedidos,
                long pedidosPagos,
                BigDecimal faturamento,
                BigDecimal ticketMedio,
                long estoqueBaixo,
                Map<String, Long> porStatus,
                BigDecimal faturamentoDia,
                long pedidosAprovadosHoje,
                double variacaoDiaPct,
                BigDecimal faturamentoMes,
                BigDecimal metaMensal,
                double variacaoMesPct,
                long quantidadePedidosMes,
                Map<String, Long> statusPedidos,
                List<VendaDiaResponse> evolucao7Dias,
                List<ProdutoMaisVendidoResponse> maisVendidos,
                List<AlertaReposicaoResponse> alertas) {
        public record VendaDiaResponse(String dia, BigDecimal valor) {
        }

        public record ProdutoMaisVendidoResponse(int posicao, String nome, long quantidade, BigDecimal receita) {
        }

        public record AlertaReposicaoResponse(
                        Long variacaoId,
                        String sku,
                        String produto,
                        String variacao,
                        String statusTexto,
                        boolean semEstoque) {
        }
}