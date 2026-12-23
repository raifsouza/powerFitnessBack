package br.com.powerfitness.api.admin.reports;

import java.time.LocalDate;
import java.util.List;

public record RelatorioProdutosSaidaResponse(
        LocalDate dataInicio,
        LocalDate dataFim,
        List<ProdutoSaidaItem> maisVendidos,
        List<ProdutoSaidaItem> menorSaida) {
}