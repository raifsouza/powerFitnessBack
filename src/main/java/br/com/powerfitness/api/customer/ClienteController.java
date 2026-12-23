package br.com.powerfitness.api.customer;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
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
@RequestMapping("/api/v1")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse cadastrar(@Valid @RequestBody ClienteCadastroRequest request) {
        return clienteService.cadastrar(request);
    }

    @GetMapping("/customer/me")
    public ClienteResponse meuPerfil(Authentication authentication) {
        return clienteService.buscarPerfilPorEmail(authentication.getName());
    }

    @GetMapping("/customer/addresses")
    public List<EnderecoResponse> listarEnderecos(Authentication authentication) {
        return clienteService.listarEnderecos(authentication.getName());
    }

    @PostMapping("/customer/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public EnderecoResponse adicionarEndereco(
            Authentication authentication,
            @Valid @RequestBody EnderecoRequest request) {
        return clienteService.adicionarEndereco(authentication.getName(), request);
    }

    @PatchMapping("/customer/addresses/{id}/principal")
    public EnderecoResponse definirPrincipal(
            Authentication authentication,
            @PathVariable Long id) {
        return clienteService.definirPrincipal(authentication.getName(), id);
    }
}