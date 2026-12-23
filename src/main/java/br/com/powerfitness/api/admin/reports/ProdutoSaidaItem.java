package br.com.powerfitness.api.admin.reports;

import java.math.BigDecimal;

public record ProdutoSaidaItem(
        Long produtoId,
        Long variacaoId,
        String sku,
        String nomeProduto,
        String marca,
        long quantidadeVendida,
        BigDecimal receitaGerada,
        int estoqueDisponivelAtual) {
}