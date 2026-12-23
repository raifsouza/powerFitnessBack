package br.com.powerfitness.api.inventory;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EstoqueMovimentacaoRepository extends JpaRepository<EstoqueMovimentacao, Long> {
    List<EstoqueMovimentacao> findTop50ByVariacaoIdOrderByCriadoEmDesc(Long variacaoId);

    boolean existsByReferenciaExternaAndTipoMovimentacao(String referenciaExterna, String tipoMovimentacao);
}