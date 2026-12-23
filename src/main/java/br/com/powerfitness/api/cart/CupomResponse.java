package br.com.powerfitness.api.cart;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CupomResponse(
        Long id,
        String codigo,
        String descricao,
        String tipoDesconto,
        BigDecimal valorDesconto,
        BigDecimal valorMinimoPedido,
        Integer usoMaximo,
        int quantidadeUtilizada,
        OffsetDateTime validoDe,
        OffsetDateTime validoAte,
        boolean ativo) {
    public static CupomResponse fromEntity(Cupom cupom) {
        return new CupomResponse(
                cupom.getId(),
                cupom.getCodigo(),
                cupom.getDescricao(),
                cupom.getTipoDesconto(),
                cupom.getValorDesconto(),
                cupom.getValorMinimoPedido(),
                cupom.getUsoMaximo(),
                cupom.getQuantidadeUtilizada(),
                cupom.getValidoDe(),
                cupom.getValidoAte(),
                cupom.isAtivo());
    }
}