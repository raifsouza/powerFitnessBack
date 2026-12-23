package br.com.powerfitness.api.admin;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;

record RegistrarRastreioRequest(
        @NotBlank String transportadora,
        @NotBlank String servico,
        int prazoDias,
        BigDecimal valorFrete,
        @NotBlank String codigoRastreio,
        String urlRastreio) {
}
