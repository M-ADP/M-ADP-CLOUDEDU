package madp.cloudedu.application.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PricingInfo {
    private Double on_demand_price;
    private String price_unit;
    @Builder.Default
    private String currency = "USD";
    private Double estimated_monthly_cost;
}