package com.matkon.gamelog.api.vodprovider;

import com.matkon.gamelog.domain.vodprovider.ports.in.GetVodProvidersUseCase;
import com.matkon.gamelog.domain.vodprovider.ports.in.UpdateVodProviderSubscriptionUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/vod-providers")
public class VodProviderController {

    private final GetVodProvidersUseCase getVodProvidersUseCase;
    private final UpdateVodProviderSubscriptionUseCase updateVodProviderSubscriptionUseCase;

    @GetMapping
    @Operation(summary = "Get every streaming service with its subscription")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<List<VodProviderSubscriptionResponse>> getVodProviders() {
        return ResponseEntity.ok(getVodProvidersUseCase.getVodProviders().stream()
                .map(provider -> new VodProviderSubscriptionResponse(
                        provider.id(), provider.name(), provider.logoPath(), provider.subscribed()))
                .toList());
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Mark a streaming service as subscribed or not")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Subscription updated"),
            @ApiResponse(responseCode = "404", description = "Not found - Streaming service was not found.")
    })
    public ResponseEntity<Void> updateSubscription(@PathVariable Long id, @RequestParam boolean subscribed) {
        updateVodProviderSubscriptionUseCase.updateSubscription(id, subscribed);
        return ResponseEntity.noContent().build();
    }
}
