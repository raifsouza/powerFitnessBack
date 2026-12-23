package br.com.powerfitness.api.inventory;

public record EstoqueResponse(
        Long variacaoId,
        String sku,
        int saldoDisponivel,
        int saldoReservado,
        int estoqueMinimo,
        boolean estoqueBaixo) {
}