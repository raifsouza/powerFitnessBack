package br.com.powerfitness.api.common.audit;

import java.time.OffsetDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.powerfitness.api.auth.Usuario;
import br.com.powerfitness.api.auth.UsuarioRepository;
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
@Table(name = "auditoria")
class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, length = 80)
    private String entidade;

    @Column(name = "entidade_id", nullable = false, length = 80)
    private String entidadeId;

    @Column(nullable = false, length = 80)
    private String acao;

    @Column(columnDefinition = "TEXT")
    private String detalhes;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = OffsetDateTime.now();
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public void setEntidade(String entidade) {
        this.entidade = entidade;
    }

    public void setEntidadeId(String entidadeId) {
        this.entidadeId = entidadeId;
    }

    public void setAcao(String acao) {
        this.acao = acao;
    }

    public void setDetalhes(String detalhes) {
        this.detalhes = detalhes;
    }
}

interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {
}

@Service
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;
    private final UsuarioRepository usuarioRepository;

    public AuditoriaService(AuditoriaRepository auditoriaRepository, UsuarioRepository usuarioRepository) {
        this.auditoriaRepository = auditoriaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public void registrar(String emailUsuario, String entidade, String entidadeId, String acao, String detalhes) {
        Usuario usuario = emailUsuario != null
                ? usuarioRepository.findByEmailIgnoreCase(emailUsuario).orElse(null)
                : null;
        Auditoria aud = new Auditoria();
        aud.setUsuario(usuario);
        aud.setEntidade(entidade);
        aud.setEntidadeId(entidadeId);
        aud.setAcao(acao);
        aud.setDetalhes(detalhes);
        auditoriaRepository.save(aud);
    }
}