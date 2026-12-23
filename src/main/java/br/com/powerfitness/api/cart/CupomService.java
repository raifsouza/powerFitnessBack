package br.com.powerfitness.api.cart;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CupomService {

        private static final ZoneOffset BRASILIA_OFFSET = ZoneOffset.of("-03:00");

        private final CupomRepository cupomRepository;

        public CupomService(CupomRepository cupomRepository) {
                this.cupomRepository = cupomRepository;
        }

        @Transactional(readOnly = true)
        public List<CupomResponse> listarTodos() {
                return cupomRepository.findAllByOrderByIdDesc()
                                .stream()
                                .map(CupomResponse::fromEntity)
                                .toList();
        }

        @Transactional
        public CupomResponse criar(CupomRequest req) {
                String codigoNormalizado = req.codigo().trim().toUpperCase(Locale.ROOT);
                if (cupomRepository.existsByCodigoIgnoreCase(codigoNormalizado)) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Já existe um cupom com o código " + codigoNormalizado);
                }

                String tipoDesconto = (req.tipoDesconto() == null || req.tipoDesconto().isBlank())
                                ? "PERCENTUAL"
                                : req.tipoDesconto().trim().toUpperCase(Locale.ROOT);

                if (!"PERCENTUAL".equals(tipoDesconto) && !"VALOR_FIXO".equals(tipoDesconto)) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Tipo de desconto inválido. Use PERCENTUAL ou VALOR_FIXO");
                }

                if ("PERCENTUAL".equals(tipoDesconto) && req.valorDesconto().compareTo(BigDecimal.valueOf(100)) > 0) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Desconto percentual não pode exceder 100%");
                }

                OffsetDateTime agora = OffsetDateTime.now(BRASILIA_OFFSET);
                OffsetDateTime validoDe = req.validoDe() != null ? req.validoDe() : agora;
                OffsetDateTime validoAte = req.validoAte() != null
                                ? req.validoAte()
                                : OffsetDateTime.of(2026, 12, 31, 23, 59, 59, 0, BRASILIA_OFFSET);

                if (!validoAte.isAfter(validoDe)) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "A data final de validade deve ser posterior à data inicial");
                }

                Cupom cupom = new Cupom();
                cupom.setCodigo(codigoNormalizado);
                cupom.setDescricao(
                                req.descricao() != null && !req.descricao().isBlank()
                                                ? req.descricao().trim()
                                                : null);
                cupom.setTipoDesconto(tipoDesconto);
                cupom.setValorDesconto(req.valorDesconto());
                cupom.setValorMinimoPedido(
                                req.valorMinimoPedido() != null ? req.valorMinimoPedido() : BigDecimal.ZERO);
                cupom.setUsoMaximo(req.usoMaximo());
                cupom.setQuantidadeUtilizada(0);
                cupom.setValidoDe(validoDe);
                cupom.setValidoAte(validoAte);
                cupom.setAtivo(req.ativo() == null || req.ativo());

                return CupomResponse.fromEntity(cupomRepository.save(cupom));
        }

        @Transactional
        public CupomResponse alternarAtivo(Long id) {
                Cupom cupom = cupomRepository.findById(id)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Cupom não encontrado"));
                cupom.setAtivo(!cupom.isAtivo());
                return CupomResponse.fromEntity(cupomRepository.save(cupom));
        }

        @Transactional(readOnly = true)
        public CupomValidacaoResponse validarCupom(CupomValidacaoRequest req) {
                String codigoNormalizado = req.codigo().trim().toUpperCase(Locale.ROOT);
                Cupom cupom = cupomRepository.findByCodigoIgnoreCase(codigoNormalizado)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Cupom não encontrado"));

                if (!cupom.isAtivo()) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cupom inativo");
                }

                OffsetDateTime agora = OffsetDateTime.now(BRASILIA_OFFSET);
                if (cupom.getValidoDe() != null && agora.isBefore(cupom.getValidoDe())) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cupom ainda não está vigente");
                }
                if (cupom.getValidoAte() != null && agora.isAfter(cupom.getValidoAte())) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cupom expirado");
                }

                if (cupom.getUsoMaximo() != null && cupom.getQuantidadeUtilizada() >= cupom.getUsoMaximo()) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limite de uso do cupom atingido");
                }

                BigDecimal subtotal = req.subtotal() != null ? req.subtotal() : BigDecimal.ZERO;
                BigDecimal minimo = cupom.getValorMinimoPedido() != null ? cupom.getValorMinimoPedido()
                                : BigDecimal.ZERO;
                if (subtotal.compareTo(minimo) < 0) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Valor mínimo do pedido para este cupom é R$ " + minimo);
                }

                BigDecimal desconto;
                if ("PERCENTUAL".equalsIgnoreCase(cupom.getTipoDesconto())) {
                        desconto = subtotal
                                        .multiply(cupom.getValorDesconto())
                                        .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
                } else {
                        desconto = cupom.getValorDesconto().min(subtotal);
                }

                return new CupomValidacaoResponse(
                                cupom.getCodigo(),
                                cupom.getDescricao(),
                                cupom.getTipoDesconto(),
                                cupom.getValorDesconto(),
                                desconto);
        }
}