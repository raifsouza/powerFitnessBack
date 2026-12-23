package br.com.powerfitness.api.shipping;

import java.time.OffsetDateTime;

public record RastreamentoResponse(
        String numeroPedido,
        String transportadora,
        String servico,
        String codigoRastreio,
        String urlRastreio,
        String statusEnvio,
        OffsetDateTime postadoEm,
        OffsetDateTime entregueEm) {
}