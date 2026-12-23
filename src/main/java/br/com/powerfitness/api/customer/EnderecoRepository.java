package br.com.powerfitness.api.customer;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnderecoRepository extends JpaRepository<Endereco, Long> {
    List<Endereco> findByClienteIdAndAtivoTrueOrderByPrincipalDescIdAsc(Long clienteId);

    Optional<Endereco> findByIdAndClienteIdAndAtivoTrue(Long id, Long clienteId);

    long countByClienteIdAndAtivoTrue(Long clienteId);

    @Modifying
    @Query("UPDATE Endereco e SET e.principal = false WHERE e.cliente.id = :clienteId AND e.ativo = true")
    void limparEnderecosPrincipais(@Param("clienteId") Long clienteId);
}