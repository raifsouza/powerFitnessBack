package br.com.powerfitness.api.payment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import br.com.powerfitness.api.order.Pedido;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "pagamento")
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @Column(nullable = false, length = 20)
    private String metodo; // PIX ou CARTAO_CREDITO

    @Column(nullable = false, length = 60)
    private String gateway; // Ex.: MERCADO_PAGO, PAGARME

    @Column(name = "transacao_externa_id", unique = true, length = 120)
    private String transacaoExternaId;

    @Column(nullable = false, length = 30)
    private String status = "PENDENTE"; // PENDENTE, AUTORIZADO, APROVADO, RECUSADO, CANCELADO, ESTORNADO, EXPIRADO

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private int parcelas = 1;

    @Column(name = "pix_qr_code", columnDefinition = "TEXT")
    private String pixQrCode;

    @Column(name = "pix_copia_cola", columnDefinition = "TEXT")
    private String pixCopiaCola;

    @Column(name = "pix_expira_em")
    private OffsetDateTime pixExpiraEm;

    @Column(name = "cartao_bandeira", length = 40)
    private String cartaoBandeira;

    @Column(name = "cartao_ultimos_digitos", length = 4)
    private String cartaoUltimosDigitos;

    @Column(name = "pago_em")
    private OffsetDateTime pagoEm;

    @OneToMany(mappedBy = "pagamento", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PagamentoHistorico> historico = new ArrayList<>();

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    @Column(name = "checkout_url", columnDefinition = "TEXT")
    private String checkoutUrl;

    @Column(name = "slug_externo", length = 160)
    private String slugExterno;

    @Column(name = "receipt_url", columnDefinition = "TEXT")
    private String receiptUrl;

    @PrePersist
    protected void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        this.criadoEm = now;
        this.atualizadoEm = now;
    }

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

    public String getMetodo() {
        return metodo;
    }

    public void setMetodo(String metodo) {
        this.metodo = metodo;
    }

    public String getGateway() {
        return gateway;
    }

    public void setGateway(String gateway) {
        this.gateway = gateway;
    }

    public String getTransacaoExternaId() {
        return transacaoExternaId;
    }

    public void setTransacaoExternaId(String transacaoExternaId) {
        this.transacaoExternaId = transacaoExternaId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public int getParcelas() {
        return parcelas;
    }

    public void setParcelas(int parcelas) {
        this.parcelas = parcelas;
    }

    public String getPixQrCode() {
        return pixQrCode;
    }

    public void setPixQrCode(String pixQrCode) {
        this.pixQrCode = pixQrCode;
    }

    public String getPixCopiaCola() {
        return pixCopiaCola;
    }

    public void setPixCopiaCola(String pixCopiaCola) {
        this.pixCopiaCola = pixCopiaCola;
    }

    public OffsetDateTime getPixExpiraEm() {
        return pixExpiraEm;
    }

    public void setPixExpiraEm(OffsetDateTime pixExpiraEm) {
        this.pixExpiraEm = pixExpiraEm;
    }

    public String getCartaoBandeira() {
        return cartaoBandeira;
    }

    public void setCartaoBandeira(String cartaoBandeira) {
        this.cartaoBandeira = cartaoBandeira;
    }

    public String getCartaoUltimosDigitos() {
        return cartaoUltimosDigitos;
    }

    public void setCartaoUltimosDigitos(String cartaoUltimosDigitos) {
        this.cartaoUltimosDigitos = cartaoUltimosDigitos;
    }

    public OffsetDateTime getPagoEm() {
        return pagoEm;
    }

    public void setPagoEm(OffsetDateTime pagoEm) {
        this.pagoEm = pagoEm;
    }

    public List<PagamentoHistorico> getHistorico() {
        return historico;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }

    public OffsetDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public String getCheckoutUrl() {
        return checkoutUrl;
    }

    public void setCheckoutUrl(String checkoutUrl) {
        this.checkoutUrl = checkoutUrl;
    }

    public String getSlugExterno() {
        return slugExterno;
    }

    public void setSlugExterno(String slugExterno) {
        this.slugExterno = slugExterno;
    }

    public String getReceiptUrl() {
        return receiptUrl;
    }

    public void setReceiptUrl(String receiptUrl) {
        this.receiptUrl = receiptUrl;
    }
}