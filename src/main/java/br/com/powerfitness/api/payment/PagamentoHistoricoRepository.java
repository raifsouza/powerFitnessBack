package br.com.powerfitness.api.payment;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PagamentoHistoricoRepository extends JpaRepository<PagamentoHistorico, Long> {
    boolean existsByEventoIdExterno(String eventoIdExterno);
}