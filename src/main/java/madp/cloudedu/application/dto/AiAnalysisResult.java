package madp.cloudedu.application.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AiAnalysisResult {
    private String function_description;
    private CloudServiceResult aws;
    private CloudServiceResult azure;
    private CloudServiceResult gcp;
}