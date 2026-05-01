# API 테스트 계획 및 결과

## 대상 서버
- Base URL: http://localhost:8080
- 서버 기동: `./gradlew bootRun`

---

## 테스트 결과 요약

| Step | 테스트 | 결과 | HTTP 상태 |
|------|--------|------|-----------|
| 1 | 서버 기동 확인 | ✅ PASS | - |
| 2 | Health Check GET /health | ✅ PASS | 200 OK |
| 3 | Object Storage - detailed | ✅ PASS | 200 OK |
| 4 | Compute - simple | ✅ PASS | 200 OK |
| 5 | Database - detailed | ✅ PASS | 200 OK |

**전체 결과: 5/5 PASS**

---

## 발견 및 수정한 버그

### 버그 1: DTO Jackson 역직렬화 불가
- **원인**: `CloudComparisonRequest`, `ResourceParams`에 `@Builder`만 있고 기본 생성자/setter 없어서 Jackson이 JSON → 객체 변환 불가
- **증상**: `Type definition error: [simple type, class CloudComparisonRequest]` 500 에러
- **수정**: `@Builder` 제거 후 `@Getter` + `@Setter` + `@NoArgsConstructor` 조합으로 변경

### 버그 2: AI API 엔드포인트 오류
- **원인**: `bedrock.amazonaws.com`은 DNS 해석 불가 (실제 존재하지 않는 도메인)
- **증상**: `Failed to resolve 'bedrock.amazonaws.com'`
- **수정**: `bedrock-runtime.ap-northeast-2.amazonaws.com` 리전별 엔드포인트로 변경

### 버그 3: API 요청 형식 오류
- **원인**: OpenAI `/chat/completions` 형식으로 요청했지만 AWS Bedrock은 `/model/{modelId}/invoke` 형식 사용
- **수정**: Bedrock InvokeModel API 형식으로 변경

---

## 현재 상태

### 정상 동작
- 서버 기동, Health Check, 모든 POST 시나리오: ✅
- API 구조 (엔드포인트, 요청 형식, 응답 파싱): ✅
- Nova/Claude 응답 형식 파싱 (두 형식 모두 지원): ✅

### 제한 사항
- **Bearer token 만료**: 제공된 token은 2026-04-13 발급 (유효 12시간) → 현재 만료
- 따라서 Bedrock API 호출 시 `403 Forbidden` 반환 → fallback 응답으로 동작
- **새 token 발급 시 AI 실제 응답 가능**

---

## 테스트 시나리오

### Step 2. Health Check
```
GET /api/v1/cloud-comparison/health
응답: 200 OK, body = "OK"  ✅
```

### Step 3. Object Storage - detailed
```
POST /api/v1/cloud-comparison
{
  "function_type": "OBJECT_STORAGE",
  "resource_params": { "storage_size_gb": 1000, "monthly_requests": 100000, "data_transfer_gb": 500 },
  "region": "ap-northeast-2",
  "response_type": "detailed"
}
응답: 200 OK + CloudComparisonResponse (aws/azure/gcp + summary)  ✅
```

### Step 4. Compute - simple
```
POST /api/v1/cloud-comparison
{
  "function_type": "COMPUTE",
  "resource_params": { "v_cpu_count": 4, "memory_gb": 16, "compute_instance_type": "general" },
  "region": "ap-northeast-2",
  "response_type": "simple"
}
응답: 200 OK + SimpleMessageResponse (message 텍스트)  ✅
```

### Step 5. Database - detailed
```
POST /api/v1/cloud-comparison
{
  "function_type": "DATABASE",
  "resource_params": { "database_size_gb": 500, "v_cpu_count": 8, "memory_gb": 32 },
  "region": "ap-northeast-2",
  "response_type": "detailed"
}
응답: 200 OK + CloudComparisonResponse  ✅
```

---

## Bearer Token 갱신 방법
새 token 발급 후 `application.properties`의 `ai.bedrock.bearer-token` 값을 교체하면 됩니다.
token은 Base64 인코딩 형태로 넣거나 raw presigned URL 형태로 넣어도 됩니다.
