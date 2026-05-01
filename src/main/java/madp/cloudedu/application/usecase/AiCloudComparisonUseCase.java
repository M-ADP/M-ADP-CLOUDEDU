package madp.cloudedu.application.usecase;

import lombok.RequiredArgsConstructor;
import madp.cloudedu.application.dto.*;
import madp.cloudedu.domain.vo.CloudProvider;
import madp.cloudedu.infrastructure.ai.OpenAiClientAdapter;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AiCloudComparisonUseCase {

    private final OpenAiClientAdapter aiClient;

    public Mono<Object> execute(CloudComparisonRequest request) {
        return aiClient.analyzeCloudComparison(request)
                .map(aiResult -> buildResponse(request, aiResult));
    }

    private Object buildResponse(CloudComparisonRequest request, AiAnalysisResult aiResult) {
        if ("simple".equalsIgnoreCase(request.getResponse_type())) {
            return buildSimpleMessage(request, aiResult);
        }
        return buildDetailedResponse(request, aiResult);
    }

    private CloudComparisonResponse buildDetailedResponse(CloudComparisonRequest request, AiAnalysisResult aiResult) {
        CloudServiceResults results = CloudServiceResults.builder()
                .aws(aiResult.getAws())
                .azure(aiResult.getAzure())
                .gcp(aiResult.getGcp())
                .build();

        ComparisonSummary summary = buildSummary(results);

        return CloudComparisonResponse.builder()
                .request_id(UUID.randomUUID().toString())
                .timestamp(Instant.now().toString())
                .function_type(request.getFunction_type())
                .function_description(aiResult.getFunction_description())
                .resource_params(request.getResource_params())
                .results(results)
                .summary(summary)
                .build();
    }

    private SimpleMessageResponse buildSimpleMessage(CloudComparisonRequest request, AiAnalysisResult aiResult) {
        StringBuilder message = new StringBuilder();
        message.append("M-ADP 기능: ").append(request.getFunction_type()).append("\n\n");

        if (aiResult.getAws() != null) {
            message.append("AWS: ").append(aiResult.getAws().getService_name())
                   .append(" (").append(aiResult.getAws().getService_code()).append(")\n");
            if (aiResult.getAws().getPricing() != null) {
                message.append("  예상 비용: $").append(aiResult.getAws().getPricing().getEstimated_monthly_cost())
                       .append("/월\n");
            }
        }

        if (aiResult.getAzure() != null) {
            message.append("Azure: ").append(aiResult.getAzure().getService_name())
                   .append(" (").append(aiResult.getAzure().getService_code()).append(")\n");
            if (aiResult.getAzure().getPricing() != null) {
                message.append("  예상 비용: $").append(aiResult.getAzure().getPricing().getEstimated_monthly_cost())
                       .append("/월\n");
            }
        }

        if (aiResult.getGcp() != null) {
            message.append("GCP: ").append(aiResult.getGcp().getService_name())
                   .append(" (").append(aiResult.getGcp().getService_code()).append(")\n");
            if (aiResult.getGcp().getPricing() != null) {
                message.append("  예상 비용: $").append(aiResult.getGcp().getPricing().getEstimated_monthly_cost())
                       .append("/월\n");
            }
        }

        ComparisonSummary summary = buildSummary(CloudServiceResults.builder()
                .aws(aiResult.getAws())
                .azure(aiResult.getAzure())
                .gcp(aiResult.getGcp())
                .build());

        message.append("\n").append(summary.getRecommendation());

        return SimpleMessageResponse.builder()
                .request_id(UUID.randomUUID().toString())
                .timestamp(Instant.now().toString())
                .message(message.toString())
                .build();
    }

    private ComparisonSummary buildSummary(CloudServiceResults results) {
        double awsPrice = getMonthlyCost(results.getAws());
        double azurePrice = getMonthlyCost(results.getAzure());
        double gcpPrice = getMonthlyCost(results.getGcp());

        CloudProvider cheapestProvider;
        double minPrice;
        if (awsPrice <= azurePrice && awsPrice <= gcpPrice) {
            cheapestProvider = CloudProvider.AWS;
            minPrice = awsPrice;
        } else if (azurePrice <= gcpPrice) {
            cheapestProvider = CloudProvider.AZURE;
            minPrice = azurePrice;
        } else {
            cheapestProvider = CloudProvider.GCP;
            minPrice = gcpPrice;
        }
        String cheapest = cheapestProvider.name();

        double maxPrice = Math.max(awsPrice, Math.max(azurePrice, gcpPrice));
        double diff = maxPrice - minPrice;

        String recommendation = String.format(
                "%s를 권장합니다. 동일한 기능 대비 %.0f%% 저렴합니다.",
                cheapest,
                maxPrice > 0 ? (diff / maxPrice) * 100 : 0
        );

        return ComparisonSummary.builder()
                .cheapest_provider(cheapest)
                .price_difference(diff)
                .recommendation(recommendation)
                .build();
    }

    private double getMonthlyCost(CloudServiceResult result) {
        if (result == null || result.getPricing() == null) {
            return 0.0;
        }
        return result.getPricing().getEstimated_monthly_cost() != null
                ? result.getPricing().getEstimated_monthly_cost()
                : 0.0;
    }
}