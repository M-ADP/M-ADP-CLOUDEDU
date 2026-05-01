package madp.cloudedu.application.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ComparisonSummary {
    private String cheapest_provider;
    private Double price_difference;
    private String recommendation;
}