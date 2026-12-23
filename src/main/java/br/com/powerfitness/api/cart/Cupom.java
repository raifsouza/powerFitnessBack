package br.com.powerfitness.api.cart;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cupom")
public class Cupom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String codigo;

    @Column(length = 200)
    private String descricao;

    @Column(name = "tipo_desconto", nullable = false, length = 20)
    private String tipoDesconto; // PERCENTUAL ou VALOR_FIXO

    @Column(name = "valor_desconto", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorDesconto;

    @Column(name = "valor_minimo_pedido", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorMinimoPedido = BigDecimal.ZERO;

    @Column(name = "uso_maximo")
    private Integer usoMaximo;

    @Column(name = "quantidade_utilizada", nullable = false)
    private int quantidadeUtilizada = 0;

    @Column(name = "valido_de", nullable = false)
    private OffsetDateTime validoDe;

    @Column(name = "valido_ate", nullable = false)
    private OffsetDateTime validoAte;

    @Column(nullable = false)
    private boolean ativo = true;

    public boolean isValidoNoMomento(OffsetDateTime agora) {
        if (!ativo)
            return false;
        if (agora.isBefore(validoDe) || agora.isAfter(validoAte))
            return false;
        return usoMaximo == null || quantidadeUtilizada < usoMaximo;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getTipoDesconto() {
        return tipoDesconto;
    }

    public void setTipoDesconto(String tipoDesconto) {
        this.tipoDesconto = tipoDesconto;
    }

    public BigDecimal getValorDesconto() {
        return valorDesconto;
    }

    public void setValorDesconto(BigDecimal valorDesconto) {
        this.valorDesconto = valorDesconto;
    }

    public BigDecimal getValorMinimoPedido() {
        return valorMinimoPedido;
    }

    public void setValorMinimoPedido(BigDecimal valorMinimoPedido) {
        this.valorMinimoPedido = valorMinimoPedido;
    }

    public Integer getUsoMaximo() {
        return usoMaximo;
    }

    public void setUsoMaximo(Integer usoMaximo) {
        this.usoMaximo = usoMaximo;
    }

    public int getQuantidadeUtilizada() {
        return quantidadeUtilizada;
    }

    public void setQuantidadeUtilizada(int quantidadeUtilizada) {
        this.quantidadeUtilizada = quantidadeUtilizada;
    }

    public OffsetDateTime getValidoDe() {
        return validoDe;
    }

    public void setValidoDe(OffsetDateTime validoDe) {
        this.validoDe = validoDe;
    }

    public OffsetDateTime getValidoAte() {
        return validoAte;
    }

    public void setValidoAte(OffsetDateTime validoAte) {
        this.validoAte = validoAte;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }
}