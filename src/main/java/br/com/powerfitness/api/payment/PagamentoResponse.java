package br.com.powerfitness.api.payment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PagamentoResponse(
                Long id,
                String numeroPedido,
                String metodo,
                String gateway,
                String transacaoExternaId,
                String status,
                BigDecimal valor,
                int parcelas,
                String checkoutUrl,
                String pixQrCode,
                String pixCopiaCola,
                OffsetDateTime pixExpiraEm,
                String cartaoBandeira,
                String cartaoUltimosDigitos) {
}