package br.com.powerfitness.api.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.customer.Cliente;
import br.com.powerfitness.api.customer.ClienteRepository;
import br.com.powerfitness.api.inventory.EstoqueService;
import br.com.powerfitness.api.order.Pedido;
import br.com.powerfitness.api.order.PedidoItem;
import br.com.powerfitness.api.order.PedidoRepository;
import br.com.powerfitness.api.payment.infinitepay.ConfirmarRetornoInfinitePayRequest;
import br.com.powerfitness.api.payment.infinitepay.InfinitePayClient;

@Service
public class PagamentoService {

    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final PagamentoRepository pagamentoRepository;
    private final PagamentoHistoricoRepository historicoRepository;
    private final EstoqueService estoqueService;
    private final String gatewayNome;
    private final String webhookSecret;
    private final InfinitePayClient infinitePayClient;
    private final String redirectUrl;
    private final String webhookUrl;
    private final String webhookToken;

    public PagamentoService(
            PedidoRepository pedidoRepository,
            ClienteRepository clienteRepository,
            PagamentoRepository pagamentoRepository,
            PagamentoHistoricoRepository historicoRepository,
            EstoqueService estoqueService,
            InfinitePayClient infinitePayClient,
            @Value("${app.payment.gateway}") String gatewayNome,
            @Value("${app.payment.webhook-secret:}") String webhookSecret,
            @Value("${app.payment.infinitepay.redirect-url}") String redirectUrl,
            @Value("${app.payment.infinitepay.webhook-url}") String webhookUrl,
            @Value("${app.payment.infinitepay.webhook-token:}") String webhookToken) {
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.historicoRepository = historicoRepository;
        this.estoqueService = estoqueService;
        this.infinitePayClient = infinitePayClient;
        this.gatewayNome = gatewayNome;
        this.webhookSecret = webhookSecret;
        this.redirectUrl = redirectUrl;
        this.webhookUrl = webhookUrl;
        this.webhookToken = webhookToken;
    }

    @Transactional
    public PagamentoResponse iniciarPagamento(String emailCliente, IniciarPagamentoRequest req) {
        Cliente cliente = clienteRepository.findByUsuarioEmailIgnoreCase(emailCliente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));

