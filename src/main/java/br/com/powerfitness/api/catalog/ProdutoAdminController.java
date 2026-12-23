package br.com.powerfitness.api.catalog;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/products")
@PreAuthorize("hasRole('ADMIN_GERAL')")
public class ProdutoAdminController {

    private final ProdutoAdminService produtoAdminService;

    public ProdutoAdminController(ProdutoAdminService produtoAdminService) {
        this.produtoAdminService = produtoAdminService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProdutoResponse criar(@Valid @RequestBody ProdutoCadastroRequest request) {
        return produtoAdminService.criarProduto(request);
    }

    @PatchMapping("/{id}")
    public ProdutoResponse atualizar(
            @PathVariable Long id,
            @RequestBody ProdutoAtualizacaoRequest request) {
        return produtoAdminService.atualizarParcial(id, request);
    }
}