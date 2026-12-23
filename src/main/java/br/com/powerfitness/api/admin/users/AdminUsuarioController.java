package br.com.powerfitness.api.admin.users;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.powerfitness.api.admin.AdminOperacoesService;
import br.com.powerfitness.api.admin.AdminOperacoesService.ClienteMetricasAdmin;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUsuarioController {

    private final AdminUsuarioService service;
    private final AdminOperacoesService adminOperacoesService;

    public AdminUsuarioController(
            AdminUsuarioService service,
            AdminOperacoesService adminOperacoesService) {
        this.service = service;
        this.adminOperacoesService = adminOperacoesService;
    }

    @GetMapping("/users")
    public List<UsuarioAdminResponse> listarUsuarios() {
        return service.listarUsuarios();
    }

    @PatchMapping("/users/{id}/role")
    public UsuarioAdminResponse alterarRole(
            @PathVariable Long id,
            @Valid @RequestBody AlterarRoleRequest req,
            Authentication auth) {
        return service.alterarRole(id, req, auth);
    }

    @PatchMapping("/users/{id}/status")
    public UsuarioAdminResponse alternarStatus(@PathVariable Long id, Authentication auth) {
        return service.alternarStatus(id, auth);
    }

    @GetMapping("/audit-logs")
    public List<AuditoriaLogResponse> listarAuditoria() {
        return service.listarAuditoria();
    }

    @GetMapping("/customers")
    public List<ClienteAdminResponse> listarClientes() {
        List<ClienteAdminResponse> clientes = service.listarClientes();
        Map<Long, ClienteMetricasAdmin> metricas = adminOperacoesService.obterMetricasPorCliente();

        return clientes.stream()
                .map(c -> {
                    Long chaveCliente = c.clienteId() != null ? c.clienteId() : c.id();
                    ClienteMetricasAdmin m = metricas.get(chaveCliente);
                    long pedidos = m != null ? m.pedidos() : c.pedidos();
                    double ltv = m != null && m.ltv() != null ? m.ltv().doubleValue() : c.ltv();
                    return new ClienteAdminResponse(
                            c.id(),
                            c.clienteId(),
                            c.nome(),
                            c.email(),
                            c.cpf(),
                            c.telefone(),
                            c.dataNascimento(),
                            c.consentimentoLgpd(),
                            c.consentimentoLgpdEm(),
                            c.tipoUsuario(),
                            c.ativo(),
                            c.bloqueado(),
                            c.ultimoAcesso(),
                            c.criadoEm(),
                            pedidos,
                            ltv);
                })
                .toList();
    }
}