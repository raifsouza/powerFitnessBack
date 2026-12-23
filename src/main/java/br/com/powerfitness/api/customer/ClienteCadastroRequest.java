package br.com.powerfitness.api.customer;

import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClienteCadastroRequest(
                @NotBlank(message = "Nome completo é obrigatório") @Size(min = 3, max = 150, message = "Nome deve ter entre 3 e 150 caracteres") String nomeCompleto,

                @NotBlank(message = "CPF é obrigatório") String cpf,

                @NotBlank(message = "E-mail é obrigatório") @Email(message = "E-mail inválido") String email,

                @NotBlank(message = "Telefone é obrigatório") @Size(min = 8, max = 20, message = "Telefone inválido") String telefone,

                @NotBlank(message = "Senha é obrigatória") @Size(min = 8, max = 100, message = "A senha deve ter ao menos 8 caracteres") String senha,

                @NotBlank(message = "Confirmação de senha é obrigatória") String confirmacaoSenha,

                LocalDate dataNascimento,

                @NotNull(message = "É necessário informar o consentimento LGPD") @AssertTrue(message = "É necessário aceitar a política de privacidade (LGPD)") Boolean consentimentoLgpd) {
}