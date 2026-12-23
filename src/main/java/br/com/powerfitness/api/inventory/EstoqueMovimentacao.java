package br.com.powerfitness.api.inventory;

import java.time.OffsetDateTime;

import br.com.powerfitness.api.auth.Usuario;
import br.com.powerfitness.api.catalog.ProdutoVariacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "estoque_movimentacao")
public class EstoqueMovimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "variacao_id", nullable = false)
    private ProdutoVariacao variacao;

    @Column(name = "tipo_movimentacao", nullable = false, length = 25)
    private String tipoMovimentacao; // ENTRADA, SAIDA, AJUSTE, RESERVA, LIBERACAO_RESERVA, BAIXA_VENDA, DEVOLUCAO

    @Column(nullable = false)
    private int quantidade;

    @Column(name = "saldo_disponivel_apos", nullable = false)
    private int saldoDisponivelApos;

    @Column(name = "saldo_reservado_apos", nullable = false)
    private int saldoReservadoApos;

    @Column(nullable = false, length = 255)
    private String motivo;

    @Column(name = "referencia_externa", length = 100)
    private String referenciaExterna;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = OffsetDateTime.now();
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

    public String getTipoMovimentacao() {
        return tipoMovimentacao;
    }

    public void setTipoMovimentacao(String tipoMovimentacao) {
        this.tipoMovimentacao = tipoMovimentacao;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(int quantidade) {
        this.quantidade = quantidade;
    }

    public int getSaldoDisponivelApos() {
        return saldoDisponivelApos;
    }

    public void setSaldoDisponivelApos(int saldoDisponivelApos) {
        this.saldoDisponivelApos = saldoDisponivelApos;
    }

    public int getSaldoReservadoApos() {
        return saldoReservadoApos;
    }

    public void setSaldoReservadoApos(int saldoReservadoApos) {
        this.saldoReservadoApos = saldoReservadoApos;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getReferenciaExterna() {
        return referenciaExterna;
    }

    public void setReferenciaExterna(String referenciaExterna) {
        this.referenciaExterna = referenciaExterna;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }
}