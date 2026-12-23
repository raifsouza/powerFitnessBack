package br.com.powerfitness.api.customer;

public record EnderecoResponse(
        Long id,
        String identificacao,
        String cep,
        String logradouro,
        String numero,
        String complemento,
        String bairro,
        String cidade,
        String estado,
        boolean principal) {
}