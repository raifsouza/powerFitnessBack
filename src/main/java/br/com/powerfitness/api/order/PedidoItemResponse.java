package br.com.powerfitness.api.order;

import java.math.BigDecimal;

public record PedidoItemResponse(
        Long variacaoId,
        String nomeProduto,
        String skuVariacao,
        String descricaoVariacao,
        BigDecimal precoUnitario,
        int quantidade,
        BigDecimal valorTotalItem) {
}
