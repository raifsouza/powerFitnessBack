package br.com.powerfitness.api.admin.users;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.lang.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.auth.Usuario;
import br.com.powerfitness.api.auth.UsuarioRepository;
import br.com.powerfitness.api.customer.Cliente;
import br.com.powerfitness.api.customer.ClienteRepository;

@Service
public class AdminUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final AuditoriaLogRepository auditoriaLogRepository;
    private final ClienteRepository clienteRepository;

    public AdminUsuarioService(
            UsuarioRepository usuarioRepository,
            AuditoriaLogRepository auditoriaLogRepository,
            @Nullable ClienteRepository clienteRepository) {
        this.usuarioRepository = usuarioRepository;
        this.auditoriaLogRepository = auditoriaLogRepository;
        this.clienteRepository = clienteRepository;
    }

    @Transactional(readOnly = true)
    public List<UsuarioAdminResponse> listarUsuarios() {
        return usuarioRepository.findAllByOrderByEmailAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public UsuarioAdminResponse alterarRole(Long id, AlterarRoleRequest req, Authentication auth) {
        Usuario alvo = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        String novaRole = req.role().trim().toUpperCase(Locale.ROOT);
        String roleAnterior = alvo.getTipoUsuario();

        if ("ADMIN".equals(roleAnterior) && !"ADMIN".equals(novaRole)) {
            long adminsAtivos = usuarioRepository.countByTipoUsuarioAndAtivoTrue("ADMIN");
            if (adminsAtivos <= 1) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Não é possível remover o último administrador ativo do sistema");
            }
        }

        alvo.setTipoUsuario(novaRole);
        Usuario salvo = usuarioRepository.save(alvo);

        String ator = auth != null ? auth.getName() : "sistema";
        registrarAuditoria(
                ator,
                "ALTERAR_PERMISSAO",
                salvo.getEmail(),
                "Perfil alterado de " + roleAnterior + " para " + novaRole);

        return toResponse(salvo);
    }

    @Transactional
    public UsuarioAdminResponse alternarStatus(Long id, Authentication auth) {
        Usuario alvo = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        if (alvo.isAtivo() && "ADMIN".equals(alvo.getTipoUsuario())) {
            long adminsAtivos = usuarioRepository.countByTipoUsuarioAndAtivoTrue("ADMIN");
            if (adminsAtivos <= 1) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Não é possível desativar o último administrador ativo");
            }
        }

        alvo.setAtivo(!alvo.isAtivo());
        Usuario salvo = usuarioRepository.save(alvo);

        String ator = auth != null ? auth.getName() : "sistema";
        registrarAuditoria(
                ator,
                "ALTERAR_STATUS",
                salvo.getEmail(),
                "Status alterado para " + (salvo.isAtivo() ? "ATIVO" : "INATIVO"));

        return toResponse(salvo);
    }

    @Transactional(readOnly = true)
    public List<AuditoriaLogResponse> listarAuditoria() {
        return auditoriaLogRepository.findTop100ByOrderByDataHoraDesc()
                .stream()
                .map(a -> new AuditoriaLogResponse(
                        a.getId(),
                        a.getDataHora(),
                        a.getAtorEmail(),
                        a.getAcao(),
                        a.getAlvo(),
                        a.getDetalhes()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClienteAdminResponse> listarClientes() {
        Map<Long, Cliente> clientesPorUsuarioId = clienteRepository == null
                ? Map.of()
                : clienteRepository.findAll().stream()
                        .filter(c -> c.getUsuario() != null && c.getUsuario().getId() != null)
                        .collect(Collectors.toMap(
                                c -> c.getUsuario().getId(),
                                c -> c,
                                (a, b) -> a));

        return usuarioRepository.findAllByOrderByEmailAsc()
                .stream()
                .filter(u -> "CLIENTE".equalsIgnoreCase(u.getTipoUsuario()))
                .map(u -> toClienteResponse(u, clientesPorUsuarioId.get(u.getId())))
                .toList();
    }

    private UsuarioAdminResponse toResponse(Usuario u) {
        String email = u.getEmail();
        String nomeDerivado = (email != null && email.contains("@"))
                ? email.substring(0, email.indexOf('@'))
                : email;

        return new UsuarioAdminResponse(
                u.getId(),
                nomeDerivado,
                email,
                u.getTipoUsuario(),
                u.isAtivo(),
                u.getUltimoAcessoEm());
    }

    private ClienteAdminResponse toClienteResponse(Usuario u, @Nullable Cliente cliente) {
        String email = u.getEmail();
        String nomeDerivado = (email != null && email.contains("@"))
                ? email.substring(0, email.indexOf('@'))
                : email;

        String nome = (cliente != null && cliente.getNomeCompleto() != null && !cliente.getNomeCompleto().isBlank())
                ? cliente.getNomeCompleto()
                : nomeDerivado;

        return new ClienteAdminResponse(
                u.getId(),
                cliente != null ? cliente.getId() : null,
                nome,
                email,
                cliente != null ? cliente.getCpf() : "",
                cliente != null ? cliente.getTelefone() : "",
                cliente != null ? cliente.getDataNascimento() : null,
                cliente != null && cliente.isConsentimentoLgpd(),
                cliente != null ? cliente.getConsentimentoLgpdEm() : null,
                u.getTipoUsuario(),
                u.isAtivo(),
                u.isBloqueado(),
                u.getUltimoAcessoEm(),
                u.getCriadoEm(),
                0L,
                0.0);
    }

    private void registrarAuditoria(String ator, String acao, String alvo, String detalhes) {
        AuditoriaLog log = new AuditoriaLog();
        log.setDataHora(OffsetDateTime.now());
        log.setAtorEmail(ator);
        log.setAcao(acao);
        log.setAlvo(alvo);
        log.setDetalhes(detalhes);
        auditoriaLogRepository.save(log);
    }
}