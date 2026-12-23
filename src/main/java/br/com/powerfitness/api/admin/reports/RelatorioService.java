package br.com.powerfitness.api.admin.reports;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.catalog.ProdutoVariacao;
import br.com.powerfitness.api.inventory.Estoque;
import br.com.powerfitness.api.inventory.EstoqueMovimentacao;
import br.com.powerfitness.api.order.Pedido;
import br.com.powerfitness.api.order.PedidoItem;
import br.com.powerfitness.api.payment.Pagamento;

@Service
public class RelatorioService {

    private static final ZoneId ZONE_BR = ZoneId.of("America/Belem");

    private final RelatorioPedidoRepository pedidoRepository;
    private final RelatorioPedidoItemRepository pedidoItemRepository;
    private final RelatorioPagamentoRepository pagamentoRepository;
    private final RelatorioEstoqueRepository estoqueRepository;
    private final RelatorioVariacaoRepository variacaoRepository;
    private final RelatorioMovimentacaoRepository movimentacaoRepository;

    public RelatorioService(
            RelatorioPedidoRepository pedidoRepository,
            RelatorioPedidoItemRepository pedidoItemRepository,
            RelatorioPagamentoRepository pagamentoRepository,
            RelatorioEstoqueRepository estoqueRepository,
            RelatorioVariacaoRepository variacaoRepository,
            RelatorioMovimentacaoRepository movimentacaoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.pedidoItemRepository = pedidoItemRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.estoqueRepository = estoqueRepository;
        this.variacaoRepository = variacaoRepository;
        this.movimentacaoRepository = movimentacaoRepository;
    }

    private record JanelaPeriodo(LocalDate inicio, LocalDate fim, OffsetDateTime odtInicio, OffsetDateTime odtFim) {
    }

