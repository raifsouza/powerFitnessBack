package br.com.powerfitness.api.admin;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.powerfitness.api.order.Frete;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAnyRole('ADMIN_GERAL', 'OPERACOES', 'ATENDIMENTO')")
public class AdminOperacoesController {

    private final AdminOperacoesService adminService;

    public AdminOperacoesController(AdminOperacoesService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public DashboardResumoResponse dashboard() {
        return adminService.obterDashboard();
    }

    @GetMapping("/orders")
    public List<PedidoAdminResponse> listarPedidos(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String periodo) {
        return adminService.listarPedidosAdmin(status, periodo);
    }

    @PatchMapping("/orders/{pedidoId}/status")
    @PreAuthorize("hasAnyRole('ADMIN_GERAL', 'OPERACOES')")
    public void atualizarStatus(
            @PathVariable Long pedidoId,
            @Valid @RequestBody AtualizarStatusPedidoRequest request,
            Authentication authentication) {
        adminService.atualizarStatusPedido(pedidoId, request.novoStatus(), authentication.getName());
    }

    @PostMapping("/orders/{pedidoId}/tracking")
    @PreAuthorize("hasAnyRole('ADMIN_GERAL', 'OPERACOES')")
    public Frete registrarRastreamento(
            @PathVariable Long pedidoId,
            @Valid @RequestBody RegistrarRastreioRequest request,
            Authentication authentication) {
        return adminService.registrarRastreamento(pedidoId, request, authentication.getName());
    }
}