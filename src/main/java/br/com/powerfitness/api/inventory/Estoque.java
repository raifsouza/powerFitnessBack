package br.com.powerfitness.api.inventory;

import java.time.OffsetDateTime;

import br.com.powerfitness.api.catalog.ProdutoVariacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "estoque")
public class Estoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "variacao_id", nullable = false, unique = true)
    private ProdutoVariacao variacao;

    @Column(name = "saldo_disponivel", nullable = false)
    private int saldoDisponivel;

    @Column(name = "saldo_reservado", nullable = false)
    private int saldoReservado;

    @Column(name = "estoque_minimo", nullable = false)
    private int estoqueMinimo;

    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public ProdutoVariacao getVariacao() {
        return variacao;
    }

    public void setVariacao(ProdutoVariacao variacao) {
        this.variacao = variacao;
    }

    public int getSaldoDisponivel() {
        return saldoDisponivel;
    }

    public void setSaldoDisponivel(int saldoDisponivel) {
        this.saldoDisponivel = saldoDisponivel;
    }

    public int getSaldoReservado() {
        return saldoReservado;
    }

    public void setSaldoReservado(int saldoReservado) {
        this.saldoReservado = saldoReservado;
    }

    public int getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public void setEstoqueMinimo(int estoqueMinimo) {
        this.estoqueMinimo = estoqueMinimo;
    }

    public OffsetDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}