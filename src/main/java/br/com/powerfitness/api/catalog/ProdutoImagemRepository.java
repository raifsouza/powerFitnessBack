package br.com.powerfitness.api.catalog;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProdutoImagemRepository extends JpaRepository<ProdutoImagem, Long> {
    List<ProdutoImagem> findByProdutoIdOrderByOrdemAscIdAsc(Long produtoId);
}