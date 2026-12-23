package br.com.powerfitness.api.auth;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.lang.Nullable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.admin.AdministradorRepository;
import br.com.powerfitness.api.customer.ClienteRepository;
import br.com.powerfitness.api.security.JwtService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final AdministradorRepository administradorRepository;
    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long expirationMs;

    public AuthController(
            UsuarioRepository usuarioRepository,
            AdministradorRepository administradorRepository,
            @Nullable ClienteRepository clienteRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${app.security.jwt-expiration-ms}") long expirationMs) {
        this.usuarioRepository = usuarioRepository;
        this.administradorRepository = administradorRepository;
        this.clienteRepository = clienteRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.expirationMs = expirationMs;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciais inválidas"));

        if (!usuario.isAtivo() || usuario.isBloqueado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuário inativo ou bloqueado");
        }

        if (!passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciais inválidas");
        }

        usuario.setUltimoAcessoEm(OffsetDateTime.now());
        usuarioRepository.save(usuario);

        List<String> roles;
        String nome;

        if ("ADMIN".equalsIgnoreCase(usuario.getTipoUsuario())) {
            var adminOpt = administradorRepository.findAtivoByUsuarioId(usuario.getId());
            String codigoPerfil = adminOpt
                    .map(a -> a.getPerfil().getCodigo())
                    .orElseThrow(
                            () -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Perfil administrativo inativo"));
            roles = List.of("ROLE_ADMIN", "ROLE_" + codigoPerfil);
            nome = adminOpt
                    .map(a -> resolverNomeAdmin(a, usuario.getEmail()))
                    .orElseGet(() -> fallbackNomeEmail(usuario.getEmail()));
        } else {
            roles = List.of("ROLE_CLIENTE");
            nome = resolverNomeCliente(usuario);
        }

        String token = jwtService.generateToken(usuario.getId(), usuario.getEmail(), roles);

        return new AuthResponse(token, "Bearer", expirationMs, usuario.getTipoUsuario(), nome);
    }

    private String resolverNomeCliente(Usuario usuario) {
        if (clienteRepository != null) {
            var clienteOpt = clienteRepository.findByUsuarioId(usuario.getId());
            if (clienteOpt.isPresent()) {
                String nomeCompleto = clienteOpt.get().getNomeCompleto();
                if (nomeCompleto != null && !nomeCompleto.isBlank()) {
                    return nomeCompleto.trim();
                }
            }
        }
        return fallbackNomeEmail(usuario.getEmail());
    }

    private String resolverNomeAdmin(Object admin, String email) {
        // Se a entidade Administrador tiver getNomeCompleto(), troque aqui pelo getter
        // real.
        return fallbackNomeEmail(email);
    }

    private String fallbackNomeEmail(String email) {
        if (email == null || email.isBlank())
            return "Usuário";
        String prefixo = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
        String[] partes = prefixo.split("[._-]+");
        StringBuilder sb = new StringBuilder();
        for (String p : partes) {
            if (p.isBlank())
                continue;
            if (!sb.isEmpty())
                sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1).toLowerCase());
        }
        return sb.isEmpty() ? "Usuário" : sb.toString();
    }
}