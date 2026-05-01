package madp.cloudedu.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CloudComparisonRequest {

    private String function_type;

    private ResourceParams resource_params;

    private String region = "ap-northeast-1";

    private String response_type = "detailed";
}
