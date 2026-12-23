package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

  boolean existsBySlug(String slug);

  boolean existsBySkuBase(String skuBase);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("update Produto p set p.capaHome = false where p.capaHome = true and p.id <> :id")
  void limparCapaHomeExceto(@Param("id") Long id);

  Optional<Produto> findBySlugAndAtivoTrue(String slug);

  @Query("""
      SELECT DISTINCT p FROM Produto p
      LEFT JOIN p.variacoes v
      WHERE p.ativo = true
        AND (:categoriaId IS NULL OR p.categoria.id = :categoriaId)
        AND (CAST(:marca AS string) IS NULL OR LOWER(p.marca) = CAST(:marca AS string))
        AND (CAST(:termo AS string) IS NULL
             OR LOWER(p.nome) LIKE CONCAT('%', CAST(:termo AS string), '%')
             OR LOWER(p.descricao) LIKE CONCAT('%', CAST(:termo AS string), '%'))
        AND (CAST(:tamanho AS string) IS NULL OR LOWER(v.tamanho) = CAST(:tamanho AS string))
        AND (CAST(:cor AS string) IS NULL OR LOWER(v.cor) = CAST(:cor AS string))
        AND (:precoMax IS NULL OR COALESCE(p.precoPromocional, p.precoVenda) <= :precoMax)
        AND (:precoMin IS NULL OR COALESCE(p.precoPromocional, p.precoVenda) >= :precoMin)
      """)
  List<Produto> buscarCatalogo(
      @Param("categoriaId") Long categoriaId,
      @Param("marca") String marca,
      @Param("termo") String termo,
      @Param("tamanho") String tamanho,
      @Param("cor") String cor,
      @Param("precoMin") BigDecimal precoMin,
      @Param("precoMax") BigDecimal precoMax);
}