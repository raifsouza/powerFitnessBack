package br.com.powerfitness.api.cart;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/coupons")
public class CupomAdminController {

    private final CupomService cupomService;

    public CupomAdminController(CupomService cupomService) {
        this.cupomService = cupomService;
    }

    @GetMapping
    public List<CupomResponse> listar() {
        return cupomService.listarTodos();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CupomResponse criar(@Valid @RequestBody CupomRequest req) {
        return cupomService.criar(req);
    }

    @PatchMapping("/{id}/toggle")
    public CupomResponse alternarAtivo(@PathVariable Long id) {
        return cupomService.alternarAtivo(id);
    }
}