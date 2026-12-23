package br.com.powerfitness.api.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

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
@Table(name = "frete")
public class Frete {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id", nullable = false, unique = true)
    private Pedido pedido;

    @Column(nullable = false, length = 100)
    private String transportadora;

    @Column(nullable = false, length = 100)
    private String servico;

    @Column(name = "prazo_dias", nullable = false)
    private int prazoDias;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "codigo_rastreio", length = 100)
    private String codigoRastreio;

    @Column(name = "url_rastreio", columnDefinition = "TEXT")
    private String urlRastreio;

    @Column(name = "status_envio", nullable = false, length = 30)
    private String statusEnvio = "AGUARDANDO_ENVIO";

    @Column(name = "postado_em")
    private OffsetDateTime postadoEm;

    @Column(name = "entregue_em")
    private OffsetDateTime entregueEm;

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

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public String getTransportadora() {
        return transportadora;
    }

    public void setTransportadora(String transportadora) {
        this.transportadora = transportadora;
    }

    public String getServico() {
        return servico;
    }

    public void setServico(String servico) {
        this.servico = servico;
    }

    public int getPrazoDias() {
        return prazoDias;
    }

    public void setPrazoDias(int prazoDias) {
        this.prazoDias = prazoDias;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public String getCodigoRastreio() {
        return codigoRastreio;
    }

    public void setCodigoRastreio(String codigoRastreio) {
        this.codigoRastreio = codigoRastreio;
    }

    public String getUrlRastreio() {
        return urlRastreio;
    }

    public void setUrlRastreio(String urlRastreio) {
        this.urlRastreio = urlRastreio;
    }

    public String getStatusEnvio() {
        return statusEnvio;
    }

    public void setStatusEnvio(String statusEnvio) {
        this.statusEnvio = statusEnvio;
    }

    public OffsetDateTime getPostadoEm() {
        return postadoEm;
    }

    public void setPostadoEm(OffsetDateTime postadoEm) {
        this.postadoEm = postadoEm;
    }

    public OffsetDateTime getEntregueEm() {
        return entregueEm;
    }

    public void setEntregueEm(OffsetDateTime entregueEm) {
        this.entregueEm = entregueEm;
    }

    public OffsetDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}