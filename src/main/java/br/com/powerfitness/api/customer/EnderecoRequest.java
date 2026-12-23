package br.com.powerfitness.api.customer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EnderecoRequest(
        @NotBlank(message = "Identificação do endereço é obrigatória") @Size(max = 80) String identificacao,

        @NotBlank(message = "CEP é obrigatório") @Pattern(regexp = "\\d{5}-?\\d{3}", message = "CEP inválido") String cep,

        @NotBlank(message = "Logradouro é obrigatório") @Size(max = 180) String logradouro,

        @NotBlank(message = "Número é obrigatório") @Size(max = 30) String numero,

        @Size(max = 100) String complemento,

        @NotBlank(message = "Bairro é obrigatório") @Size(max = 100) String bairro,

        @NotBlank(message = "Cidade é obrigatória") @Size(max = 100) String cidade,

        @NotBlank(message = "Estado é obrigatório") @Size(min = 2, max = 2) String estado,

        boolean principal) {
}