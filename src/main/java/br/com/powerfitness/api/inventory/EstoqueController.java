package br.com.powerfitness.api.inventory;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/inventory")
@PreAuthorize("hasAnyRole('ADMIN_GERAL', 'OPERACOES')")
public class EstoqueController {

    private final EstoqueService estoqueService;

    public EstoqueController(EstoqueService estoqueService) {
        this.estoqueService = estoqueService;
    }

    @GetMapping("/variations/{variacaoId}")
    public EstoqueResponse consultar(@PathVariable Long variacaoId) {
        return estoqueService.consultarPorVariacao(variacaoId);
    }

    @GetMapping("/alerts/low-stock")
    public List<EstoqueResponse> alertasEstoqueBaixo() {
        return estoqueService.listarAlertasEstoqueBaixo();
    }

    @PostMapping("/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public EstoqueResponse movimentar(
            @Valid @RequestBody MovimentacaoEstoqueRequest request,
            Authentication authentication) {
        return estoqueService.movimentarManual(request, authentication.getName());
    }
}