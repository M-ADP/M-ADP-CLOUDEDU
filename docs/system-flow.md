# CloudEdu System Flow

## 개요
CloudEdu는 M-ADP의 기능과 자원량을 AI를 통해 분석하여, AWS, Azure, GCP 클라우드 서비스와 매핑 및 가격을 비교해주는 시스템입니다.

## 시스템 아키텍처

```mermaid
flowchart TD
    subgraph Client["클라이언트"]
        A[Client Request<br/>function_type, resource_params]
    end

    subgraph Backend["CloudEdu Backend"]
        B[CloudComparisonController]
        C[AiCloudComparisonUseCase]
        D[OpenAiClientAdapter]
    end

    subgraph AI["AI Service"]
        E[OpenAI Compatible API<br/>기능 매핑 + 가격 분석]
    end

    A --> B
    B --> C
    C --> D
    D --> E
    E --->|JSON 분석 결과| C
    C --> B

    style Client fill:#e1f5fe
    style Backend fill:#fff3e0
    style AI fill:#f3e5f5
```

## 시퀀스 다이어그램

```mermaid
sequenceDiagram
    participant C as 클라이언트
    participant BE as Backend
    participant AI as AI Service

    C->>BE: POST /api/v1/cloud-comparison<br/>{function_type, resource_params, response_type}
    BE->>BE: CloudComparisonRequest 파싱
    BE->>AI: AI 분석 요청<br/>M-ADP 기능 + 자원량
    AI-->>BE: AI 분석 결과<br/>JSON: aws, azure, gcp 서비스 정보
    BE->>C: response_type에 따른 응답<br/>detailed: CloudComparisonResponse<br/>simple: SimpleMessageResponse
```

## 요청/응답 상세

### 요청 DTO (CloudComparisonRequest)

```json
{
  "function_type": "OBJECT_STORAGE",
  "resource_params": {
    "storage_size_gb": 1000,
    "monthly_requests": 100000,
    "data_transfer_gb": 500,
    "compute_instance_type": null,
    "database_size_gb": null
  },
  "region": "ap-northeast-1",
  "response_type": "detailed"
}
```

| 필드 | 타입 | 설명 |
|------|------|------|
| function_type | string | M-ADP 기능 타입 (예: OBJECT_STORAGE, COMPUTE, DATABASE) |
| resource_params | object | 자원량 정보 |
| region | string | 대상 리전 (기본값: ap-northeast-1) |
| response_type | string | 응답 타입: "detailed" 또는 "simple" (기본값: detailed) |

### 응답 DTO - detailed (CloudComparisonResponse)

```json
{
  "request_id": "550e8400-e29b-41d4-a716-446655440000",
  "timestamp": "2025-01-01T12:00:00Z",
  "function_type": "OBJECT_STORAGE",
  "resource_params": {
    "storage_size_gb": 1000,
    "monthly_requests": 100000,
    "data_transfer_gb": 500
  },
  "results": {
    "aws": {
      "service_name": "Amazon S3",
      "service_code": "AmazonS3",
      "description": "オブジェクトストレージサービス",
      "related_features": ["静的ホスティング", "CDN統合", "ライフサイクル管理", "アクセス制御"],
      "pricing": {
        "on_demand_price": 0.025,
        "price_unit": "per GB-month",
        "currency": "USD",
        "estimated_monthly_cost": 25.0
      }
    },
    "azure": {
      "service_name": "Azure Blob Storage",
      "service_code": "BlobStorage",
      "description": "オブジェクトストレージサービス",
      "related_features": ["静的ホスティング", "CDN統合", "階層化ストレージ", "アクセス制御"],
      "pricing": {
        "on_demand_price": 0.02,
        "price_unit": "per GB-month",
        "currency": "USD",
        "estimated_monthly_cost": 20.0
      }
    },
    "gcp": {
      "service_name": "Cloud Storage",
      "service_code": "CloudStorage",
      "description": "オブジェクトストレージサービス",
      "related_features": ["静的ホスティング", "CDN統合", "オブジェクトLifecycle", "IAM統合"],
      "pricing": {
        "on_demand_price": 0.02,
        "price_unit": "per GB-month",
        "currency": "USD",
        "estimated_monthly_cost": 20.0
      }
    }
  },
  "summary": {
    "cheapest_provider": "AZURE",
    "price_difference": 5.0,
    "recommendation": "AZURE를 권장합니다. 동일한 기능 대비 20% 저렴합니다."
  }
}
```

### 응답 DTO - simple (SimpleMessageResponse)