        Pedido pedido = pedidoRepository.findById(req.pedidoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));

        if (!pedido.getCliente().getId().equals(cliente.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Pedido pertence a outro cliente");
        }

        if (!"AGUARDANDO_PAGAMENTO".equals(pedido.getStatusPedido())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pedido não está aguardando pagamento");
        }

        int parcelas = "CARTAO_CREDITO".equals(req.metodo()) && req.parcelas() != null ? req.parcelas() : 1;
        String orderNsu = pedido.getNumeroPedido();

        Pagamento pagamento = new Pagamento();
        pagamento.setPedido(pedido);
        pagamento.setMetodo(req.metodo());
        pagamento.setGateway(gatewayNome);
        pagamento.setTransacaoExternaId(orderNsu);
        pagamento.setValor(pedido.getValorTotal());
        pagamento.setParcelas(parcelas);
        pagamento.setStatus("PENDENTE");

        if ("INFINITEPAY".equalsIgnoreCase(gatewayNome)) {
            List<InfinitePayClient.Item> items = pedido.getItens().stream()
                    .map(item -> new InfinitePayClient.Item(
                            item.getQuantidade(),
                            toCentavos(item.getPrecoUnitario()),
                            item.getNomeProduto()))
                    .toList();

            if (items.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pedido sem itens para cobrança");
            }

            // var webhookCfg = new InfinitePayClient.WebhookConfig(
            // webhookUrlWithToken(),
            // List.of("paid", "settled", "canceled", "refunded", "payment_failed"));

            InfinitePayClient.WebhookConfig webhookCfg = null;
            if (webhookUrl != null
                    && webhookUrl.startsWith("https://")
                    && !webhookUrl.contains("localhost")
                    && !webhookUrl.contains("seu-dominio.com")) {
                webhookCfg = new InfinitePayClient.WebhookConfig(
                        webhookUrlWithToken(),
                        List.of("paid", "settled", "canceled", "refunded", "payment_failed"));
            }

            InfinitePayClient.CriarLinkResponse linkRes = infinitePayClient.criarLink(
                    orderNsu,
                    redirectUrl,
                    webhookCfg,
                    items);

            if (linkRes == null || linkRes.resolvedUrl() == null || linkRes.resolvedUrl().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Falha ao gerar link de pagamento na InfinitePay");
            }

            pagamento.setSlugExterno(linkRes.slug());
            pagamento.setCheckoutUrl(linkRes.resolvedUrl());
        } else {
            if ("CARTAO_CREDITO".equals(req.metodo()) && (req.tokenCartao() == null || req.tokenCartao().isBlank())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token do cartão é obrigatório");
            }

            String txId = "TX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
            pagamento.setTransacaoExternaId(txId);

            if ("PIX".equals(req.metodo())) {
                pagamento.setPixExpiraEm(OffsetDateTime.now().plusMinutes(15));
                pagamento.setPixCopiaCola(
                        "00020126360014BR.GOV.BCB.PIX0114" + txId + "5204000053039865802BR5912POWERFITNESS6005BELEM");
                pagamento.setPixQrCode("PIX_QR_" + txId);
            } else {
                pagamento.setCartaoBandeira(req.cartaoBandeira());
                pagamento.setCartaoUltimosDigitos(req.cartaoUltimosDigitos());
            }
        }

        Pagamento salvo = pagamentoRepository.save(pagamento);
        registrarHistorico(salvo, null, "INICIADO", null, salvo.getStatus(), "Link de pagamento iniciado");

        return toResponse(salvo);
    }

    private int toCentavos(BigDecimal valor) {
        if (valor == null) {
            return 0;
        }
        return valor.multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact();
    }

    private String webhookUrlWithToken() {
        if (webhookToken == null || webhookToken.isBlank()) {
            return webhookUrl;
        }
        String sep = webhookUrl.contains("?") ? "&" : "?";
        return webhookUrl + sep + "token=" + webhookToken;
    }

    @Transactional
    public void processarWebhook(String assinaturaRecebida, WebhookPagamentoRequest req) {
        validarAssinatura(assinaturaRecebida);

        // Idempotência: ignora evento repetido já processado
        if (historicoRepository.existsByEventoIdExterno(req.eventoId())) {
            return;
        }

        Pagamento pagamento = pagamentoRepository.findByTransacaoExternaId(req.transacaoExternaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transação não encontrada"));

        String statusAnterior = pagamento.getStatus();
        String novoStatus = req.novoStatus();

        pagamento.setStatus(novoStatus);
        if ("APROVADO".equals(novoStatus) && pagamento.getPagoEm() == null) {
            pagamento.setPagoEm(OffsetDateTime.now());
        }
        pagamentoRepository.save(pagamento);

        registrarHistorico(pagamento, req.eventoId(), req.tipoEvento(), statusAnterior, novoStatus, req.resumo());

        // Estados de pedido e pagamento são independentes, mas aprovação libera pedido
        // e baixa estoque
        Pedido pedido = pagamento.getPedido();
        if ("APROVADO".equals(novoStatus)) {
            pedido.setStatusPagamento("APROVADO");
            if ("AGUARDANDO_PAGAMENTO".equals(pedido.getStatusPedido())) {
                pedido.setStatusPedido("PAGO");
                pedido.setReservaExpiraEm(null);
            }
            pedidoRepository.save(pedido);

            for (PedidoItem item : pedido.getItens()) {
                estoqueService.confirmarBaixaVenda(
                        item.getVariacao().getId(),
                        item.getQuantidade(),
                        pedido.getNumeroPedido());
            }
        } else if ("RECUSADO".equals(novoStatus) || "CANCELADO".equals(novoStatus) || "EXPIRADO".equals(novoStatus)) {
            pedido.setStatusPagamento(novoStatus);
            if ("AGUARDANDO_PAGAMENTO".equals(pedido.getStatusPedido())) {
                for (PedidoItem item : pedido.getItens()) {
                    estoqueService.liberarReserva(
                            item.getVariacao().getId(),
                            item.getQuantidade(),
                            pedido.getNumeroPedido(),
                            "Pagamento " + novoStatus.toLowerCase());
                }
                pedido.setStatusPedido("CANCELADO");
            }
            pedidoRepository.save(pedido);
        } else if ("ESTORNADO".equals(novoStatus)) {
            pedido.setStatusPagamento("ESTORNADO");
            pedidoRepository.save(pedido);
        }
    }

    @Transactional
    public void processarWebhookInfinitePay(String tokenRecebido, Map<String, Object> payload) {
        if (webhookToken != null && !webhookToken.isBlank()) {
            if (tokenRecebido == null || !MessageDigest.isEqual(
                    tokenRecebido.trim().getBytes(StandardCharsets.UTF_8),
                    webhookToken.getBytes(StandardCharsets.UTF_8))) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token do webhook inválido");
            }
        }

        String orderNsu = stringValue(payload, "order_nsu");
        String transactionNsu = stringValue(payload, "transaction_nsu");
        String slug = stringValue(payload, "slug");
        String evento = stringValue(payload, "event");

        if (orderNsu == null || orderNsu.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "order_nsu ausente no webhook");
        }

        Pagamento pagamento = pagamentoRepository.findByTransacaoExternaId(orderNsu)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagamento não encontrado"));

        String eventoId = "IP_WEBHOOK:" + (evento != null ? evento : "EVENT") + ":" +
                (transactionNsu != null && !transactionNsu.isBlank() ? transactionNsu : orderNsu);

        if (historicoRepository.existsByEventoIdExterno(eventoId)) {
            return;
        }

        String novoStatus;
        if ("canceled".equalsIgnoreCase(evento)) {
            novoStatus = "CANCELADO";
        } else if ("refunded".equalsIgnoreCase(evento)) {
            novoStatus = "ESTORNADO";
        } else if ("payment_failed".equalsIgnoreCase(evento)) {
            novoStatus = "RECUSADO";
        } else {
            InfinitePayClient.PaymentCheckResponse check = infinitePayClient.consultarPagamento(
                    orderNsu,
                    transactionNsu,
                    slug != null && !slug.isBlank() ? slug : pagamento.getSlugExterno());

            if (check != null && check.paid()) {
                novoStatus = "APROVADO";
            } else if ("created".equalsIgnoreCase(evento)) {
                novoStatus = "PENDENTE";
            } else {
                novoStatus = pagamento.getStatus();
            }
        }

        aplicarTransicaoPagamento(
                pagamento,
                eventoId,
                evento != null ? evento : "webhook",
                novoStatus,
                payload.toString());
    }

    @Transactional
    public PagamentoResponse confirmarRetornoInfinitePay(
            String emailCliente,
            ConfirmarRetornoInfinitePayRequest req) {
        Cliente cliente = clienteRepository.findByUsuarioEmailIgnoreCase(emailCliente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));

        Pagamento pagamento = pagamentoRepository.findByTransacaoExternaId(req.orderNsu())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagamento não encontrado"));

        if (!pagamento.getPedido().getCliente().getId().equals(cliente.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Pedido pertence a outro cliente");
        }

        if (req.receiptUrl() != null && !req.receiptUrl().isBlank()) {
            pagamento.setReceiptUrl(req.receiptUrl());
        }

        String slugEfetivo = (req.slug() != null && !req.slug().isBlank())
                ? req.slug().trim()
                : pagamento.getSlugExterno();

        String txEfetivo = (req.transactionNsu() != null && !req.transactionNsu().isBlank())
                ? req.transactionNsu().trim()
                : null;

        InfinitePayClient.PaymentCheckResponse check = null;
        try {
            check = infinitePayClient.consultarPagamento(
                    req.orderNsu(),
                    txEfetivo,
                    slugEfetivo);
        } catch (Exception ex) {
            // Em retorno real sem slug/transaction_nsu, não derruba a tela para 500;
            // mantém PENDENTE até webhook ou consulta manual.
        }

        if (check != null && check.paid()) {
            String chaveEvento = txEfetivo != null ? txEfetivo : req.orderNsu();
            String eventoId = "IP_RETURN:" + chaveEvento;
            aplicarTransicaoPagamento(
                    pagamento,
                    eventoId,
                    "payment_check",
                    "APROVADO",
                    "Confirmado no retorno do checkout (" + req.captureMethod() + ")");
        }

        return toResponse(pagamentoRepository.save(pagamento));
    }

    private void aplicarTransicaoPagamento(
            Pagamento pagamento,
            String eventoId,
            String tipoEvento,
            String novoStatus,
            String resumo) {
        if (eventoId != null && historicoRepository.existsByEventoIdExterno(eventoId)) {
            return;
        }

        String statusAnterior = pagamento.getStatus();
        pagamento.setStatus(novoStatus);
        if ("APROVADO".equals(novoStatus) && pagamento.getPagoEm() == null) {
            pagamento.setPagoEm(OffsetDateTime.now());
        }
        pagamentoRepository.save(pagamento);
        registrarHistorico(pagamento, eventoId, tipoEvento, statusAnterior, novoStatus, resumo);

        Pedido pedido = pagamento.getPedido();
        if ("APROVADO".equals(novoStatus)) {
            pedido.setStatusPagamento("APROVADO");
            if ("AGUARDANDO_PAGAMENTO".equals(pedido.getStatusPedido())) {
                pedido.setStatusPedido("PAGO");
                pedido.setReservaExpiraEm(null);
                for (PedidoItem item : pedido.getItens()) {
                    estoqueService.confirmarBaixaVenda(
                            item.getVariacao().getId(),
                            item.getQuantidade(),
                            pedido.getNumeroPedido());
                }
            }
            pedidoRepository.save(pedido);
        } else if ("RECUSADO".equals(novoStatus) || "CANCELADO".equals(novoStatus) || "EXPIRADO".equals(novoStatus)) {
            pedido.setStatusPagamento(novoStatus);
            if ("AGUARDANDO_PAGAMENTO".equals(pedido.getStatusPedido())) {
                for (PedidoItem item : pedido.getItens()) {
                    estoqueService.liberarReserva(
                            item.getVariacao().getId(),
                            item.getQuantidade(),
                            pedido.getNumeroPedido(),
                            "Pagamento " + novoStatus.toLowerCase());
                }
                pedido.setStatusPedido("CANCELADO");
            }
            pedidoRepository.save(pedido);
        } else if ("ESTORNADO".equals(novoStatus)) {
            pedido.setStatusPagamento("ESTORNADO");
            pedidoRepository.save(pedido);
        }
    }

    private String stringValue(Map<String, Object> map, String key) {
        if (map == null)
            return null;
        Object val = map.get(key);
        return val != null ? String.valueOf(val) : null;
    }

    private void validarAssinatura(String assinaturaRecebida) {
        if (assinaturaRecebida == null || assinaturaRecebida.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Assinatura do webhook ausente");
        }
        byte[] a = assinaturaRecebida.trim().getBytes(StandardCharsets.UTF_8);
        byte[] b = webhookSecret.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(a, b)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Assinatura do webhook inválida");
        }
    }

    private void registrarHistorico(
            Pagamento pagamento,
            String eventoId,
            String tipoEvento,
            String statusAnterior,
            String statusNovo,
            String resumo) {
        PagamentoHistorico hist = new PagamentoHistorico();
        hist.setPagamento(pagamento);
        hist.setEventoIdExterno(eventoId);
        hist.setTipoEvento(tipoEvento);
        hist.setStatusAnterior(statusAnterior);
        hist.setStatusNovo(statusNovo);
        hist.setPayloadResumo(resumo);
        historicoRepository.save(hist);
    }

    private PagamentoResponse toResponse(Pagamento p) {
        return new PagamentoResponse(
                p.getId(),
                p.getPedido().getNumeroPedido(),
                p.getMetodo(),
                p.getGateway(),
                p.getTransacaoExternaId(),
                p.getStatus(),
                p.getValor(),
                p.getParcelas(),
                p.getCheckoutUrl(),
                p.getPixQrCode(),
                p.getPixCopiaCola(),
                p.getPixExpiraEm(),
                p.getCartaoBandeira(),
                p.getCartaoUltimosDigitos());
    }
}