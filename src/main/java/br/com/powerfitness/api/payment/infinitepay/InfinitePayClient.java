package br.com.powerfitness.api.payment.infinitepay;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.annotation.JsonInclude;

@Component
public class InfinitePayClient {

    private static final Logger log = LoggerFactory.getLogger(InfinitePayClient.class);

    private final RestClient restClient;
    private final String handle;
    private final String apiKey;

    public InfinitePayClient(
            @Value("${app.payment.infinitepay.base-url}") String baseUrl,
            @Value("${app.payment.infinitepay.handle}") String handle,
            @Value("${app.payment.infinitepay.api-key:}") String apiKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.handle = handle;
        this.apiKey = apiKey;
    }

    public record Item(int quantity, int price, String description) {
    }

    public record WebhookConfig(String url, List<String> events) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CriarLinkRequest(
            String handle,
            String order_nsu,
            String redirect_url,
            WebhookConfig webhook,
            List<Item> items) {
    }

    public record CriarLinkResponse(
            String url,
            String checkout_url,
            String link,
            String slug) {
        public String resolvedUrl() {
            return Stream.of(checkout_url, url, link)
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .findFirst()
                    .orElse(null);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PaymentCheckRequest(
            String handle,
            String order_nsu,
            String transaction_nsu,
            String slug) {
    }

    public record PaymentCheckResponse(
            boolean success,
            boolean paid,
            Long amount,
            Long paid_amount,
            Integer installments,
            String capture_method) {
    }

    public CriarLinkResponse criarLink(
            String orderNsu,
            String redirectUrl,
            WebhookConfig webhook,
            List<Item> items) {
        var req = new CriarLinkRequest(handle, orderNsu, redirectUrl, webhook, items);
        var spec = restClient.post()
                .uri("/links")
                .contentType(MediaType.APPLICATION_JSON)
                .body(req);
        if (apiKey != null && !apiKey.isBlank()) {
            spec = spec.header("X-Api-Key", apiKey);
        }

        try {
            CriarLinkResponse res = spec.retrieve().body(CriarLinkResponse.class);
            log.info("InfinitePay /links resposta para order_nsu={}: {}", orderNsu, res);
            return res;
        } catch (RestClientResponseException ex) {
            log.error(
                    "InfinitePay /links erro HTTP {} para order_nsu={}: {}",
                    ex.getStatusCode(),
                    orderNsu,
                    ex.getResponseBodyAsString());
            throw ex;
        }
    }

    public PaymentCheckResponse consultarPagamento(
            String orderNsu,
            String transactionNsu,
            String slug) {
        var req = new PaymentCheckRequest(handle, orderNsu, transactionNsu, slug);
        var spec = restClient.post()
                .uri("/payment_check")
                .contentType(MediaType.APPLICATION_JSON)
                .body(req);
        if (apiKey != null && !apiKey.isBlank()) {
            spec = spec.header("X-Api-Key", apiKey);
        }

        try {
            return spec.retrieve().body(PaymentCheckResponse.class);
        } catch (RestClientResponseException ex) {
            log.error(
                    "InfinitePay /payment_check erro HTTP {} para order_nsu={}: {}",
                    ex.getStatusCode(),
                    orderNsu,
                    ex.getResponseBodyAsString());
            throw ex;
        }
    }
}