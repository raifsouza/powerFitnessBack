package br.com.powerfitness.api.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

record AtualizarStatusPedidoRequest(
        @NotBlank @Pattern(regexp = "AGUARDANDO_PAGAMENTO|PAGO|EM_SEPARACAO|ENVIADO|ENTREGUE|CANCELADO|DEVOLVIDO") String novoStatus) {
}