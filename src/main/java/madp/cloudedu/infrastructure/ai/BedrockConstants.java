package madp.cloudedu.infrastructure.ai;

public final class BedrockConstants {

    private BedrockConstants() {}

    // Inference parameters
    public static final int MAX_TOKENS = 4096;
    public static final double TEMPERATURE = 0.3;

    // Request/Response field keys
    public static final String FIELD_SYSTEM = "system";
    public static final String FIELD_MESSAGES = "messages";
    public static final String FIELD_ROLE = "role";
    public static final String FIELD_USER = "user";
    public static final String FIELD_CONTENT = "content";
    public static final String FIELD_TEXT = "text";
    public static final String FIELD_INFERENCE_CONFIG = "inferenceConfig";
    public static final String FIELD_MAX_TOKENS = "maxTokens";
    public static final String FIELD_TEMPERATURE = "temperature";
    public static final String FIELD_OUTPUT = "output";
    public static final String FIELD_MESSAGE = "message";

    // Response JSON keys
    public static final String RESULT_FUNCTION_DESCRIPTION = "function_description";
    public static final String RESULT_AWS = "aws";
    public static final String RESULT_AZURE = "azure";
    public static final String RESULT_GCP = "gcp";
    public static final String RESULT_PRICING = "pricing";
    public static final String RESULT_SERVICE_NAME = "service_name";
    public static final String RESULT_SERVICE_CODE = "service_code";
    public static final String RESULT_DESCRIPTION = "description";
    public static final String RESULT_RELATED_FEATURES = "related_features";
    public static final String RESULT_ON_DEMAND_PRICE = "on_demand_price";
    public static final String RESULT_PRICE_UNIT = "price_unit";
    public static final String RESULT_ESTIMATED_MONTHLY_COST = "estimated_monthly_cost";

    // Content type
    public static final String CONTENT_TYPE_JSON = "application/json";
}
