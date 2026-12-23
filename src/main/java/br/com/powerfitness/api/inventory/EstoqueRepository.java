package br.com.powerfitness.api.inventory;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface EstoqueRepository extends JpaRepository<Estoque, Long> {

    Optional<Estoque> findByVariacaoId(Long variacaoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Estoque e WHERE e.variacao.id = :variacaoId")
    Optional<Estoque> findByVariacaoIdForUpdate(@Param("variacaoId") Long variacaoId);

    @Query("SELECT e FROM Estoque e WHERE e.saldoDisponivel <= e.estoqueMinimo")
    List<Estoque> findEstoquesAbaixoDoMinimo();
}