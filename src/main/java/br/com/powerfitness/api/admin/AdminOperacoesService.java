package br.com.powerfitness.api.admin;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.common.audit.AuditoriaService;
import br.com.powerfitness.api.customer.Cliente;
import br.com.powerfitness.api.inventory.EstoqueRepository;
import br.com.powerfitness.api.inventory.EstoqueService;
import br.com.powerfitness.api.order.Frete;
import br.com.powerfitness.api.order.FreteRepository;
import br.com.powerfitness.api.order.Pedido;
import br.com.powerfitness.api.order.PedidoItemResponse;
import br.com.powerfitness.api.order.PedidoRepository;

@Service
public class AdminOperacoesService {

        private static final List<String> CLIENTE_NAME_GETTERS = List.of(
                        "getNomeCompleto",
                        "getNome",
                        "getNomeSocial",
                        "getRazaoSocial");

        private static final List<String> USUARIO_NAME_GETTERS = List.of(
                        "getNomeCompleto",
                        "getNome",
                        "getUsername",
                        "getEmail");

        private static final Set<String> STATUS_BAIXA_ESTOQUE = Set.of(
                        "PAGO", "APROVADO", "EM_SEPARACAO", "ENVIADO", "ENTREGUE");

        private final PedidoRepository pedidoRepository;
        private final FreteRepository freteRepository;
        private final EstoqueService estoqueService;
        private final EstoqueRepository estoqueRepository;
        private final AuditoriaService auditoriaService;

        public AdminOperacoesService(
                        PedidoRepository pedidoRepository,
                        FreteRepository freteRepository,
                        EstoqueService estoqueService,
                        EstoqueRepository estoqueRepository,
                        AuditoriaService auditoriaService) {
                this.pedidoRepository = pedidoRepository;
                this.estoqueService = estoqueService;
                this.freteRepository = freteRepository;
                this.estoqueRepository = estoqueRepository;
                this.auditoriaService = auditoriaService;
        }

        public record ClienteMetricasAdmin(long pedidos, BigDecimal ltv) {
        }

        @Transactional(readOnly = true)
        public List<Pedido> listarPedidos(String statusPedido, String periodo) {
                OffsetDateTime agora = OffsetDateTime.now();
                OffsetDateTime corte = calcularDataCorte(periodo, agora);

                return pedidoRepository.findAll().stream()
                                .filter(p -> correspondeStatus(p, statusPedido))
                                .filter(p -> corte == null || p.getCriadoEm() == null
                                                || !p.getCriadoEm().isBefore(corte))
                                .toList();
        }

        @Transactional
        public void atualizarStatusPedido(Long pedidoId, String novoStatus, String emailAdmin) {
                Pedido pedido = pedidoRepository.findById(pedidoId)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Pedido não encontrado"));

                String anterior = pedido.getStatusPedido();
                String normalizado = novoStatus == null ? "" : novoStatus.trim().toUpperCase();
                pedido.setStatusPedido(normalizado);

                if (STATUS_BAIXA_ESTOQUE.contains(normalizado)) {
                        String pag = pedido.getStatusPagamento();
                        if (pag == null || "PENDENTE".equalsIgnoreCase(pag) || "AUTORIZADO".equalsIgnoreCase(pag)) {
                                pedido.setStatusPagamento("APROVADO");
                        }
                }

                pedidoRepository.save(pedido);

                if (STATUS_BAIXA_ESTOQUE.contains(normalizado)) {
                        pedido.getItens().forEach(item -> estoqueService.confirmarBaixaVenda(
                                        item.getVariacao().getId(),
                                        item.getQuantidade(),
                                        pedido.getNumeroPedido()));
                }

                auditoriaService.registrar(
                                emailAdmin,
                                "PEDIDO",
                                pedido.getNumeroPedido(),
                                "ATUALIZAR_STATUS_PEDIDO",
                                "De " + anterior + " para " + normalizado);
        }

