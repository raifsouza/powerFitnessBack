package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProdutoCriarRequest(
        @NotNull(message = "Categoria é obrigatória") Long categoriaId,

        @NotBlank(message = "Nome do produto é obrigatório") @Size(max = 180) String nome,

        @NotBlank(message = "Slug é obrigatório") @Size(max = 200) String slug,

        String descricao,

        @NotBlank(message = "Marca é obrigatória") @Size(max = 100) String marca,

        @NotBlank(message = "SKU base é obrigatório") @Size(max = 60) String skuBase,

        @Size(max = 60) String codigoReferencia,

        @NotNull(message = "Preço de venda é obrigatório") @DecimalMin(value = "0.0", message = "Preço de venda não pode ser negativo") BigDecimal precoVenda,

        @DecimalMin(value = "0.0", message = "Preço promocional não pode ser negativo") BigDecimal precoPromocional,

        Boolean ativo,
        Boolean destaqueHome,
        List<String> imagensUrls,
        List<@Valid VariacaoRequest> variacoes) {
}