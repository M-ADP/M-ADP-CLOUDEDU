package madp.cloudedu.application.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CloudComparisonResponse {

    private String request_id;
    private String timestamp;
    private String function_type;
    private String function_description;
    private ResourceParams resource_params;
    private CloudServiceResults results;
    private ComparisonSummary summary;
}