        @Transactional
        public Frete registrarRastreamento(Long pedidoId, RegistrarRastreioRequest req, String emailAdmin) {
                Pedido pedido = pedidoRepository.findById(pedidoId)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Pedido não encontrado"));

                Frete frete = freteRepository.findByPedidoId(pedidoId).orElseGet(Frete::new);
                frete.setPedido(pedido);
                frete.setTransportadora(req.transportadora().trim());
                frete.setServico(req.servico().trim());
                frete.setPrazoDias(Math.max(0, req.prazoDias()));
                frete.setValor(req.valorFrete() != null ? req.valorFrete() : pedido.getValorFrete());
                frete.setCodigoRastreio(req.codigoRastreio().trim());
                frete.setUrlRastreio(req.urlRastreio());
                frete.setStatusEnvio("POSTADO");
                if (frete.getPostadoEm() == null) {
                        frete.setPostadoEm(OffsetDateTime.now());
                }

                Frete salvo = freteRepository.save(frete);

                pedido.setStatusPedido("ENVIADO");
                String pag = pedido.getStatusPagamento();
                if (pag == null || "PENDENTE".equalsIgnoreCase(pag) || "AUTORIZADO".equalsIgnoreCase(pag)) {
                        pedido.setStatusPagamento("APROVADO");
                }
                pedidoRepository.save(pedido);

                pedido.getItens().forEach(item -> estoqueService.confirmarBaixaVenda(
                                item.getVariacao().getId(),
                                item.getQuantidade(),
                                pedido.getNumeroPedido()));

                auditoriaService.registrar(
                                emailAdmin,
                                "FRETE",
                                pedido.getNumeroPedido(),
                                "REGISTRAR_RASTREIO",
                                "Rastreio: " + req.codigoRastreio() + " (" + req.transportadora() + ")");

                return salvo;
        }

        @Transactional(readOnly = true)
        public List<PedidoAdminResponse> listarPedidosAdmin(String statusPedido, String periodo) {
                OffsetDateTime agora = OffsetDateTime.now();
                OffsetDateTime corte = calcularDataCorte(periodo, agora);

                return pedidoRepository.findAll().stream()
                                .filter(p -> correspondeStatus(p, statusPedido))
                                .filter(p -> corte == null || p.getCriadoEm() == null
                                                || !p.getCriadoEm().isBefore(corte))
                                .map(this::toAdminResponse)
                                .toList();
        }

        @Transactional(readOnly = true)
        public Map<Long, ClienteMetricasAdmin> obterMetricasPorCliente() {
                List<Pedido> todos = pedidoRepository.findAll();
                Map<Long, long[]> contadores = new HashMap<>();
                Map<Long, BigDecimal> totais = new HashMap<>();

                for (Pedido p : todos) {
                        if (p.getCliente() == null || p.getCliente().getId() == null) {
                                continue;
                        }
                        Long clienteId = p.getCliente().getId();
                        String statusOrd = p.getStatusPedido() == null ? "" : p.getStatusPedido().toUpperCase();
                        String statusPay = p.getStatusPagamento() == null ? "" : p.getStatusPagamento().toUpperCase();

                        boolean cancelado = "CANCELADO".equals(statusOrd)
                                        || "ESTORNADO".equals(statusPay)
                                        || "RECUSADO".equals(statusPay);
                        if (cancelado) {
                                continue;
                        }

                        contadores.computeIfAbsent(clienteId, k -> new long[1])[0] += 1;
                        if (isPedidoAprovado(p)) {
                                BigDecimal valor = p.getValorTotal() != null ? p.getValorTotal() : BigDecimal.ZERO;
                                totais.merge(clienteId, valor, BigDecimal::add);
                        }
                }

                Map<Long, ClienteMetricasAdmin> resultado = new HashMap<>();
                for (var entry : contadores.entrySet()) {
                        Long id = entry.getKey();
                        resultado.put(id, new ClienteMetricasAdmin(
                                        entry.getValue()[0],
                                        totais.getOrDefault(id, BigDecimal.ZERO)));
                }
                return resultado;
        }

