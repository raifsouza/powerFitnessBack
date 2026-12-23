package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record ProdutoCadastroRequest(
        Long categoriaId,
        String categoriaNome,
        @NotBlank(message = "Nome do produto é obrigatório") String nome,
        String slug,
        String descricao,
        @NotBlank(message = "Marca é obrigatória") String marca,
        @NotBlank(message = "SKU base é obrigatório") String skuBase,
        String codigoReferencia,
        @NotNull(message = "Preço de venda é obrigatório") @DecimalMin(value = "0.01", message = "Preço de venda deve ser maior que zero") BigDecimal precoVenda,
        BigDecimal precoPromocional,
        Boolean ativo,
        Boolean destaqueHome,
        List<String> imagens,
        @NotEmpty(message = "Informe ao menos uma variação") @Valid List<VariacaoCadastroItem> variacoes) {

    public record VariacaoCadastroItem(
            @NotBlank(message = "SKU da variação é obrigatório") String sku,
            @NotBlank(message = "Cor é obrigatória") String cor,
            String tamanho,
            String numeracao,
            String modelo,
            BigDecimal precoAdicional,
            BigDecimal precoOverride,
            Integer pesoGramas,
            Integer alturaCm,
            Integer larguraCm,
            Integer comprimentoCm,
            Integer estoqueInicial,
            Integer estoqueMinimo,
            Boolean ativo) {
    }
}