package br.com.powerfitness.api.payment;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.powerfitness.api.payment.infinitepay.ConfirmarRetornoInfinitePayRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class PagamentoController {

    private final PagamentoService pagamentoService;

    public PagamentoController(PagamentoService pagamentoService) {
        this.pagamentoService = pagamentoService;
    }

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PagamentoResponse iniciar(
            Authentication authentication,
            @Valid @RequestBody IniciarPagamentoRequest request) {
        return pagamentoService.iniciarPagamento(authentication.getName(), request);
    }

    @PostMapping("/webhooks/payments/gateway")
    @ResponseStatus(HttpStatus.OK)
    public void webhook(
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signature,
            @Valid @RequestBody WebhookPagamentoRequest request) {
        pagamentoService.processarWebhook(signature, request);
    }

    @PostMapping("/webhooks/payments/infinitepay")
    @ResponseStatus(HttpStatus.OK)
    public void webhookInfinitePay(
            @RequestParam(value = "token", required = false) String token,
            @RequestBody Map<String, Object> payload) {
        pagamentoService.processarWebhookInfinitePay(token, payload);
    }

    @PostMapping("/payments/confirmar-retorno")
    public PagamentoResponse confirmarRetorno(
            Authentication authentication,
            @Valid @RequestBody ConfirmarRetornoInfinitePayRequest request) {
        return pagamentoService.confirmarRetornoInfinitePay(authentication.getName(), request);
    }
}