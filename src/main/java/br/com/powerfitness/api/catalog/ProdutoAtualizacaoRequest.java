package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;

public record ProdutoAtualizacaoRequest(
                String nome,
                String descricao,
                String marca,
                BigDecimal precoVenda,
                BigDecimal precoPromocional,
                Boolean ativo,
                Boolean destaqueHome,
                Boolean capaHome) {
}