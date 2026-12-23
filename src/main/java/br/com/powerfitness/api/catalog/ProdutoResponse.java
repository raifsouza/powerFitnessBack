package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;
import java.util.List;

public record ProdutoResponse(
                Long id,
                Long categoriaId,
                String categoriaNome,
                String nome,
                String slug,
                String descricao,
                String marca,
                String skuBase,
                String codigoReferencia,
                BigDecimal precoVenda,
                BigDecimal precoPromocional,
                boolean ativo,
                boolean destaqueHome,
                boolean capaHome,
                List<String> imagens,
                List<VariacaoResponse> variacoes) {
}