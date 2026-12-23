package br.com.powerfitness.api.payment;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {
    Optional<Pagamento> findByTransacaoExternaId(String transacaoExternaId);

    Optional<Pagamento> findTopByPedidoIdOrderByCriadoEmDesc(Long pedidoId);
}