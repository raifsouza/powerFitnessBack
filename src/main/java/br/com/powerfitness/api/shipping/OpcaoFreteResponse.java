package br.com.powerfitness.api.shipping;

import java.math.BigDecimal;

public record OpcaoFreteResponse(
        String transportadora,
        String servico,
        int prazoDias,
        BigDecimal valor) {
}