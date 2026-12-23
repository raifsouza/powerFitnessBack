package br.com.powerfitness.api.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProdutoVariacaoRepository extends JpaRepository<ProdutoVariacao, Long> {
    boolean existsBySkuIgnoreCase(String sku);

    Optional<ProdutoVariacao> findBySkuIgnoreCase(String sku);

    List<ProdutoVariacao> findByProdutoId(Long produtoId);
}