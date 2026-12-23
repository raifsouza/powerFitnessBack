package br.com.powerfitness.api.order;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/orders")
public class PedidoController {

    private final PedidoCheckoutService checkoutService;

    public PedidoController(PedidoCheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoResponse checkout(
            Authentication authentication,
            @Valid @RequestBody CheckoutRequest request) {
        return checkoutService.finalizarCheckout(authentication.getName(), request);
    }

    @GetMapping
    public List<PedidoResponse> meusPedidos(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não autenticado");
        }
        return checkoutService.listarPedidosDoCliente(authentication.getName());
    }
}