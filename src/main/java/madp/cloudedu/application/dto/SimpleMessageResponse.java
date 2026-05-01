package madp.cloudedu.application.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SimpleMessageResponse {

    private String request_id;
    private String timestamp;
    private String message;
}