```json
{
  "request_id": "550e8400-e29b-41d4-a716-446655440000",
  "timestamp": "2025-01-01T12:00:00Z",
  "message": "M-ADP 기능: OBJECT_STORAGE\n\nAWS: Amazon S3 (AmazonS3)\n  예상 비용: $25.0/월\nAzure: Azure Blob Storage (BlobStorage)\n  예상 비용: $20.0/월\nGCP: Cloud Storage (CloudStorage)\n  예상 비용: $20.0/월\n\nAZURE를 권장합니다. 동일한 기능 대비 20% 저렴합니다."
}
```

## AI 연동 설계

### 시스템 프롬프트
```
당신은 클라우드 서비스 비교 전문가입니다.
M-ADP 기능과 자원량을 분석하여 AWS, Azure, GCP의 유사 서비스를 매핑해주세요.
모든 description과 related_features는 반드시 한국어로 작성해주세요.
```

### AI 요청 메시지 형식

```json
{
  "model": "gpt-4o",
  "messages": [
    {
      "role": "system",
      "content": "당신은 클라우드 서비스 비교 전문가입니다. M-ADP 기능과 자원량을 분석하여 AWS, Azure, GCP의 유사 서비스를 매핑해주세요."
    },
    {
      "role": "user", 
      "content": "M-ADP 기능: OBJECT_STORAGE\n자원량: {\"storage_size_gb\": 1000, \"monthly_requests\": 100000, \"data_transfer_gb\": 500}\n\n위 기능을 분석하여 AWS, Azure, GCP의 해당 서비스를 매핑해주세요. 모든 description과 related_features는 반드시 한국어로 작성해주세요. 응답은 다음 JSON 형식을 따르세요:\n{\"aws\": {\"service_name\", \"service_code\", \"description\", \"related_features\": [], \"pricing\": {\"on_demand_price\", \"price_unit\", \"estimated_monthly_cost\"}}, \"azure\": {...}, \"gcp\": {...}}"
    }
  ]
}
```

### AI 응답 파싱 구조 (snake_case)

```json
{
  "aws": {
    "service_name": "Amazon S3",
    "service_code": "AmazonS3",
    "description": "객체 스토리지 서비스",
    "related_features": ["정적 호스팅", "CDN 통합", "생명주기 관리"],
    "pricing": {
      "on_demand_price": 0.025,
      "price_unit": "per GB-month",
      "estimated_monthly_cost": 25.0
    }
  },
  "azure": {...},
  "gcp": {...}
}
```

## 폴더 구조

```
src/main/java/madp/cloudedu/
├── application/
│   ├── dto/
│   │   ├── CloudComparisonRequest.java     # 요청 DTO (snake_case)
│   │   ├── CloudComparisonResponse.java     # 상세 응답 DTO
│   │   ├── SimpleMessageResponse.java     # 심플 메시지 응답 DTO
│   │   ├── ResourceParams.java            # 자원량 DTO
│   │   ├── CloudServiceResult.java        # 클라우드 서비스 결과
│   │   ├── CloudServiceResults.java       # AWS/Azure/GCP 결과 묶음
│   │   ├── PricingInfo.java               # 가격 정보
│   │   ├── ComparisonSummary.java         # 비교 요약
│   │   └── AiAnalysisResult.java          # AI 파싱 결과
│   └── usecase/
│       └── AiCloudComparisonUseCase.java   # AI 응답 → Response 변환
├── infrastructure/
│   └── ai/
│       └── OpenAiClientAdapter.java       # OpenAI API 연동
└── presentation/
    └── controller/
        └── CloudComparisonController.java   # REST Controller
```

## 데이터 흐름

| 단계 | 구성요소 | 설명 |
|------|----------|------|
| 1 | Controller | CloudComparisonRequest 수신 (function_type, resource_params, response_type) |
| 2 | UseCase | response_type 분기: "simple" → SimpleMessageResponse, "detailed" → CloudComparisonResponse |
| 3 | AI Adapter | OpenAI API 호출 후 snake_case JSON 파싱 |
| 4 | Response | response_type에 맞는 DTO 반환 |

## API Endpoint

### 비교 분석 요청

```
POST /api/v1/cloud-comparison
Content-Type: application/json

{
  "function_type": "OBJECT_STORAGE",
  "resource_params": {
    "storage_size_gb": 1000,
    "monthly_requests": 100000,
    "data_transfer_gb": 500
  },
  "region": "ap-northeast-1",
  "response_type": "detailed"
}
```

## 설정

```properties
# Application
spring.application.name=cloudedu
server.port=8080

# AI Configuration
ai.endpoint=https://api.openai.com/v1
ai.model=gpt-4o

# Logging
logging.level.madp.cloudedu=DEBUG
logging.level.org.springframework.web.reactive=DEBUG
```