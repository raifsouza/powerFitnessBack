package br.com.powerfitness.api.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    List<Categoria> findByAtivaTrueOrderByNomeAsc();

    Optional<Categoria> findByNomeIgnoreCase(String nome);

    Optional<Categoria> findBySlug(String slug);
}