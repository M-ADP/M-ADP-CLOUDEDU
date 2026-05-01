package madp.cloudedu.application.dto;

import lombok.Getter;
import lombok.Builder;

import java.util.List;

@Getter
@Builder
public class CloudServiceResult {

    private String service_name;
    private String service_code;
    private String description;
    private List<String> related_features;
    private PricingInfo pricing;
}