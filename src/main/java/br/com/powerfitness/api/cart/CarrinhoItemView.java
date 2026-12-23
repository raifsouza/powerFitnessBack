package br.com.powerfitness.api.cart;

import java.math.BigDecimal;

public record CarrinhoItemView(
        Long variacaoId,
        String sku,
        String nomeProduto,
        String descricaoVariacao,
        int quantidade,
        BigDecimal precoUnitario,
        BigDecimal totalItem) {
}