    private JanelaPeriodo resolverJanela(LocalDate dataInicio, LocalDate dataFim) {
        LocalDate hoje = LocalDate.now(ZONE_BR);
        LocalDate fim = dataFim != null ? dataFim : hoje;
        LocalDate inicio = dataInicio != null ? dataInicio : fim.minusDays(29);
        if (fim.isBefore(inicio)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "dataFim não pode ser anterior a dataInicio");
        }
        OffsetDateTime odtInicio = inicio.atStartOfDay(ZONE_BR).toOffsetDateTime();
        OffsetDateTime odtFim = fim.plusDays(1).atStartOfDay(ZONE_BR).toOffsetDateTime();
        return new JanelaPeriodo(inicio, fim, odtInicio, odtFim);
    }

    @Transactional(readOnly = true)
    public RelatorioVendasResponse gerarVendasPorPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        JanelaPeriodo j = resolverJanela(dataInicio, dataFim);
        List<Pedido> pedidos = pedidoRepository.buscarPedidosNoPeriodo(j.odtInicio(), j.odtFim());
        List<Pagamento> pagamentos = pagamentoRepository.buscarPagamentosNoPeriodo(j.odtInicio(), j.odtFim());

        Map<LocalDate, List<Pedido>> pedidosPorDia = pedidos.stream()
                .collect(Collectors.groupingBy(p -> p.getCriadoEm().atZoneSameInstant(ZONE_BR).toLocalDate()));

        Map<LocalDate, List<Pagamento>> pagamentosPorDia = pagamentos.stream()
                .collect(Collectors.groupingBy(pg -> pg.getCriadoEm().atZoneSameInstant(ZONE_BR).toLocalDate()));

        List<VendasPeriodoItem> serie = new ArrayList<>();
        for (LocalDate d = j.inicio(); !d.isAfter(j.fim()); d = d.plusDays(1)) {
            List<Pedido> pDia = pedidosPorDia.getOrDefault(d, List.of());
            List<Pagamento> pgDia = pagamentosPorDia.getOrDefault(d, List.of());

            long totalP = pDia.size();
            List<Pedido> pagosDia = pDia.stream()
                    .filter(p -> "APROVADO".equalsIgnoreCase(p.getStatusPagamento()))
                    .toList();

            BigDecimal bruto = pagosDia.stream().map(Pedido::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal desc = pagosDia.stream().map(Pedido::getValorDesconto).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal frete = pagosDia.stream().map(Pedido::getValorFrete).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalDia = pagosDia.stream().map(Pedido::getValorTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

            long aprovados = pgDia.stream().filter(pg -> "APROVADO".equalsIgnoreCase(pg.getStatus())).count();
            long recusadosEstornados = pgDia.stream().filter(pg -> Set
                    .of("RECUSADO", "CANCELADO", "ESTORNADO", "EXPIRADO").contains(pg.getStatus().toUpperCase()))
                    .count();

            serie.add(new VendasPeriodoItem(
                    d, totalP, pagosDia.size(), bruto, desc, frete, totalDia, aprovados, recusadosEstornados));
        }

        long totalPedidos = serie.stream().mapToLong(VendasPeriodoItem::totalPedidos).sum();
        long totalPedidosPagos = serie.stream().mapToLong(VendasPeriodoItem::pedidosPagos).sum();
        BigDecimal faturamentoTotal = serie.stream().map(VendasPeriodoItem::faturamentoTotal).reduce(BigDecimal.ZERO,
                BigDecimal::add);
        BigDecimal ticketMedio = totalPedidosPagos == 0
                ? BigDecimal.ZERO
                : faturamentoTotal.divide(BigDecimal.valueOf(totalPedidosPagos), 2, RoundingMode.HALF_UP);

        long totalAprovados = serie.stream().mapToLong(VendasPeriodoItem::pagamentosAprovados).sum();
        long totalRecusadosEstornados = serie.stream().mapToLong(VendasPeriodoItem::pagamentosRecusadosOuEstornados)
                .sum();

        return new RelatorioVendasResponse(
                j.inicio(), j.fim(), totalPedidos, totalPedidosPagos,
                faturamentoTotal, ticketMedio, totalAprovados, totalRecusadosEstornados, serie);
    }

    @Transactional(readOnly = true)
    public RelatorioProdutosSaidaResponse gerarProdutosMaisEMenosVendidos(LocalDate dataInicio, LocalDate dataFim,
            int limite) {
        JanelaPeriodo j = resolverJanela(dataInicio, dataFim);
        int topN = Math.max(1, Math.min(limite, 100));

        List<PedidoItem> itensVendidos = pedidoItemRepository.buscarItensVendidosNoPeriodo(j.odtInicio(), j.odtFim());
        List<ProdutoVariacao> variacoesAtivas = variacaoRepository.listarVariacoesAtivas();
        Map<Long, Integer> saldoPorVariacao = estoqueRepository.listarEstoquesAtivos().stream()
                .collect(Collectors.toMap(e -> e.getVariacao().getId(), Estoque::getSaldoDisponivel, (a, b) -> a));

        Map<Long, Long> qtdPorVariacao = new HashMap<>();
        Map<Long, BigDecimal> receitaPorVariacao = new HashMap<>();

        for (PedidoItem item : itensVendidos) {
            Long varId = item.getVariacao().getId();
            qtdPorVariacao.merge(varId, (long) item.getQuantidade(), Long::sum);
            receitaPorVariacao.merge(varId, item.getValorTotalItem(), BigDecimal::add);
        }

        List<ProdutoSaidaItem> todos = variacoesAtivas.stream().map(v -> {
            long qtd = qtdPorVariacao.getOrDefault(v.getId(), 0L);
            BigDecimal rec = receitaPorVariacao.getOrDefault(v.getId(), BigDecimal.ZERO);
            int saldo = saldoPorVariacao.getOrDefault(v.getId(), 0);
            return new ProdutoSaidaItem(
                    v.getProduto().getId(),
                    v.getId(),
                    v.getSku(),
                    v.getProduto().getNome(),
                    v.getProduto().getMarca(),
                    qtd,
                    rec,
                    saldo);
        }).toList();

        List<ProdutoSaidaItem> maisVendidos = todos.stream()
                .filter(i -> i.quantidadeVendida() > 0)
                .sorted(Comparator.comparingLong(ProdutoSaidaItem::quantidadeVendida).reversed()
                        .thenComparing(ProdutoSaidaItem::receitaGerada, Comparator.reverseOrder()))
                .limit(topN)
                .toList();

        List<ProdutoSaidaItem> menorSaida = todos.stream()
                .sorted(Comparator.comparingLong(ProdutoSaidaItem::quantidadeVendida)
                        .thenComparing(ProdutoSaidaItem::nomeProduto))
                .limit(topN)
                .toList();

        return new RelatorioProdutosSaidaResponse(j.inicio(), j.fim(), maisVendidos, menorSaida);
    }

    @Transactional(readOnly = true)
    public List<EstoqueRelatorioItem> gerarPosicaoEMovimentacaoEstoque(LocalDate dataInicio, LocalDate dataFim) {
        JanelaPeriodo j = resolverJanela(dataInicio, dataFim);
        List<Estoque> estoques = estoqueRepository.listarEstoquesAtivos();
        List<EstoqueMovimentacao> movs = movimentacaoRepository.buscarMovimentacoesNoPeriodo(j.odtInicio(), j.odtFim());

        Map<Long, List<EstoqueMovimentacao>> movsPorVariacao = movs.stream()
                .collect(Collectors.groupingBy(m -> m.getVariacao().getId()));

        return estoques.stream().map(e -> {
            Long varId = e.getVariacao().getId();
            List<EstoqueMovimentacao> listaVar = movsPorVariacao.getOrDefault(varId, List.of());

            long entradas = listaVar.stream()
                    .filter(m -> Set.of("ENTRADA", "DEVOLUCAO").contains(m.getTipoMovimentacao()))
                    .mapToLong(EstoqueMovimentacao::getQuantidade).sum();

            long saidas = listaVar.stream()
                    .filter(m -> Set.of("SAIDA", "BAIXA_VENDA").contains(m.getTipoMovimentacao()))
                    .mapToLong(EstoqueMovimentacao::getQuantidade).sum();

            long reservas = listaVar.stream()
                    .filter(m -> "RESERVA".equals(m.getTipoMovimentacao()))
                    .mapToLong(EstoqueMovimentacao::getQuantidade).sum();

            long liberacoes = listaVar.stream()
                    .filter(m -> "LIBERACAO_RESERVA".equals(m.getTipoMovimentacao()))
                    .mapToLong(EstoqueMovimentacao::getQuantidade).sum();

            StringBuilder desc = new StringBuilder();
            if (e.getVariacao().getTamanho() != null)
                desc.append("Tam: ").append(e.getVariacao().getTamanho()).append(" ");
            if (e.getVariacao().getNumeracao() != null)
                desc.append("Num: ").append(e.getVariacao().getNumeracao()).append(" ");
            if (e.getVariacao().getCor() != null)
                desc.append("Cor: ").append(e.getVariacao().getCor());

            return new EstoqueRelatorioItem(
                    varId,
                    e.getVariacao().getSku(),
                    e.getVariacao().getProduto().getNome(),
                    desc.toString().trim(),
                    e.getSaldoDisponivel(),
                    e.getSaldoReservado(),
                    e.getEstoqueMinimo(),
                    e.getSaldoDisponivel() <= e.getEstoqueMinimo(),
                    entradas,
                    saidas,
                    reservas,
                    liberacoes,
                    e.getAtualizadoEm());
        }).sorted(Comparator.comparing(EstoqueRelatorioItem::sku)).toList();
    }

    @Transactional(readOnly = true)
    public RelatorioCancelamentosEstornosResponse gerarCancelamentosEEstornos(LocalDate dataInicio, LocalDate dataFim) {
        JanelaPeriodo j = resolverJanela(dataInicio, dataFim);

        List<CancelamentoPedidoItem> pedidosCanc = pedidoRepository.buscarPedidosNoPeriodo(j.odtInicio(), j.odtFim())
                .stream()
                .filter(p -> Set.of("CANCELADO", "DEVOLVIDO").contains(p.getStatusPedido().toUpperCase()))
                .map(p -> new CancelamentoPedidoItem(
                        p.getId(),
                        p.getNumeroPedido(),
                        p.getStatusPedido(),
                        p.getStatusPagamento(),
                        p.getValorTotal(),
                        p.getCriadoEm().toString()))
                .toList();

        List<EstornoPagamentoItem> pagsRecEst = pagamentoRepository.buscarPagamentosNoPeriodo(j.odtInicio(), j.odtFim())
                .stream()
                .filter(pg -> Set.of("RECUSADO", "CANCELADO", "ESTORNADO", "EXPIRADO")
                        .contains(pg.getStatus().toUpperCase()))
                .map(pg -> new EstornoPagamentoItem(
                        pg.getId(),
                        pg.getPedido().getNumeroPedido(),
                        pg.getMetodo(),
                        pg.getStatus(),
                        pg.getValor(),
                        pg.getTransacaoExternaId()))
                .toList();

        BigDecimal valorPedidos = pedidosCanc.stream()
                .map(CancelamentoPedidoItem::valorTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal valorPags = pagsRecEst.stream()
                .map(EstornoPagamentoItem::valor).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new RelatorioCancelamentosEstornosResponse(
                j.inicio(), j.fim(),
                pedidosCanc.size(), valorPedidos,
                pagsRecEst.size(), valorPags,
                pedidosCanc, pagsRecEst);
    }

    public byte[] exportarCsv(String tipo, LocalDate dataInicio, LocalDate dataFim) {
        StringBuilder sb = new StringBuilder();
        switch (tipo.toLowerCase()) {
            case "vendas" -> {
                RelatorioVendasResponse r = gerarVendasPorPeriodo(dataInicio, dataFim);
                sb.append(
                        "data,total_pedidos,pedidos_pagos,faturamento_bruto,descontos,fretes,faturamento_total,pagamentos_aprovados,pagamentos_recusados_estornados\n");
                for (VendasPeriodoItem i : r.serieDiaria()) {
                    sb.append(csvRow(
                            i.data(), i.totalPedidos(), i.pedidosPagos(), i.faturamentoBruto(),
                            i.descontos(), i.fretes(), i.faturamentoTotal(),
                            i.pagamentosAprovados(), i.pagamentosRecusadosOuEstornados()));
                }
            }
            case "produtos-saida" -> {
                RelatorioProdutosSaidaResponse r = gerarProdutosMaisEMenosVendidos(dataInicio, dataFim, 50);
                sb.append("secao,sku,produto,marca,quantidade_vendida,receita_gerada,estoque_disponivel_atual\n");
                for (ProdutoSaidaItem i : r.maisVendidos()) {
                    sb.append(csvRow("MAIS_VENDIDOS", i.sku(), i.nomeProduto(), i.marca(), i.quantidadeVendida(),
                            i.receitaGerada(), i.estoqueDisponivelAtual()));
                }
                for (ProdutoSaidaItem i : r.menorSaida()) {
                    sb.append(csvRow("MENOR_SAIDA", i.sku(), i.nomeProduto(), i.marca(), i.quantidadeVendida(),
                            i.receitaGerada(), i.estoqueDisponivelAtual()));
                }
            }
            case "estoque" -> {
                List<EstoqueRelatorioItem> lista = gerarPosicaoEMovimentacaoEstoque(dataInicio, dataFim);
                sb.append(
                        "sku,produto,variacao,saldo_disponivel,saldo_reservado,estoque_minimo,estoque_baixo,entradas,saidas_baixas,reservas,liberacoes\n");
                for (EstoqueRelatorioItem e : lista) {
                    sb.append(csvRow(
                            e.sku(), e.nomeProduto(), e.descricaoVariacao(),
                            e.saldoDisponivel(), e.saldoReservado(), e.estoqueMinimo(), e.estoqueBaixo(),
                            e.entradasNoPeriodo(), e.saidasOuBaixasNoPeriodo(), e.reservasNoPeriodo(),
                            e.liberacoesNoPeriodo()));
                }
            }
            case "cancelamentos-estornos" -> {
                RelatorioCancelamentosEstornosResponse r = gerarCancelamentosEEstornos(dataInicio, dataFim);
                sb.append("tipo_registro,referencia,status_principal,status_secundario,valor\n");
                for (CancelamentoPedidoItem p : r.pedidos()) {
                    sb.append(
                            csvRow("PEDIDO", p.numeroPedido(), p.statusPedido(), p.statusPagamento(), p.valorTotal()));
                }
                for (EstornoPagamentoItem pg : r.pagamentos()) {
                    sb.append(csvRow("PAGAMENTO", pg.numeroPedido() + " / " + pg.transacaoExternaId(), pg.status(),
                            pg.metodo(), pg.valor()));
                }
            }
            default ->
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de relatório inválido para exportação");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csvRow(Object... cols) {
        return Arrays.stream(cols)
                .map(c -> {
                    String val = c == null ? "" : String.valueOf(c);
                    String escaped = val.replace("\"", "\"\"");
                    return "\"" + escaped + "\"";
                })
                .collect(Collectors.joining(";")) + "\n";
    }
}