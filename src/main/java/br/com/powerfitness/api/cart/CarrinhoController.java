package br.com.powerfitness.api.cart;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/cart")
public class CarrinhoController {

    private final CarrinhoService carrinhoService;

    public CarrinhoController(CarrinhoService carrinhoService) {
        this.carrinhoService = carrinhoService;
    }

    @PostMapping("/items")
    public CarrinhoResumoResponse adicionarItem(
            Authentication authentication,
            @Valid @RequestBody CarrinhoItemRequest request) {
        return carrinhoService.adicionarOuAtualizarItem(authentication.getName(), request);
    }

    @DeleteMapping("/items/{variacaoId}")
    public CarrinhoResumoResponse removerItem(
            Authentication authentication,
            @PathVariable Long variacaoId) {
        return carrinhoService.removerItem(authentication.getName(), variacaoId);
    }

    @PostMapping("/coupon")
    public CarrinhoResumoResponse aplicarCupom(
            Authentication authentication,
            @RequestBody AplicarCupomRequest request) {
        return carrinhoService.aplicarOuRemoverCupom(authentication.getName(), request.codigo());
    }
}