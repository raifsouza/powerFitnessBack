package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;

public record VariacaoResponse(
                Long id,
                String sku,
                String tamanho,
                String cor,
                String modelo,
                String numeracao,
                BigDecimal precoFinal,
                Integer estoqueDisponivel,
                Integer estoqueMinimo,
                boolean ativo) {
}
