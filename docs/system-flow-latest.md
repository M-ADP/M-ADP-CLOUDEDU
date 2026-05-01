# CloudEdu System Flow (Latest)

## 개요

CloudEdu는 M-ADP(Military Application Deployment Platform)의 기능 타입과 자원량을 입력받아, AWS Bedrock AI를 통해 AWS / Azure / GCP 클라우드 서비스를 매핑하고 **예상 비용을 AI가 직접 산정**하여 반환하는 시스템입니다.

> **주의:** 가격 정보는 외부 Pricing API를 호출하지 않으며, **AI 모델이 자원량을 기반으로 추정**합니다.

---

## 시스템 아키텍처

```
Presentation Layer   →   Application Layer   →   Infrastructure Layer
CloudComparisonController  →  AiCloudComparisonUseCase  →  OpenAiClientAdapter
                                                               ↓
                                                         AWS Bedrock
                                                    (Amazon Nova Lite v1)
```

### 레이어 설명

| 레이어 | 클래스 | 역할 |
|--------|--------|------|
| Presentation | `CloudComparisonController` | HTTP 요청 수신, 응답 반환 |
| Application | `AiCloudComparisonUseCase` | 비즈니스 로직, 응답 형태 분기 |
| Infrastructure | `OpenAiClientAdapter` | AWS Bedrock 호출, AI 응답 파싱 |
| Domain | `CloudProvider`, `MadpFunction` | 값 객체 |

---

## 시퀀스 다이어그램

```mermaid
sequenceDiagram
    participant C as 클라이언트
    participant CT as CloudComparisonController
    participant UC as AiCloudComparisonUseCase
    participant AI as OpenAiClientAdapter
    participant BD as AWS Bedrock<br/>(Nova Lite)

    C->>CT: POST /api/v1/cloud-comparison
    CT->>UC: execute(CloudComparisonRequest)
    UC->>AI: analyzeCloudComparison(request)

    Note over AI: Mono.fromCallable()<br/>boundedElastic 스레드풀

    AI->>BD: InvokeModelRequest<br/>(system prompt + user prompt)
    BD-->>AI: InvokeModelResponse<br/>(output.message.content[0].text)

    AI->>AI: parseResponse() → extractJson()<br/>→ AiAnalysisResult
    AI-->>UC: Mono<AiAnalysisResult>

    UC->>UC: buildResponse()<br/>response_type 분기

    alt response_type == "detailed"
        UC-->>CT: CloudComparisonResponse
    else response_type == "simple"
        UC-->>CT: SimpleMessageResponse
    end

    CT-->>C: HTTP 200 OK
```

---

## 데이터 흐름 상세

### 1단계 — 클라이언트 요청

```
POST /api/v1/cloud-comparison
```

```json
{
  "function_type": "AUTH",
  "resource_params": {
    "monthly_requests": 100000,
    "v_cpu_count": 2,
    "memory_gb": 4
  },
  "region": "ap-northeast-1",
  "response_type": "detailed"
}
```

**ResourceParams 전체 필드:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `storage_size_gb` | Integer | 스토리지 크기 (GB) |
| `monthly_requests` | Integer | 월간 요청 수 |
| `data_transfer_gb` | Integer | 데이터 전송량 (GB) |
| `compute_instance_type` | String | 컴퓨트 인스턴스 타입 |
| `database_size_gb` | Integer | DB 크기 (GB) |
| `v_cpu_count` | Integer | vCPU 수 |
| `memory_gb` | Integer | 메모리 (GB) |
| `network_gbps` | Integer | 네트워크 대역폭 (Gbps) |

---

### 2단계 — AWS Bedrock AI 호출

**실제 연동 서비스:** OpenAI가 아닌 **AWS Bedrock (Amazon Nova Lite v1)**

| 설정 항목 | 값 |
|----------|----|
| 모델 ID | `apac.amazon.nova-lite-v1:0` |
| 리전 | `ap-northeast-2` (서울) |
| maxTokens | 4096 |
| temperature | 0.3 (일관성 우선) |

**AI에게 전달하는 정보:**
- M-ADP 기능 타입 (`function_type`)
- 자원량 (`resource_params`)
- 리전 (`region`)

**시스템 프롬프트에 정의된 M-ADP 기능 목록:**

| 기능 코드 | AWS | Azure | GCP |
|-----------|-----|-------|-----|
| `AUTH` | AWS Cognito | Azure AD B2C | GCP Identity Platform |
| `USER` | Cognito User Pools | Azure Active Directory | GCP Cloud Identity |
| `PROJECT` | Organizations + IAM | Management Groups | Resource Manager |
| `APPLICATION DEPLOYMENT` | Elastic Beanstalk | App Service | App Engine |
| `RESOURCE MANAGER (K8s)` | EKS | AKS | GKE |
| `DNS` | Route 53 | Azure DNS | Cloud DNS |
| `MONITORING` | CloudWatch | Azure Monitor | Cloud Monitoring |
| `PerformOps` | Load Testing / FIS | Azure Load Testing | Cloud Load Testing |
| `ChatOps` | AWS Chatbot | Azure Bot Service | Dialogflow CX |

---

### 3단계 — AI 응답 파싱

**Bedrock 응답 구조:**
```
output.message.content[0].text
  → JSON 문자열 (마크다운 코드블록 제거 후 파싱)
```

