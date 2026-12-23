package br.com.powerfitness.api.shipping;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

public record FreteCotacaoRequest(
        @NotBlank(message = "CEP de destino é obrigatório") @Pattern(regexp = "\\d{5}-?\\d{3}", message = "CEP inválido") String cepDestino,

        @NotEmpty(message = "Informe ao menos um item para cotação") List<@Valid FreteCotacaoItemRequest> itens) {
}