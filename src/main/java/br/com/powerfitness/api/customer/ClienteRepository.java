package br.com.powerfitness.api.customer;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByUsuarioId(Long usuarioId);

    Optional<Cliente> findByUsuarioEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "usuario")
    List<Cliente> findAll();

    boolean existsByCpf(String cpf);
}