        private PedidoAdminResponse toAdminResponse(Pedido p) {
                List<PedidoItemResponse> itensResp = p.getItens().stream()
                                .map(i -> new PedidoItemResponse(
                                                i.getVariacao().getId(),
                                                i.getNomeProduto(),
                                                i.getSkuVariacao(),
                                                i.getDescricaoVariacao(),
                                                i.getPrecoUnitario(),
                                                i.getQuantidade(),
                                                i.getValorTotalItem()))
                                .toList();

                String enderecoResumo = p.getEndLogradouro() + ", " + p.getEndNumero() + " - " + p.getEndBairro()
                                + ", " + p.getEndCidade() + "/" + p.getEndEstado() + " (CEP " + p.getEndCep() + ")";

                String clienteNome = resolverNomeCliente(p.getCliente());

                return new PedidoAdminResponse(
                                p.getId(),
                                p.getNumeroPedido(),
                                clienteNome,
                                p.getStatusPedido(),
                                p.getStatusPagamento(),
                                p.getSubtotal(),
                                p.getValorDesconto(),
                                p.getValorFrete(),
                                p.getValorTotal(),
                                enderecoResumo,
                                p.getCriadoEm(),
                                itensResp);
        }

        private String resolverNomeCliente(Cliente cliente) {
                if (cliente == null) {
                        return "Cliente";
                }

                String nomeDireto = extrairTextoPorGetters(cliente, CLIENTE_NAME_GETTERS);
                if (nomeDireto != null) {
                        return nomeDireto;
                }

                Object usuario = invocarGetter(cliente, "getUsuario");
                if (usuario != null) {
                        String nomeUsuario = extrairTextoPorGetters(usuario, USUARIO_NAME_GETTERS);
                        if (nomeUsuario != null) {
                                return nomeUsuario;
                        }
                }

                return "Cliente #" + cliente.getId();
        }

        private String extrairTextoPorGetters(Object alvo, List<String> getters) {
                for (String getter : getters) {
                        Object valor = invocarGetter(alvo, getter);
                        if (valor instanceof String texto && !texto.isBlank()) {
                                return texto.trim();
                        }
                }
                return null;
        }

        private Object invocarGetter(Object alvo, String nomeMetodo) {
                try {
                        Method metodo = alvo.getClass().getMethod(nomeMetodo);
                        return metodo.invoke(alvo);
                } catch (ReflectiveOperationException ex) {
                        return null;
                }
        }

        private boolean correspondeStatus(Pedido pedido, String statusPedido) {
                if (statusPedido == null || statusPedido.isBlank() || "Todos".equalsIgnoreCase(statusPedido.trim())) {
                        return true;
                }
                return pedido.getStatusPedido() != null
                                && pedido.getStatusPedido().equalsIgnoreCase(statusPedido.trim());
        }

        private OffsetDateTime calcularDataCorte(String periodo, OffsetDateTime agora) {
                return switch (periodo == null ? "" : periodo.trim()) {
                        case "7d" -> agora.minusDays(7);
                        case "30d" -> agora.minusDays(30);
                        case "mes" -> agora.withDayOfMonth(1).toLocalDate().atStartOfDay().atOffset(agora.getOffset());
                        default -> null;
                };
        }

