package br.com.powerfitness.api.customer;

import java.time.LocalDate;

public record ClienteResponse(
        Long id,
        String email,
        String nomeCompleto,
        String cpf,
        String telefone,
        LocalDate dataNascimento) {
}