package br.com.powerfitness.api.admin.reports;

import java.time.OffsetDateTime;

public record EstoqueRelatorioItem(
        Long variacaoId,
        String sku,
        String nomeProduto,
        String descricaoVariacao,
        int saldoDisponivel,
        int saldoReservado,
        int estoqueMinimo,
        boolean estoqueBaixo,
        long entradasNoPeriodo,
        long saidasOuBaixasNoPeriodo,
        long reservasNoPeriodo,
        long liberacoesNoPeriodo,
        OffsetDateTime atualizadoEm) {
}