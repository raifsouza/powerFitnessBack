package br.com.powerfitness.api.payment;

import java.time.OffsetDateTime;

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
@Table(name = "pagamento_historico")
public class PagamentoHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pagamento_id", nullable = false)
    private Pagamento pagamento;

    @Column(name = "evento_id_externo", unique = true, length = 150)
    private String eventoIdExterno;

    @Column(name = "tipo_evento", nullable = false, length = 80)
    private String tipoEvento;

    @Column(name = "status_anterior", length = 30)
    private String statusAnterior;

    @Column(name = "status_novo", nullable = false, length = 30)
    private String statusNovo;

    @Column(name = "payload_resumo", columnDefinition = "TEXT")
    private String payloadResumo;

    @Column(name = "recebido_em", nullable = false)
    private OffsetDateTime recebidoEm;

    @PrePersist
    protected void onCreate() {
        this.recebidoEm = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Pagamento getPagamento() {
        return pagamento;
    }

    public void setPagamento(Pagamento pagamento) {
        this.pagamento = pagamento;
    }

    public String getEventoIdExterno() {
        return eventoIdExterno;
    }

    public void setEventoIdExterno(String eventoIdExterno) {
        this.eventoIdExterno = eventoIdExterno;
    }

    public String getTipoEvento() {
        return tipoEvento;
    }

    public void setTipoEvento(String tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public String getStatusAnterior() {
        return statusAnterior;
    }

    public void setStatusAnterior(String statusAnterior) {
        this.statusAnterior = statusAnterior;
    }

    public String getStatusNovo() {
        return statusNovo;
    }

    public void setStatusNovo(String statusNovo) {
        this.statusNovo = statusNovo;
    }

    public String getPayloadResumo() {
        return payloadResumo;
    }

    public void setPayloadResumo(String payloadResumo) {
        this.payloadResumo = payloadResumo;
    }

    public OffsetDateTime getRecebidoEm() {
        return recebidoEm;
    }
}