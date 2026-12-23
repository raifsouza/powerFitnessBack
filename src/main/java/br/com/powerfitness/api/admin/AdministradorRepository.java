package br.com.powerfitness.api.admin;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdministradorRepository extends JpaRepository<Administrador, Long> {

    @Query("SELECT a FROM Administrador a JOIN FETCH a.perfil WHERE a.usuarioId = :usuarioId AND a.ativo = TRUE")
    Optional<Administrador> findAtivoByUsuarioId(@Param("usuarioId") Long usuarioId);
}