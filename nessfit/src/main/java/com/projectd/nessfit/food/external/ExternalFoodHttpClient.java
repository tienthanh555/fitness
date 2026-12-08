package com.projectd.nessfit.food.external;

import java.net.URI;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class ExternalFoodHttpClient {
    private final RestClient restClient = RestClient.create();

    /**
     * Shared provider request policy: retry transient failures twice with a short backoff.
     * Search results are cached by the facade, so this does not repeatedly hit a provider
     * for the same Admin query during the cache window.
     */
    public String get(URI uri, Map<String, String> headers, String providerName) {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                RestClient.RequestHeadersSpec<?> request = restClient.get().uri(uri);
                headers.forEach(request::header);
                return request.retrieve().body(String.class);
            } catch (RestClientResponseException exception) {
                int status = exception.getStatusCode().value();
                if (attempt == 2 || (status != 429 && status < 500)) {
                    throw new ExternalFoodProviderException(providerName + " request failed", exception);
                }
                pause(attempt);
            } catch (RestClientException exception) {
                if (attempt == 2) {
                    throw new ExternalFoodProviderException(providerName + " request failed", exception);
                }
                pause(attempt);
            }
        }
        throw new ExternalFoodProviderException(providerName + " request failed");
    }

    private void pause(int attempt) {
        try {
            Thread.sleep(200L * (attempt + 1));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ExternalFoodProviderException("External provider request was interrupted", exception);
        }
    }
}