        @Transactional(readOnly = true)
        public DashboardResumoResponse obterDashboard() {
                List<Pedido> todos = pedidoRepository.findAll();
                OffsetDateTime agora = OffsetDateTime.now();
                var zoneOffset = agora.getOffset();

                var hojeInicio = agora.toLocalDate().atStartOfDay().atOffset(zoneOffset);
                var ontemInicio = hojeInicio.minusDays(1);
                var mesInicio = agora.withDayOfMonth(1).toLocalDate().atStartOfDay().atOffset(zoneOffset);
                var mesAnteriorInicio = mesInicio.minusMonths(1);

                List<Pedido> pagos = todos.stream()
                                .filter(this::isPedidoAprovado)
                                .toList();

                BigDecimal faturamentoTotal = somarValor(pagos);
                BigDecimal ticketMedio = pagos.isEmpty()
                                ? BigDecimal.ZERO
                                : faturamentoTotal.divide(BigDecimal.valueOf(pagos.size()), 2, RoundingMode.HALF_UP);

                List<Pedido> pagosHoje = pagos.stream()
                                .filter(p -> p.getCriadoEm() != null && !p.getCriadoEm().isBefore(hojeInicio))
                                .toList();
                BigDecimal faturamentoDia = somarValor(pagosHoje);

                BigDecimal faturamentoOntem = somarValor(pagos.stream()
                                .filter(p -> p.getCriadoEm() != null
                                                && !p.getCriadoEm().isBefore(ontemInicio)
                                                && p.getCriadoEm().isBefore(hojeInicio))
                                .toList());
                double variacaoDiaPct = calcularVariacaoPct(faturamentoOntem, faturamentoDia);

                List<Pedido> pedidosMes = todos.stream()
                                .filter(p -> p.getCriadoEm() != null && !p.getCriadoEm().isBefore(mesInicio))
                                .toList();
                BigDecimal faturamentoMes = somarValor(pedidosMes.stream().filter(this::isPedidoAprovado).toList());

                BigDecimal faturamentoMesAnterior = somarValor(pagos.stream()
                                .filter(p -> p.getCriadoEm() != null
                                                && !p.getCriadoEm().isBefore(mesAnteriorInicio)
                                                && p.getCriadoEm().isBefore(mesInicio))
                                .toList());
                double variacaoMesPct = calcularVariacaoPct(faturamentoMesAnterior, faturamentoMes);

                BigDecimal metaMensal = BigDecimal.valueOf(15000);

                Map<String, Long> porStatus = new LinkedHashMap<>();
                for (Pedido p : todos) {
                        String st = p.getStatusPedido() == null ? "DESCONHECIDO" : p.getStatusPedido().toUpperCase();
                        porStatus.merge(st, 1L, Long::sum);
                }

                Map<String, Long> statusPedidos = Map.of(
                                "pendentes", porStatus.getOrDefault("AGUARDANDO_PAGAMENTO", 0L),
                                "pagos", porStatus.getOrDefault("PAGO", 0L) + porStatus.getOrDefault("APROVADO", 0L),
                                "emSeparacao", porStatus.getOrDefault("EM_SEPARACAO", 0L),
                                "enviados", porStatus.getOrDefault("ENVIADO", 0L),
                                "entregues", porStatus.getOrDefault("ENTREGUE", 0L));

                List<DashboardResumoResponse.VendaDiaResponse> evolucao7Dias = new ArrayList<>();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM");
                for (int i = 6; i >= 0; i--) {
                        var diaInicio = hojeInicio.minusDays(i);
                        var diaFim = diaInicio.plusDays(1);
                        BigDecimal somaDia = somarValor(pagos.stream()
                                        .filter(p -> p.getCriadoEm() != null
                                                        && !p.getCriadoEm().isBefore(diaInicio)
                                                        && p.getCriadoEm().isBefore(diaFim))
                                        .toList());
                        evolucao7Dias.add(new DashboardResumoResponse.VendaDiaResponse(diaInicio.format(formatter),
                                        somaDia));
                }

                Map<String, long[]> qtdPorProduto = new LinkedHashMap<>();
                Map<String, BigDecimal> receitaPorProduto = new LinkedHashMap<>();
                for (Pedido p : pedidosMes.stream().filter(this::isPedidoAprovado).toList()) {
                        for (var item : p.getItens()) {
                                String nome = item.getNomeProduto();
                                qtdPorProduto.computeIfAbsent(nome, k -> new long[1])[0] += item.getQuantidade();
                                BigDecimal valorItem = item.getValorTotalItem() != null
                                                ? item.getValorTotalItem()
                                                : BigDecimal.ZERO;
                                receitaPorProduto.merge(nome, valorItem, BigDecimal::add);
                        }
                }

                var topEntries = qtdPorProduto.entrySet().stream()
                                .sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
                                .limit(5)
                                .toList();

                List<DashboardResumoResponse.ProdutoMaisVendidoResponse> maisVendidosNumerados = new ArrayList<>();
                for (int i = 0; i < topEntries.size(); i++) {
                        var entry = topEntries.get(i);
                        maisVendidosNumerados.add(new DashboardResumoResponse.ProdutoMaisVendidoResponse(
                                        i + 1,
                                        entry.getKey(),
                                        entry.getValue()[0],
                                        receitaPorProduto.getOrDefault(entry.getKey(), BigDecimal.ZERO)));
                }

                var estoquesBaixos = estoqueRepository.findEstoquesAbaixoDoMinimo();
                List<DashboardResumoResponse.AlertaReposicaoResponse> alertas = estoquesBaixos.stream()
                                .map(e -> {
                                        var v = e.getVariacao();
                                        boolean semEstoque = e.getSaldoDisponivel() <= 0;
                                        String variacaoDesc = String.join(" • ",
                                                        Stream.of(
                                                                        v.getCor() != null ? "Cor: " + v.getCor()
                                                                                        : null,
                                                                        v.getTamanho() != null
                                                                                        ? "Tam: " + v.getTamanho()
                                                                                        : null,
                                                                        v.getNumeracao() != null
                                                                                        ? "Num: " + v.getNumeracao()
                                                                                        : null)
                                                                        .filter(Objects::nonNull)
                                                                        .toList());
                                        if (variacaoDesc.isBlank()) {
                                                variacaoDesc = "Variação padrão";
                                        }
                                        String statusTexto = semEstoque
                                                        ? "Esgotado (0 un.)"
                                                        : "Estoque baixo (" + e.getSaldoDisponivel() + " / mín. "
                                                                        + e.getEstoqueMinimo() + ")";
                                        return new DashboardResumoResponse.AlertaReposicaoResponse(
                                                        v.getId(),
                                                        v.getSku(),
                                                        v.getProduto().getNome(),
                                                        variacaoDesc,
                                                        statusTexto,
                                                        semEstoque);
                                })
                                .toList();

                return new DashboardResumoResponse(
                                todos.size(),
                                pagos.size(),
                                faturamentoTotal,
                                ticketMedio,
                                estoquesBaixos.size(),
                                porStatus,
                                faturamentoDia,
                                pagosHoje.size(),
                                variacaoDiaPct,
                                faturamentoMes,
                                metaMensal,
                                variacaoMesPct,
                                pedidosMes.size(),
                                statusPedidos,
                                evolucao7Dias,
                                maisVendidosNumerados,
                                alertas);
        }

        private boolean isPedidoAprovado(Pedido p) {
                String pay = p.getStatusPagamento() == null ? "" : p.getStatusPagamento().toUpperCase();
                String ord = p.getStatusPedido() == null ? "" : p.getStatusPedido().toUpperCase();
                return "APROVADO".equals(pay) || "PAGO".equals(pay) || "PAGO".equals(ord) || "ENTREGUE".equals(ord);
        }

        private BigDecimal somarValor(List<Pedido> pedidos) {
                return pedidos.stream()
                                .map(Pedido::getValorTotal)
                                .filter(Objects::nonNull)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        private double calcularVariacaoPct(BigDecimal anterior, BigDecimal atual) {
                if (anterior == null || anterior.compareTo(BigDecimal.ZERO) <= 0) {
                        return atual != null && atual.compareTo(BigDecimal.ZERO) > 0 ? 100.0 : 0.0;
                }
                return atual.subtract(anterior)
                                .divide(anterior, 4, RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(100))
                                .doubleValue();
        }
}