package br.com.powerfitness.api.cart;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.catalog.ProdutoVariacao;
import br.com.powerfitness.api.catalog.ProdutoVariacaoRepository;
import br.com.powerfitness.api.customer.Cliente;
import br.com.powerfitness.api.customer.ClienteRepository;

@Service
public class CarrinhoService {

    private final CarrinhoRepository carrinhoRepository;
    private final ClienteRepository clienteRepository;
    private final ProdutoVariacaoRepository variacaoRepository;
    private final CupomRepository cupomRepository;

    public CarrinhoService(
            CarrinhoRepository carrinhoRepository,
            ClienteRepository clienteRepository,
            ProdutoVariacaoRepository variacaoRepository,
            CupomRepository cupomRepository) {
        this.carrinhoRepository = carrinhoRepository;
        this.clienteRepository = clienteRepository;
        this.variacaoRepository = variacaoRepository;
        this.cupomRepository = cupomRepository;
    }

    @Transactional
    public Carrinho obterOuCriarCarrinho(Cliente cliente) {
        return carrinhoRepository.findByClienteId(cliente.getId())
                .orElseGet(() -> {
                    Carrinho c = new Carrinho();
                    c.setCliente(cliente);
                    return carrinhoRepository.save(c);
                });
    }

    @Transactional
    public CarrinhoResumoResponse adicionarOuAtualizarItem(String emailCliente, CarrinhoItemRequest req) {
        Cliente cliente = buscarCliente(emailCliente);
        Carrinho carrinho = obterOuCriarCarrinho(cliente);

        ProdutoVariacao variacao = variacaoRepository.findById(req.variacaoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Variação não encontrada"));

        if (!variacao.isAtivo() || !variacao.getProduto().isAtivo()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Produto ou variação indisponível");
        }

        Optional<CarrinhoItem> existente = carrinho.getItens().stream()
                .filter(i -> i.getVariacao().getId().equals(variacao.getId()))
                .findFirst();

        if (existente.isPresent()) {
            existente.get().setQuantidade(req.quantidade());
        } else {
            CarrinhoItem item = new CarrinhoItem();
            item.setCarrinho(carrinho);
            item.setVariacao(variacao);
            item.setQuantidade(req.quantidade());
            carrinho.getItens().add(item);
        }

        Carrinho salvo = carrinhoRepository.save(carrinho);
        return calcularResumo(salvo);
    }

    @Transactional
    public CarrinhoResumoResponse removerItem(String emailCliente, Long variacaoId) {
        Cliente cliente = buscarCliente(emailCliente);
        Carrinho carrinho = obterOuCriarCarrinho(cliente);
        carrinho.getItens().removeIf(i -> i.getVariacao().getId().equals(variacaoId));
        return calcularResumo(carrinhoRepository.save(carrinho));
    }

    @Transactional
    public CarrinhoResumoResponse aplicarOuRemoverCupom(String emailCliente, String codigoCupom) {
        Cliente cliente = buscarCliente(emailCliente);
        Carrinho carrinho = obterOuCriarCarrinho(cliente);

        if (codigoCupom == null || codigoCupom.isBlank()) {
            carrinho.setCupom(null);
        } else {
            Cupom cupom = cupomRepository.findByCodigoIgnoreCase(codigoCupom.trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cupom não encontrado"));
            if (!cupom.isValidoNoMomento(OffsetDateTime.now())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cupom expirado, inativo ou esgotado");
            }
            carrinho.setCupom(cupom);
        }

        return calcularResumo(carrinhoRepository.save(carrinho));
    }

    public BigDecimal calcularDesconto(Cupom cupom, BigDecimal subtotal) {
        if (cupom == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        if (!cupom.isValidoNoMomento(OffsetDateTime.now())) {
            return BigDecimal.ZERO;
        }
        if (subtotal.compareTo(cupom.getValorMinimoPedido()) < 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal desconto;
        if ("PERCENTUAL".equalsIgnoreCase(cupom.getTipoDesconto())) {
            desconto = subtotal.multiply(cupom.getValorDesconto())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            desconto = cupom.getValorDesconto();
        }

        return desconto.min(subtotal).max(BigDecimal.ZERO);
    }

    public CarrinhoResumoResponse calcularResumo(Carrinho carrinho) {
        List<CarrinhoItemView> itensView = carrinho.getItens().stream().map(item -> {
            BigDecimal unit = item.getVariacao().getPrecoFinal();
            BigDecimal totalItem = unit.multiply(BigDecimal.valueOf(item.getQuantidade()));
            String descVar = montarDescricaoVariacao(item.getVariacao());
            return new CarrinhoItemView(
                    item.getVariacao().getId(),
                    item.getVariacao().getSku(),
                    item.getVariacao().getProduto().getNome(),
                    descVar,
                    item.getQuantidade(),
                    unit,
                    totalItem);
        }).toList();

        BigDecimal subtotal = itensView.stream()
                .map(CarrinhoItemView::totalItem)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal desconto = calcularDesconto(carrinho.getCupom(), subtotal);
        BigDecimal totalSemFrete = subtotal.subtract(desconto).max(BigDecimal.ZERO);

        return new CarrinhoResumoResponse(
                carrinho.getId(),
                carrinho.getCupom() != null ? carrinho.getCupom().getCodigo() : null,
                subtotal,
                desconto,
                totalSemFrete,
                itensView);
    }

    public String montarDescricaoVariacao(ProdutoVariacao v) {
        List<String> partes = new java.util.ArrayList<>();
        if (v.getTamanho() != null && !v.getTamanho().isBlank())
            partes.add("Tam: " + v.getTamanho());
        if (v.getNumeracao() != null && !v.getNumeracao().isBlank())
            partes.add("Num: " + v.getNumeracao());
        if (v.getCor() != null && !v.getCor().isBlank())
            partes.add("Cor: " + v.getCor());
        if (v.getModelo() != null && !v.getModelo().isBlank())
            partes.add("Mod: " + v.getModelo());
        return partes.isEmpty() ? v.getSku() : String.join(" | ", partes);
    }

    private Cliente buscarCliente(String email) {
        return clienteRepository.findByUsuarioEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));
    }
}