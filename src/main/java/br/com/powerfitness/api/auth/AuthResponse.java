package br.com.powerfitness.api.auth;

public record AuthResponse(
                String accessToken,
                String tokenType,
                long expiresInMs,
                String tipoUsuario,
                String nome) {
}