**AI가 반환하는 JSON 구조:**
```json
{
  "function_description": "인증 및 사용자 관리 서비스입니다.",
  "aws": {
    "service_name": "AWS Cognito",
    "service_code": "Cognito",
    "description": "사용자 인증 및 권한 부여 서비스",
    "related_features": ["OAuth 2.0", "MFA", "소셜 로그인"],
    "pricing": {
      "on_demand_price": 0.0055,
      "price_unit": "per MAU",
      "estimated_monthly_cost": 55.0
    }
  },
  "azure": { ... },
  "gcp": { ... }
}
```

> **가격 산정 방식:** 외부 Pricing API 미사용. AI 모델이 `resource_params`를 바탕으로 예상 월 비용을 직접 추정합니다.

**파싱 실패 시 기본값 (Fallback):**
- AWS: Amazon S3 / $25.0/월
- Azure: Blob Storage / $25.0/월
- GCP: Cloud Storage / $25.0/월

---

### 4단계 — 응답 생성 (response_type 분기)

#### detailed 응답 (CloudComparisonResponse)

```json
{
  "request_id": "550e8400-e29b-41d4-a716-446655440000",
  "timestamp": "2025-01-01T12:00:00Z",
  "function_type": "AUTH",
  "function_description": "인증 및 사용자 관리 서비스입니다.",
  "resource_params": { ... },
  "results": {
    "aws": {
      "service_name": "AWS Cognito",
      "service_code": "Cognito",
      "description": "사용자 인증 및 권한 부여 서비스",
      "related_features": ["OAuth 2.0", "MFA", "소셜 로그인"],
      "pricing": {
        "on_demand_price": 0.0055,
        "price_unit": "per MAU",
        "currency": "USD",
        "estimated_monthly_cost": 55.0
      }
    },
    "azure": { ... },
    "gcp": { ... }
  },
  "summary": {
    "cheapest_provider": "GCP",
    "price_difference": 5.0,
    "recommendation": "GCP를 권장합니다. 동일한 기능 대비 10% 저렴합니다."
  }
}
```

**Summary 산정 로직:**
- `cheapest_provider`: 세 provider 중 `estimated_monthly_cost` 최솟값
- `price_difference`: 최댓값 - 최솟값
- `recommendation`: `(차이 / 최댓값) * 100` 퍼센트로 한국어 권장 문구 생성

#### simple 응답 (SimpleMessageResponse)

```json
{
  "request_id": "550e8400-e29b-41d4-a716-446655440000",
  "timestamp": "2025-01-01T12:00:00Z",
  "message": "M-ADP 기능: AUTH\n\nAWS: AWS Cognito (Cognito)\n  예상 비용: $55.0/월\nAzure: Azure AD B2C (ADB2C)\n  예상 비용: $50.0/월\nGCP: GCP Identity Platform (IdentityPlatform)\n  예상 비용: $50.0/월\n\nGCP를 권장합니다. 동일한 기능 대비 10% 저렴합니다."
}
```

---

## API 엔드포인트

### 클라우드 비교 분석

```
POST /api/v1/cloud-comparison
Content-Type: application/json
```

### 헬스체크

```
GET /api/v1/cloud-comparison/health
→ 200 OK: "OK"
```

---

## 폴더 구조

```
src/main/java/madp/cloudedu/
├── presentation/
│   └── controller/
│       └── CloudComparisonController.java      # REST Controller (Reactive)
├── application/
│   ├── usecase/
│   │   └── AiCloudComparisonUseCase.java       # 비즈니스 로직, 응답 분기
│   └── dto/
│       ├── CloudComparisonRequest.java          # 요청 DTO
│       ├── CloudComparisonResponse.java         # detailed 응답 DTO
│       ├── SimpleMessageResponse.java           # simple 응답 DTO
│       ├── ResourceParams.java                  # 자원량 DTO
│       ├── AiAnalysisResult.java               # AI 파싱 결과 (내부용)
│       ├── CloudServiceResult.java             # 단일 클라우드 서비스 결과
│       ├── CloudServiceResults.java            # AWS/Azure/GCP 묶음
│       ├── PricingInfo.java                    # 가격 정보
│       └── ComparisonSummary.java              # 비교 요약
├── infrastructure/
│   └── ai/
│       └── OpenAiClientAdapter.java            # AWS Bedrock 연동 (이름 주의)
└── domain/
    ├── vo/
    │   ├── CloudProvider.java                  # AWS/AZURE/GCP Enum
    │   └── MadpFunction.java                   # M-ADP 기능 값 객체
    └── exception/
        ├── GlobalExceptionHandler.java         # 전역 예외 처리 (HTTP 500)
        ├── CloudMappingNotFoundException.java  # (미사용)
        └── PricingDataNotFoundException.java   # (미사용)
```

---

## 설정

```properties
spring.application.name=cloudedu
server.port=8080

# AI (AWS Bedrock)
ai.model=apac.amazon.nova-lite-v1:0
ai.bedrock.region=ap-northeast-2
ai.bedrock.access-key=...
ai.bedrock.secret-key=...

# Logging
logging.level.madp.cloudedu=DEBUG
logging.level.org.springframework.web.reactive=DEBUG
```

---

## 현재 구현 상태 및 특이사항

| 항목 | 상태 |
|------|------|
| 데이터베이스 | ❌ 없음 (완전 stateless) |
| 외부 가격 API 연동 | ❌ 없음 (AI 추정값 사용) |
| 입력 유효성 검증 | ❌ @Valid 미적용 |
| 테스트 코드 | ⚠️ 컨텍스트 로드 테스트만 존재 |
| Reactive | ✅ Project Reactor (Mono) |
| AI 장애 시 Fallback | ✅ 기본값(S3/Blob/CloudStorage) 반환 |
| 클래스명 | ⚠️ `OpenAiClientAdapter`이지만 실제로는 AWS Bedrock 사용 |