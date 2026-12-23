package br.com.powerfitness.api.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.cart.Carrinho;
import br.com.powerfitness.api.cart.CarrinhoItem;
import br.com.powerfitness.api.cart.CarrinhoRepository;
import br.com.powerfitness.api.cart.CarrinhoService;
import br.com.powerfitness.api.cart.Cupom;
import br.com.powerfitness.api.cart.CupomRepository;
import br.com.powerfitness.api.customer.Cliente;
import br.com.powerfitness.api.customer.ClienteRepository;
import br.com.powerfitness.api.customer.Endereco;
import br.com.powerfitness.api.customer.EnderecoRepository;
import br.com.powerfitness.api.inventory.EstoqueService;

@Service
public class PedidoCheckoutService {

    private static final int MINUTOS_RESERVA = 20;

    private final ClienteRepository clienteRepository;
    private final EnderecoRepository enderecoRepository;
    private final CarrinhoRepository carrinhoRepository;
    private final CarrinhoService carrinhoService;
    private final CupomRepository cupomRepository;
    private final EstoqueService estoqueService;
    private final PedidoRepository pedidoRepository;

    public PedidoCheckoutService(
            ClienteRepository clienteRepository,
            EnderecoRepository enderecoRepository,
            CarrinhoRepository carrinhoRepository,
            CarrinhoService carrinhoService,
            CupomRepository cupomRepository,
            EstoqueService estoqueService,
            PedidoRepository pedidoRepository) {
        this.clienteRepository = clienteRepository;
        this.enderecoRepository = enderecoRepository;
        this.carrinhoRepository = carrinhoRepository;
        this.carrinhoService = carrinhoService;
        this.cupomRepository = cupomRepository;
        this.estoqueService = estoqueService;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional
    public PedidoResponse finalizarCheckout(String emailCliente, CheckoutRequest req) {
        Cliente cliente = clienteRepository.findByUsuarioEmailIgnoreCase(emailCliente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));

        Endereco endereco = enderecoRepository.findByIdAndClienteIdAndAtivoTrue(req.enderecoId(), cliente.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Endereço de entrega inválido"));

        Carrinho carrinho = carrinhoRepository.findByClienteId(cliente.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Carrinho vazio"));

        if (carrinho.getItens().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Carrinho não possui itens");
        }

        String numeroPedido = "PF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Pedido pedido = new Pedido();
        pedido.setNumeroPedido(numeroPedido);
        pedido.setCliente(cliente);
        pedido.setStatusPedido("AGUARDANDO_PAGAMENTO");
        pedido.setStatusPagamento("PENDENTE");
        pedido.setReservaExpiraEm(OffsetDateTime.now().plusMinutes(MINUTOS_RESERVA));

        // Snapshot do endereço no momento da compra
        pedido.setEndIdentificacao(endereco.getIdentificacao());
        pedido.setEndCep(endereco.getCep());
        pedido.setEndLogradouro(endereco.getLogradouro());
        pedido.setEndNumero(endereco.getNumero());
        pedido.setEndComplemento(endereco.getComplemento());
        pedido.setEndBairro(endereco.getBairro());
        pedido.setEndCidade(endereco.getCidade());
        pedido.setEndEstado(endereco.getEstado());

        BigDecimal subtotal = BigDecimal.ZERO;

        for (CarrinhoItem item : carrinho.getItens()) {
            if (!item.getVariacao().isAtivo() || !item.getVariacao().getProduto().isAtivo()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Item indisponível no catálogo");
            }

            // Reserva transacional com prevenção de saldo negativo
            estoqueService.reservar(item.getVariacao().getId(), item.getQuantidade(), numeroPedido);

            BigDecimal precoAtual = item.getVariacao().getPrecoFinal();
            BigDecimal totalItem = precoAtual.multiply(BigDecimal.valueOf(item.getQuantidade()));
            subtotal = subtotal.add(totalItem);

            PedidoItem pedidoItem = new PedidoItem();
            pedidoItem.setPedido(pedido);
            pedidoItem.setProduto(item.getVariacao().getProduto());
            pedidoItem.setVariacao(item.getVariacao());
            pedidoItem.setNomeProduto(item.getVariacao().getProduto().getNome());
            pedidoItem.setSkuVariacao(item.getVariacao().getSku());
            pedidoItem.setDescricaoVariacao(carrinhoService.montarDescricaoVariacao(item.getVariacao()));
            pedidoItem.setPrecoUnitario(precoAtual);
            pedidoItem.setQuantidade(item.getQuantidade());
            pedidoItem.setValorTotalItem(totalItem);
            pedido.getItens().add(pedidoItem);
        }

        BigDecimal desconto = BigDecimal.ZERO;
        if (carrinho.getCupom() != null) {
            Cupom cupom = cupomRepository.findById(carrinho.getCupom().getId()).orElse(null);
            desconto = carrinhoService.calcularDesconto(cupom, subtotal);
            if (desconto.compareTo(BigDecimal.ZERO) > 0 && cupom != null) {
                cupom.setQuantidadeUtilizada(cupom.getQuantidadeUtilizada() + 1);
                cupomRepository.save(cupom);
                pedido.setCupom(cupom);
            }
        }

        BigDecimal frete = req.valorFrete() != null ? req.valorFrete() : BigDecimal.ZERO;
        BigDecimal total = subtotal.subtract(desconto).max(BigDecimal.ZERO).add(frete);

        pedido.setSubtotal(subtotal);
        pedido.setValorDesconto(desconto);
        pedido.setValorFrete(frete);
        pedido.setValorTotal(total);

        Pedido salvo = pedidoRepository.save(pedido);

        // Limpa itens e cupom do carrinho após gerar o pedido
        carrinho.getItens().clear();
        carrinho.setCupom(null);
        carrinhoRepository.save(carrinho);

        return toPedidoResponse(salvo);
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void liberarReservasExpiradas() {
        List<Pedido> expirados = pedidoRepository.findByStatusPedidoAndReservaExpiraEmBefore(
                "AGUARDANDO_PAGAMENTO",
                OffsetDateTime.now());

        for (Pedido pedido : expirados) {
            for (PedidoItem item : pedido.getItens()) {
                estoqueService.liberarReserva(
                        item.getVariacao().getId(),
                        item.getQuantidade(),
                        pedido.getNumeroPedido(),
                        "Reserva expirada por falta de pagamento");
            }
            pedido.setStatusPedido("CANCELADO");
            pedido.setStatusPagamento("EXPIRADO");
            pedidoRepository.save(pedido);
        }
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarPedidosDoCliente(String emailCliente) {
        Cliente cliente = clienteRepository.findByUsuarioEmailIgnoreCase(emailCliente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));
        return pedidoRepository.findByClienteIdOrderByCriadoEmDesc(cliente.getId())
                .stream()
                .map(this::toPedidoResponse)
                .toList();
    }

    private PedidoResponse toPedidoResponse(Pedido p) {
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

        return new PedidoResponse(
                p.getId(),
                p.getNumeroPedido(),
                p.getStatusPedido(),
                p.getStatusPagamento(),
                p.getSubtotal(),
                p.getValorDesconto(),
                p.getValorFrete(),
                p.getValorTotal(),
                enderecoResumo,
                itensResp);
    }
}