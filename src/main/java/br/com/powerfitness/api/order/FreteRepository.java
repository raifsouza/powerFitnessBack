package br.com.powerfitness.api.order;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FreteRepository extends JpaRepository<Frete, Long> {
    Optional<Frete> findByPedidoId(Long pedidoId);
}