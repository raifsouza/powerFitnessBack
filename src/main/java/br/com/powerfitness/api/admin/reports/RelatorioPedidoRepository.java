package br.com.powerfitness.api.admin.reports;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.powerfitness.api.catalog.ProdutoVariacao;
import br.com.powerfitness.api.inventory.Estoque;
import br.com.powerfitness.api.inventory.EstoqueMovimentacao;
import br.com.powerfitness.api.order.Pedido;
import br.com.powerfitness.api.order.PedidoItem;
import br.com.powerfitness.api.payment.Pagamento;

interface RelatorioPedidoRepository extends JpaRepository<Pedido, Long> {
    @Query("SELECT p FROM Pedido p WHERE p.criadoEm >= :inicio AND p.criadoEm < :fim ORDER BY p.criadoEm ASC")
    List<Pedido> buscarPedidosNoPeriodo(@Param("inicio") OffsetDateTime inicio, @Param("fim") OffsetDateTime fim);
}

interface RelatorioPedidoItemRepository extends JpaRepository<PedidoItem, Long> {
    @Query("""
            SELECT pi FROM PedidoItem pi
            JOIN FETCH pi.pedido p
            JOIN FETCH pi.produto pr
            JOIN FETCH pi.variacao v
            WHERE p.criadoEm >= :inicio AND p.criadoEm < :fim
              AND p.statusPedido NOT IN ('CANCELADO')
            """)
    List<PedidoItem> buscarItensVendidosNoPeriodo(@Param("inicio") OffsetDateTime inicio,
            @Param("fim") OffsetDateTime fim);
}

interface RelatorioPagamentoRepository extends JpaRepository<Pagamento, Long> {
    @Query("""
            SELECT pg FROM Pagamento pg
            JOIN FETCH pg.pedido p
            WHERE pg.criadoEm >= :inicio AND pg.criadoEm < :fim
            """)
    List<Pagamento> buscarPagamentosNoPeriodo(@Param("inicio") OffsetDateTime inicio, @Param("fim") OffsetDateTime fim);
}

interface RelatorioEstoqueRepository extends JpaRepository<Estoque, Long> {
    @Query("""
            SELECT e FROM Estoque e
            JOIN FETCH e.variacao v
            JOIN FETCH v.produto p
            WHERE v.ativo = TRUE AND p.ativo = TRUE
            """)
    List<Estoque> listarEstoquesAtivos();
}

interface RelatorioVariacaoRepository extends JpaRepository<ProdutoVariacao, Long> {
    @Query("SELECT v FROM ProdutoVariacao v JOIN FETCH v.produto p WHERE v.ativo = TRUE AND p.ativo = TRUE")
    List<ProdutoVariacao> listarVariacoesAtivas();
}

interface RelatorioMovimentacaoRepository extends JpaRepository<EstoqueMovimentacao, Long> {
    @Query("""
            SELECT m FROM EstoqueMovimentacao m
            WHERE m.criadoEm >= :inicio AND m.criadoEm < :fim
            """)
    List<EstoqueMovimentacao> buscarMovimentacoesNoPeriodo(@Param("inicio") OffsetDateTime inicio,
            @Param("fim") OffsetDateTime fim);
}