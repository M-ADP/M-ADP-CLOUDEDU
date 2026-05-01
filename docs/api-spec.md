# CloudEdu API Documentation

## 클라우드 비교 API

### 비교 조회

**Endpoint**: `POST /api/v1/cloud-comparison`

**Request**:
```json
{
  "madpFunctionCode": "STORAGE_001",
  "madpFunctionName": "파일 스토리지"
}
```

**Response**:
```json
{
  "madpFunctionCode": "STORAGE_001",
  "madpFunctionName": "파일 스토리지",
  "awsService": {
    "cloudProvider": "AWS",
    "serviceName": "Amazon S3",
    "serviceCode": "AmazonS3",
    "description": "オブジェクトストレージサービス",
    "similarityScore": 0.95,
    "relatedFeatures": ["オブジェクトストレージ", "静的ホスティング", "数据分析存储"],
    "pricing": {
      "cloudProvider": "AWS",
      "serviceCode": "AmazonS3",
      "region": "ap-northeast-1",
      "pricingType": "OnDemand",
      "unitPrice": 0.025,
      "unit": "per GB-month",
      "currency": "USD"
    }
  },
  "azureService": {...},
  "gcpService": {...}
}
```

### GET으로 조회

**Endpoint**: `GET /api/v1/cloud-comparison/{madpFunctionCode}`

**Response**: 동일한 형태의 비교 결과