package madp.cloudedu.infrastructure.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import madp.cloudedu.application.dto.AiAnalysisResult;
import madp.cloudedu.application.dto.CloudComparisonRequest;
import madp.cloudedu.application.dto.CloudServiceResult;
import madp.cloudedu.application.dto.PricingInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelResponse;

import java.util.List;
import java.util.Map;

import static madp.cloudedu.infrastructure.ai.BedrockConstants.*;

@Slf4j
@Component
public class OpenAiClientAdapter {

    private final BedrockRuntimeClient bedrockClient;
    private final String model;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OpenAiClientAdapter(
            @Value("${ai.model}") String model,
            @Value("${ai.bedrock.region}") String region,
            @Value("${ai.bedrock.access-key}") String accessKey,
            @Value("${ai.bedrock.secret-key}") String secretKey) {
        this.model = model;
        this.bedrockClient = BedrockRuntimeClient.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)))
                .build();
        log.info("Bedrock client initialized: region={}, model={}", region, model);
    }

    public Mono<AiAnalysisResult> analyzeCloudComparison(CloudComparisonRequest request) {
        return Mono.fromCallable(() -> invokeModel(request))
                .subscribeOn(Schedulers.boundedElastic())
                .doOnError(e -> log.error("AI API error: {}", e.getMessage()))
                .onErrorReturn(createDefaultResult());
    }

    private AiAnalysisResult invokeModel(CloudComparisonRequest request) throws Exception {
        String prompt = buildPrompt(request);

        Map<String, Object> requestBody = Map.of(
                FIELD_SYSTEM, List.of(Map.of(FIELD_TEXT, getSystemPrompt())),
                FIELD_MESSAGES, List.of(
                        Map.of(FIELD_ROLE, FIELD_USER, FIELD_CONTENT, List.of(
                                Map.of(FIELD_TEXT, prompt)
                        ))
                ),
                FIELD_INFERENCE_CONFIG, Map.of(
                        FIELD_MAX_TOKENS, MAX_TOKENS,
                        FIELD_TEMPERATURE, TEMPERATURE
                )
        );

        String requestJson = objectMapper.writeValueAsString(requestBody);
        log.debug("Bedrock request: {}", requestJson);

        InvokeModelRequest invokeRequest = InvokeModelRequest.builder()
                .modelId(model)
                .contentType(CONTENT_TYPE_JSON)
                .accept(CONTENT_TYPE_JSON)
                .body(SdkBytes.fromUtf8String(requestJson))
                .build();

        InvokeModelResponse response = bedrockClient.invokeModel(invokeRequest);
        String responseJson = response.body().asUtf8String();
        log.info("Bedrock response: {}", responseJson);

        Map<String, Object> responseMap = objectMapper.readValue(responseJson, Map.class);
        return parseResponse(responseMap);
    }

    private String getSystemPrompt() {
        return """
            당신은 M-ADP(Military Application Deployment Platform) 전용 클라우드 서비스 비교 전문가입니다.

            ## M-ADP 플랫폼 기능 정의 (반드시 이 기준으로 분석하세요)

            M-ADP는 다음 핵심 서비스로 구성된 애플리케이션 배포·운영 플랫폼입니다.
            사용자가 입력한 function_type은 반드시 아래 M-ADP 기능 중 하나로 해석하여 가장 적합한 클라우드 서비스를 매핑해야 합니다.

            ### AUTH (인증 서비스)
            - JWT 기반 토큰 발급 및 검증
            - 사용자 인증, X-User-Id / X-User-Role 헤더 기반 서비스 간 식별
            - 매핑 대상: AWS Cognito / Azure AD B2C / GCP Identity Platform

            ### USER (사용자 서비스)
            - 사용자 계정 CRUD (생성·조회·수정·삭제)
            - 매핑 대상: AWS Cognito User Pools / Azure Active Directory / GCP Cloud Identity

            ### PROJECT (프로젝트 서비스)
            - 프로젝트 생성·삭제·멤버 관리·소유권 이전
            - vCPU(0.1~4), 메모리(0.032~4GB), 디스크(0.032~50GB) 리소스 할당
            - CPU/메모리/디스크/네트워크 사용량 모니터링
            - 매핑 대상: AWS Organizations+IAM / Azure Management Groups / GCP Resource Manager

            ### APPLICATION DEPLOYMENT (앱 배포 서비스)
            - 앱 생성·삭제·GitHub 연동, CPU(0.1~4)/메모리(512~2048MB)/디스크(2~16GB) 설정
            - 로그 조회, 리소스 사용 메트릭(pod 수, CPU/메모리 사용률) 조회
            - 매핑 대상: AWS Elastic Beanstalk / Azure App Service / GCP App Engine

            ### RESOURCE MANAGER (Kubernetes 리소스 관리)
            - Namespace, ServiceAccount, RBAC, ConfigMap, Deployment, StatefulSet, DaemonSet, Job, CronJob, PVC, Service, ResourceQuota 관리
            - HPA 기반 자동 스케일링 / 고정 레플리카 스케일링
            - Vault 연동 시크릿 관리, ConfigMap 환경변수 관리
            - 매핑 대상: AWS EKS / Azure AKS / GCP GKE

            ### DNS (DNS 관리 서비스)
            - 배포 앱에 서브도메인 DNS 레코드 생성·수정·삭제
            - 프로젝트 소유자(PROJECT OWNER) 전용
            - 매핑 대상: AWS Route 53 / Azure DNS / GCP Cloud DNS

            ### MONITORING (모니터링 서비스)
            - 앱 배포 단위 리소스 상태 및 메트릭 수집·조회
            - 매핑 대상: AWS CloudWatch / Azure Monitor / GCP Cloud Monitoring

            ### PerformOps (성능 테스트 운영)
            - 앱 대상 성능 테스트(부하 테스트) 실행, 계획 승인 및 순서 실행
            - 매핑 대상: AWS Load Testing(FIS) / Azure Load Testing / GCP Cloud Load Testing

            ### ChatOps (ChatOps 자동화)
            - 채팅 기반 앱 배포·모니터링·프로젝트 운영 자동화, AI 모델 레지스트리 연동
            - 매핑 대상: AWS Chatbot / Azure Bot Service / GCP Dialogflow CX

            ---

            ## 응답 규칙 (반드시 준수)

            1. function_type을 위 M-ADP 기능 목록과 대조하여 가장 적합한 기능으로 해석하세요.
            2. resource_params(CPU, 메모리, 디스크, 요청 수 등)와 region을 반영하여 예상 비용을 산정하세요.
            3. description과 related_features는 반드시 한국어로 작성하세요.
            4. related_features는 해당 M-ADP 기능과 직접 연관된 클라우드 서비스 특징을 기술하세요.
            5. 다른 설명 없이 반드시 아래 JSON 형식으로만 응답하세요.

            ## 응답 JSON 형식
            {
              "function_description": "입력된 function_type이 M-ADP에서 어떤 기능인지 한국어로 2~3문장 설명",
              "aws": {
                "service_name": "서비스명",
                "service_code": "서비스코드",
                "description": "한국어 설명",
                "related_features": ["한국어 특징1", "한국어 특징2", "한국어 특징3"],
                "pricing": {
                  "on_demand_price": 0.00,
                  "price_unit": "단위",
                  "estimated_monthly_cost": 0.0
                }
              },
              "azure": { ... },
              "gcp": { ... }
            }
            """;
    }

    private String buildPrompt(CloudComparisonRequest request) {
        return new StringBuilder()
                .append("M-ADP 기능: ").append(request.getFunction_type()).append("\n")
                .append("자원량: ").append(request.getResource_params()).append("\n")
                .append("지역: ").append(request.getRegion()).append("\n\n")
                .append("위 기능을 분석하여 AWS, Azure, GCP의 해당 서비스를 매핑해주세요.\n")
                .append("모든 description과 related_features는 반드시 한국어로 작성해주세요.\n")
                .append("JSON 형식으로만 응답하세요.")
                .toString();
    }

    @SuppressWarnings("unchecked")
    private AiAnalysisResult parseResponse(Map<String, Object> response) {
        try {
            // Nova 응답 형식: output.message.content[0].text
            String content = null;

            Object outputObj = response.get(FIELD_OUTPUT);
            if (outputObj instanceof Map) {
                Map<String, Object> output = (Map<String, Object>) outputObj;
                Object messageObj = output.get(FIELD_MESSAGE);
                if (messageObj instanceof Map) {
                    Map<String, Object> message = (Map<String, Object>) messageObj;
                    Object contentObj = message.get(FIELD_CONTENT);
                    if (contentObj instanceof List) {
                        List<Map<String, Object>> contentList = (List<Map<String, Object>>) contentObj;
                        if (!contentList.isEmpty()) {
                            content = (String) contentList.get(0).get(FIELD_TEXT);
                        }
                    }
                }
            }

            if (content == null) {
                log.warn("Could not extract content from response: {}", response);
                return createDefaultResult();
            }

            log.info("Parsed content: {}", content);
            content = extractJson(content);

            Map<String, Object> resultMap = objectMapper.readValue(content, Map.class);
            return AiAnalysisResult.builder()
                    .function_description((String) resultMap.get(RESULT_FUNCTION_DESCRIPTION))
                    .aws(parseCloudServiceResult((Map<String, Object>) resultMap.get(RESULT_AWS)))
                    .azure(parseCloudServiceResult((Map<String, Object>) resultMap.get(RESULT_AZURE)))
                    .gcp(parseCloudServiceResult((Map<String, Object>) resultMap.get(RESULT_GCP)))
                    .build();

        } catch (Exception e) {
            log.error("Failed to parse AI response: {}", e.getMessage());
            return createDefaultResult();
        }
    }

    private String extractJson(String content) {
        if (content == null) return "{}";
        content = content.trim();
        if (content.startsWith("```")) {
            int start = content.indexOf('\n');
            int end = content.lastIndexOf("```");
            if (start >= 0 && end > start) {
                content = content.substring(start + 1, end).trim();
            }
        }
        return content;
    }

    @SuppressWarnings("unchecked")
    private CloudServiceResult parseCloudServiceResult(Map<String, Object> map) {
        if (map == null) return null;

        Map<String, Object> pricingMap = (Map<String, Object>) map.get(RESULT_PRICING);
        PricingInfo pricing = null;
        if (pricingMap != null) {
            pricing = PricingInfo.builder()
                    .on_demand_price(toDouble(pricingMap.get(RESULT_ON_DEMAND_PRICE)))
                    .price_unit((String) pricingMap.get(RESULT_PRICE_UNIT))
                    .estimated_monthly_cost(toDouble(pricingMap.get(RESULT_ESTIMATED_MONTHLY_COST)))
                    .build();
        }

        return CloudServiceResult.builder()
                .service_name((String) map.get(RESULT_SERVICE_NAME))
                .service_code((String) map.get(RESULT_SERVICE_CODE))
                .description((String) map.get(RESULT_DESCRIPTION))
                .related_features((List<String>) map.get(RESULT_RELATED_FEATURES))
                .pricing(pricing)
                .build();
    }

    private Double toDouble(Object value) {
        if (value == null) return 0.0;
        if (value instanceof Double) return (Double) value;
        if (value instanceof Integer) return ((Integer) value).doubleValue();
        if (value instanceof Number) return ((Number) value).doubleValue();
        if (value instanceof String) return Double.parseDouble((String) value);
        return 0.0;
    }

    private AiAnalysisResult createDefaultResult() {
        return AiAnalysisResult.builder()
                .aws(createDefaultCloudService("Amazon S3", "AmazonS3"))
                .azure(createDefaultCloudService("Azure Blob Storage", "BlobStorage"))
                .gcp(createDefaultCloudService("Cloud Storage", "CloudStorage"))
                .build();
    }

    private CloudServiceResult createDefaultCloudService(String name, String code) {
        return CloudServiceResult.builder()
                .service_name(name)
                .service_code(code)
                .description("클라우드 스토리지 서비스")
                .related_features(List.of("스토리지", "CDN 통합"))
                .pricing(PricingInfo.builder()
                        .on_demand_price(0.025)
                        .price_unit("per GB-month")
                        .estimated_monthly_cost(25.0)
                        .build())
                .build();
    }
}
