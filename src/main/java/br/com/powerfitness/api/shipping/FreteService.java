package br.com.powerfitness.api.shipping;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.catalog.ProdutoVariacao;
import br.com.powerfitness.api.catalog.ProdutoVariacaoRepository;
import br.com.powerfitness.api.order.Frete;
import br.com.powerfitness.api.order.FreteRepository;
import br.com.powerfitness.api.order.Pedido;
import br.com.powerfitness.api.order.PedidoRepository;

@Service
public class FreteService {

    private final ProdutoVariacaoRepository variacaoRepository;
    private final PedidoRepository pedidoRepository;
    private final FreteRepository freteRepository;

    public FreteService(
            ProdutoVariacaoRepository variacaoRepository,
            PedidoRepository pedidoRepository,
            FreteRepository freteRepository) {
        this.variacaoRepository = variacaoRepository;
        this.pedidoRepository = pedidoRepository;
        this.freteRepository = freteRepository;
    }

    @Transactional(readOnly = true)
    public List<OpcaoFreteResponse> cotarFrete(FreteCotacaoRequest req) {
        String cepLimpo = req.cepDestino().replaceAll("\\D", "");
        int pesoTotalGramas = 0;

        for (FreteCotacaoItemRequest item : req.itens()) {
            ProdutoVariacao variacao = variacaoRepository.findById(item.variacaoId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Variação não encontrada: " + item.variacaoId()));
            pesoTotalGramas += variacao.getPesoGramas() * item.quantidade();
        }

        // Cálculo base por faixa de CEP e peso total (substituir por cliente HTTP do
        // Melhor Envio/Correios em produção)
        BigDecimal pesoKg = BigDecimal.valueOf(Math.max(300, pesoTotalGramas))
                .divide(BigDecimal.valueOf(1000), 2, RoundingMode.CEILING);

        boolean regiaoNorte = cepLimpo.startsWith("66") || cepLimpo.startsWith("67") || cepLimpo.startsWith("68");
        BigDecimal basePac = regiaoNorte ? new BigDecimal("16.90") : new BigDecimal("24.90");
        BigDecimal baseSedex = regiaoNorte ? new BigDecimal("29.90") : new BigDecimal("44.90");

        BigDecimal adicionalPeso = pesoKg.multiply(new BigDecimal("4.50")).setScale(2, RoundingMode.HALF_UP);

        return List.of(
                new OpcaoFreteResponse(
                        "Correios",
                        "PAC",
                        regiaoNorte ? 4 : 8,
                        basePac.add(adicionalPeso)),
                new OpcaoFreteResponse(
                        "Correios",
                        "SEDEX",
                        regiaoNorte ? 2 : 4,
                        baseSedex
                                .add(adicionalPeso.multiply(new BigDecimal("1.4")).setScale(2, RoundingMode.HALF_UP))));
    }

    @Transactional(readOnly = true)
    public RastreamentoResponse consultarRastreioPorPedido(String numeroPedido) {
        Pedido pedido = pedidoRepository.findByNumeroPedido(numeroPedido.trim().toUpperCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));

        Frete frete = freteRepository.findByPedidoId(pedido.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Informações de envio ainda não disponíveis para este pedido"));

        return new RastreamentoResponse(
                pedido.getNumeroPedido(),
                frete.getTransportadora(),
                frete.getServico(),
                frete.getCodigoRastreio(),
                frete.getUrlRastreio(),
                frete.getStatusEnvio(),
                frete.getPostadoEm(),
                frete.getEntregueEm());
    }
}