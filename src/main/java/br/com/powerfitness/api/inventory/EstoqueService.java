package br.com.powerfitness.api.inventory;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.auth.Usuario;
import br.com.powerfitness.api.auth.UsuarioRepository;

@Service
public class EstoqueService {

    private final EstoqueRepository estoqueRepository;
    private final EstoqueMovimentacaoRepository movimentacaoRepository;
    private final UsuarioRepository usuarioRepository;

    public EstoqueService(
            EstoqueRepository estoqueRepository,
            EstoqueMovimentacaoRepository movimentacaoRepository,
            UsuarioRepository usuarioRepository) {
        this.estoqueRepository = estoqueRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public EstoqueResponse consultarPorVariacao(Long variacaoId) {
        Estoque e = estoqueRepository.findByVariacaoId(variacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Estoque não encontrado para variação"));
        return toResponse(e);
    }

    @Transactional(readOnly = true)
    public List<EstoqueResponse> listarAlertasEstoqueBaixo() {
        return estoqueRepository.findEstoquesAbaixoDoMinimo().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EstoqueResponse movimentarManual(MovimentacaoEstoqueRequest req, String emailUsuario) {
        Usuario usuario = emailUsuario != null
                ? usuarioRepository.findByEmailIgnoreCase(emailUsuario).orElse(null)
                : null;

        Estoque estoque = estoqueRepository.findByVariacaoIdForUpdate(req.variacaoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estoque não encontrado"));

        switch (req.tipo()) {
            case "ENTRADA" -> estoque.setSaldoDisponivel(estoque.getSaldoDisponivel() + req.quantidade());
            case "SAIDA" -> {
                if (estoque.getSaldoDisponivel() < req.quantidade()) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Saldo disponível insuficiente para saída");
                }
                estoque.setSaldoDisponivel(estoque.getSaldoDisponivel() - req.quantidade());
            }
            case "AJUSTE" -> {
                estoque.setSaldoDisponivel(req.quantidade()); // absoluto seguro >= 0
                if (req.quantidade() < 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Saldo não pode ser negativo");
                }
                estoque.setSaldoDisponivel(req.quantidade());
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de movimentação inválido");
        }

        Estoque salvo = estoqueRepository.save(estoque);
        registrarMovimentacao(salvo, req.tipo(), req.quantidade(), req.motivo(), null, usuario);
        return toResponse(salvo);
    }

    @Transactional
    public void baixarReservaManual(Long variacaoId, int quantidade, String referencia, String emailUsuario) {
        Usuario usuario = emailUsuario != null
                ? usuarioRepository.findByEmailIgnoreCase(emailUsuario).orElse(null)
                : null;

        Estoque estoque = estoqueRepository.findByVariacaoIdForUpdate(variacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estoque não encontrado"));

        int qtdBaixar = Math.min(estoque.getSaldoReservado(), quantidade);
        if (qtdBaixar <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Não há saldo reservado para baixar");
        }

        estoque.setSaldoReservado(estoque.getSaldoReservado() - qtdBaixar);
        Estoque salvo = estoqueRepository.save(estoque);
        registrarMovimentacao(salvo, "BAIXA_VENDA", qtdBaixar, "Baixa manual de reserva", referencia, usuario);
    }

    @Transactional
    public void reservar(Long variacaoId, int quantidade, String referenciaPedido) {
        if (quantidade <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade inválida para reserva");
        }
        if (movimentacaoRepository.existsByReferenciaExternaAndTipoMovimentacao(referenciaPedido, "RESERVA")) {
            return; // Idempotência caso a reserva já tenha sido registrada para o pedido
        }

        Estoque estoque = estoqueRepository.findByVariacaoIdForUpdate(variacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estoque não encontrado"));

        if (estoque.getSaldoDisponivel() < quantidade) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Estoque insuficiente para SKU " + estoque.getVariacao().getSku());
        }

        estoque.setSaldoDisponivel(estoque.getSaldoDisponivel() - quantidade);
        estoque.setSaldoReservado(estoque.getSaldoReservado() + quantidade);
        Estoque salvo = estoqueRepository.save(estoque);

        registrarMovimentacao(salvo, "RESERVA", quantidade, "Reserva temporária no checkout", referenciaPedido, null);
    }

    @Transactional
    public void liberarReserva(Long variacaoId, int quantidade, String referenciaPedido, String motivo) {
        if (quantidade <= 0)
            return;
        if (movimentacaoRepository.existsByReferenciaExternaAndTipoMovimentacao(referenciaPedido,
                "LIBERACAO_RESERVA")) {
            return;
        }

        Estoque estoque = estoqueRepository.findByVariacaoIdForUpdate(variacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estoque não encontrado"));

        int qtdLiberar = Math.min(estoque.getSaldoReservado(), quantidade);
        if (qtdLiberar <= 0)
            return;

        estoque.setSaldoReservado(estoque.getSaldoReservado() - qtdLiberar);
        estoque.setSaldoDisponivel(estoque.getSaldoDisponivel() + qtdLiberar);
        Estoque salvo = estoqueRepository.save(estoque);

        registrarMovimentacao(salvo, "LIBERACAO_RESERVA", qtdLiberar, motivo, referenciaPedido, null);
    }

    @Transactional
    public void confirmarBaixaVenda(Long variacaoId, int quantidade, String referenciaPedido) {
        if (quantidade <= 0)
            return;
        if (movimentacaoRepository.existsByReferenciaExternaAndTipoMovimentacao(referenciaPedido, "BAIXA_VENDA")) {
            return; // Evita baixa duplicada se webhook chegar repetido
        }

        Estoque estoque = estoqueRepository.findByVariacaoIdForUpdate(variacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estoque não encontrado"));

        if (estoque.getSaldoReservado() >= quantidade) {
            estoque.setSaldoReservado(estoque.getSaldoReservado() - quantidade);
        } else {
            // Caso a reserva tenha expirado e sido liberada antes do pagamento tardio,
            // baixa do disponível com trava
            int restante = quantidade - estoque.getSaldoReservado();
            estoque.setSaldoReservado(0);
            if (estoque.getSaldoDisponivel() < restante) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Sem saldo disponível para efetivar venda");
            }
            estoque.setSaldoDisponivel(estoque.getSaldoDisponivel() - restante);
        }

        Estoque salvo = estoqueRepository.save(estoque);
        registrarMovimentacao(salvo, "BAIXA_VENDA", quantidade, "Baixa definitiva por pagamento aprovado",
                referenciaPedido, null);
    }

    private void registrarMovimentacao(
            Estoque estoque,
            String tipo,
            int quantidade,
            String motivo,
            String referenciaExterna,
            Usuario usuario) {
        EstoqueMovimentacao mov = new EstoqueMovimentacao();
        mov.setVariacao(estoque.getVariacao());
        mov.setTipoMovimentacao(tipo);
        mov.setQuantidade(quantidade);
        mov.setSaldoDisponivelApos(estoque.getSaldoDisponivel());
        mov.setSaldoReservadoApos(estoque.getSaldoReservado());
        mov.setMotivo(motivo);
        mov.setReferenciaExterna(referenciaExterna);
        mov.setUsuario(usuario);
        movimentacaoRepository.save(mov);
    }

    private EstoqueResponse toResponse(Estoque e) {
        return new EstoqueResponse(
                e.getVariacao().getId(),
                e.getVariacao().getSku(),
                e.getSaldoDisponivel(),
                e.getSaldoReservado(),
                e.getEstoqueMinimo(),
                e.getSaldoDisponivel() <= e.getEstoqueMinimo());
    }
}