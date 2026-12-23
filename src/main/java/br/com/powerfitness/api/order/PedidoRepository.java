package br.com.powerfitness.api.order;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    Optional<Pedido> findByNumeroPedido(String numeroPedido);

    @Override
    @EntityGraph(attributePaths = { "cliente", "itens", "itens.variacao" })
    List<Pedido> findAll();

    @EntityGraph(attributePaths = { "itens", "itens.variacao" })
    List<Pedido> findByClienteIdOrderByCriadoEmDesc(Long clienteId);

    @EntityGraph(attributePaths = { "cliente", "itens", "itens.variacao" })
    List<Pedido> findAllByOrderByCriadoEmDesc();

    List<Pedido> findByStatusPedidoAndReservaExpiraEmBefore(String statusPedido, OffsetDateTime agora);

}