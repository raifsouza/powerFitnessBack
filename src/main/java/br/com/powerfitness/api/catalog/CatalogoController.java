package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping("/catalog/categories")
    public List<Categoria> categorias() {
        return catalogoService.listarCategoriasAtivas();
    }

    @GetMapping("/catalog/products")
    public List<ProdutoResponse> produtos(
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) String marca,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String tamanho,
            @RequestParam(required = false) String cor,
            @RequestParam(required = false) BigDecimal precoMin,
            @RequestParam(required = false) BigDecimal precoMax) {
        return catalogoService.listarProdutos(categoriaId, marca, q, tamanho, cor, precoMin, precoMax);
    }

    @GetMapping("/catalog/products/{slug}")
    public ProdutoResponse detalheProduto(@PathVariable String slug) {
        return catalogoService.buscarPorSlug(slug);
    }

    @PostMapping("/admin/catalog/products")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN_GERAL', 'OPERACOES')")
    public ProdutoResponse criarProduto(@Valid @RequestBody ProdutoCriarRequest request) {
        return catalogoService.criarProduto(request);
    }

    @PostMapping("/admin/catalog/products/{produtoId}/variations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN_GERAL', 'OPERACOES')")
    public VariacaoResponse adicionarVariacao(
            @PathVariable Long produtoId,
            @Valid @RequestBody VariacaoRequest request) {
        return catalogoService.adicionarVariacao(produtoId, request);
    }
}