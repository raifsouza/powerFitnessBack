package br.com.powerfitness.api.shipping;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/shipping")
public class FreteController {

    private final FreteService freteService;

    public FreteController(FreteService freteService) {
        this.freteService = freteService;
    }

    @PostMapping("/quote")
    public List<OpcaoFreteResponse> cotar(@Valid @RequestBody FreteCotacaoRequest request) {
        return freteService.cotarFrete(request);
    }

    @GetMapping("/tracking/{numeroPedido}")
    public RastreamentoResponse rastrear(@PathVariable String numeroPedido) {
        return freteService.consultarRastreioPorPedido(numeroPedido);
    }
}