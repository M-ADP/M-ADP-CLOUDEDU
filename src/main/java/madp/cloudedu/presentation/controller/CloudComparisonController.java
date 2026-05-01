package madp.cloudedu.presentation.controller;

import lombok.RequiredArgsConstructor;
import madp.cloudedu.application.dto.CloudComparisonRequest;
import madp.cloudedu.application.usecase.AiCloudComparisonUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/cloud-comparison")
@RequiredArgsConstructor
public class CloudComparisonController {

    private final AiCloudComparisonUseCase aiCloudComparisonUseCase;

    @PostMapping
    public Mono<ResponseEntity<Object>> compare(
            @RequestBody CloudComparisonRequest request) {
        return aiCloudComparisonUseCase.execute(request)
                .map(ResponseEntity::ok);
    }

    @GetMapping("/health")
    public Mono<ResponseEntity<String>> health() {
        return Mono.just(ResponseEntity.ok("OK"));
    }
}