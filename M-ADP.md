# M-ADP (Military Application Deployment Platform)

M-ADP는 애플리케이션 배포·운영에 필요한 인프라 기능을 통합 제공하는 플랫폼입니다.
인증, 사용자 관리, 프로젝트, 앱 배포, DNS, 리소스 관리, 모니터링 등 서비스가 개별 마이크로서비스로 구성되어 있습니다.

---

## 서비스 구성 Overview

| 서비스 | 언어 | 설명 |
|--------|------|------|
| M-ADP-AUTH | Java | 인증 서비스 |
| M-ADP-USER | Java | 사용자 서비스 |
| M-ADP-PROJECT | Python | 프로젝트 서비스 |
| M-ADP-APPLICATION-DEPLOYMENT | Java | 앱 배포 서비스 |
| M-ADP-RESOURCE-MANAGER | Python | Kubernetes 리소스 관리 |
| M-ADP-DNS | Python | DNS 관리 서비스 |
| M-ADP-MONITORING | Python | 모니터링 서비스 |
| M-ADP-PerformOps | Python | 성능 테스트 운영 |
| M-ADP-ChatOps | Python | ChatOps 자동화 |
| M-ADP-DOCKER-FILE-GENERATOR | Python | Dockerfile 자동 생성 |
| M-ADP-GITHUB-ACTIONS | - | CI/CD 워크플로우 |
| M-ADP-CLIENT | TypeScript (Next.js) | 프론트엔드 |

---

## 기능 상세

### 1. AUTH — 인증 서비스

사용자 로그인 및 토큰 기반 인증을 담당합니다.

- JWT 기반 인증 토큰 발급 및 검증
- 타 서비스에서 `X-User-Id`, `X-User-Role` 헤더로 사용자 식별
- Spring Boot + Gradle 기반 Java 서비스

---

### 2. USER — 사용자 서비스

사용자 계정 정보를 관리합니다.

- 사용자 생성·조회·수정·삭제
- Spring Boot + Gradle 기반 Java 서비스

---

### 3. PROJECT — 프로젝트 서비스

프로젝트 단위로 리소스·멤버·권한을 관리합니다.

**프로젝트 CRUD**
- `POST /projects` — 프로젝트 생성 (CPU, 메모리, 디스크 리소스 한도 설정)
- `GET /projects` — 프로젝트 목록 조회 (커서 기반 페이지네이션)
- `GET /projects/{project_id}` — 프로젝트 상세 조회
- `DELETE /projects/{project_id}` — 프로젝트 삭제
- `PATCH /projects/{project_id}/name` — 프로젝트명 수정
- `PATCH /projects/{project_id}/resource` — 리소스 할당량 수정

**프로젝트 조회/검증**
- `GET /projects/available` — 사용자 접근 가능 여부 확인
- `GET /projects/owner` — 소유자 여부 확인
- `GET /projects/resource-limit` — 리소스 한도 조회

**멤버 관리**
- `GET /projects/{project_id}/members` — 멤버 목록 조회
- `POST /projects/{project_id}/members` — 멤버 추가
- `DELETE /projects/{project_id}/members/{target_user_id}` — 멤버 제거
- `PATCH /projects/{project_id}/owner` — 소유권 이전

**리소스 규격**
- vCPU: 0.1 ~ 4
- 메모리: 0.032 ~ 4 GB
- 디스크: 0.032 ~ 50 GB

**응답 데이터**: 배포 상태, CPU/메모리/디스크/네트워크 사용량, 포트 구성 포함

---

### 4. APPLICATION DEPLOYMENT — 앱 배포 서비스

Kubernetes Deployment 기반 애플리케이션 생명주기를 관리합니다.

**앱 기본 관리**
- `POST /apps` — 앱 생성 (컨테이너 이미지, CPU/메모리/디스크, 포트 지정)
- `DELETE /apps` — 앱 삭제
- `GET /apps` — 프로젝트 내 앱 상태 목록 조회

**설정 변경**
- `PATCH /apps/github` — GitHub 레포지토리 연동 설정
- `PATCH /apps/resources` — CPU·메모리·디스크 할당 변경

**모니터링**
- `GET /apps/logs` — 앱 로그 조회
- `GET /apps/status` — 리소스 사용 메트릭 조회 (pod 수, CPU/메모리 사용률)
- `GET /apps/details` — 앱 상세 정보 조회

**리소스 규격**
- CPU: 0.1 ~ 4 vCPU
- 메모리: 512 ~ 2048 MB
- 디스크: 2 ~ 16 GB

---

### 5. RESOURCE MANAGER — Kubernetes 리소스 관리

Kubernetes 리소스를 추상화하여 내부 서비스에 의미 있는 단위 작업을 제공하는 컨트롤 플레인입니다.

**관리 대상 리소스**
- Namespace, ServiceAccount, Role/RoleBinding, ConfigMap
- Deployment, StatefulSet, DaemonSet, Job, CronJob
- PersistentVolumeClaim, Service, ResourceQuota

**앱(Deployment) 관리** (`/apps`)
- `POST /{project_id}` — 앱 배포 생성 (컨테이너 이미지, 리소스 한도)
- `DELETE /{project_id}/{name}` — 앱 삭제
- `PATCH /{project_id}/{name}` — CPU·메모리·레플리카 수 변경

**스케일링**
- `PATCH /{project_id}/{name}/auto-scale` — HPA 기반 자동 스케일링 설정 (CPU/메모리 임계값)
- `PATCH /{project_id}/{name}/fixed-scale` — 고정 레플리카 수 설정 (HPA 제거)

**로그 및 이벤트**
- `GET /{project_id}/{name}/logs` — pod 로그 조회 (tail 라인 수, 시간 범위, 타임스탬프 옵션)
- `GET /{project_id}/{name}/events` — Deployment·ReplicaSet·Pod 이벤트 조회
- `GET /{project_id}/resource` — 다수 Deployment 리소스 상태 조회

**시크릿 관리** (Vault 연동)
- `POST /{project_id}/{name}/secrets` — Vault 시크릿 생성 (policy·role 자동 설정)
- `DELETE /{project_id}/{name}/secrets/{secret_name}` — 시크릿 삭제 및 policy 정리

**환경변수 관리** (ConfigMap)
- `POST /{project_id}/{name}/environment` — 환경변수 추가 (기존 데이터와 병합)
- `PUT /{project_id}/{name}/environment` — 환경변수 전체 교체
- `DELETE /{project_id}/{name}/environment` — ConfigMap 전체 삭제

**프로젝트 리소스 관리**
- `GET /{name}/resource` — 프로젝트 리소스 상태 조회
- `PATCH /{name}/resource` — 프로젝트 리소스 쿼터 수정
- `POST /{name}/ports` — 서비스 포트 오픈
- `PUT /{name}/ports/{port_id}` — 포트 설정 변경
- `DELETE /{name}/ports/{port_id}` — 포트 닫기
- `POST /{name}/dns` — DNS 레코드 생성
- `DELETE /{name}/dns-records/{dns_id}` — DNS 레코드 삭제
- `PATCH /{name}/dns-records/{dns_id}` — DNS 레코드 수정
- `PATCH /{name}/dns-records/{dns_id}/port` — DNS와 서비스 포트 바인딩

**설계 원칙**
- 번들 작업(Bundle API): 의존성 순서 보장, 멱등성, 부분 실패 처리, 전 과정 관찰 가능
- 시크릿은 실제 값이 아닌 "접근 구조(ServiceAccount-to-Vault 연결)"만 관리

---

### 6. DNS — DNS 관리 서비스

배포된 앱에 대한 서브도메인 DNS 레코드를 관리합니다. PROJECT OWNER 전용 기능입니다.

- `POST /{deployment_id}` — DNS 생성 (프로젝트 소유자 전용)
- `PUT /{dns_id}` — DNS 서브도메인 수정 (소유자 전용)
- `DELETE /{dns_id}` — DNS 삭제 (소유자 전용)
- `GET /{project_id}` — DNS 목록 조회 (커서 페이지네이션, limit 1~100, 기본 20)

---

### 7. MONITORING — 모니터링 서비스

앱 배포 상태 및 리소스 사용량을 수집·조회합니다.

- 앱 배포 단위 모니터링 엔드포인트 (`api/v1/app_deployment`)
- FastAPI 기반, 버전 관리 API 구조 (`v1/`)
- 예외 핸들러 및 라우터 분리 설계

---

### 8. PerformOps — 성능 테스트 운영

앱에 대한 성능 테스트(부하 테스트)를 실행하고 결과를 관리합니다.

- `GET /{project_id}` — 성능 테스트 목록 조회 (커서 페이지네이션)
- `POST /{project_id}/{app_deployment_name}` — 성능 테스트 시작
- `POST /{performops_id}/approve` — 테스트 계획 승인 및 실행 (action_ids 지정으로 순서 실행)

---

### 9. ChatOps — ChatOps 자동화

채팅 기반 운영 자동화 서비스로, 애플리케이션·모니터링·프로젝트 관련 API 명세를 YAML로 관리합니다.

- `apis/application.yaml` — 앱 배포 관련 ChatOps API 정의
- `apis/monitoring.yaml` — 모니터링 관련 ChatOps API 정의
- `apis/project.yaml` — 프로젝트 관련 ChatOps API 정의
- AI 레지스트리(`ai_registry`) 포함 — AI 모델/서비스 연동

---

### 10. DOCKER FILE GENERATOR — Dockerfile 자동 생성

프로젝트 언어·환경에 맞는 Dockerfile을 자동으로 생성합니다.

- Python 기반, uv 패키지 매니저 사용
- CI/CD 파이프라인 연동

---

### 11. GITHUB ACTIONS — CI/CD

전체 M-ADP 서비스의 공통 GitHub Actions 워크플로우를 제공합니다.

- 빌드·테스트·배포 파이프라인 워크플로우 공통화

---

### 12. CLIENT — 프론트엔드

M-ADP 플랫폼의 웹 UI입니다.

- Next.js + TypeScript
- pnpm 패키지 매니저
- Cloudflare Workers / AWS Lambda 배포 지원 (`open-next.config.ts`)
- Geist 폰트 자동 최적화

---

## 공통 인증 방식

모든 서비스는 헤더 기반 사용자 식별을 사용합니다.

```
X-User-Id: {사용자 ID}
X-User-Role: {사용자 역할}
```

## 공통 응답 형식

```json
{
  "message": "ok",
  "data": { ... }
}
```

커서 기반 페이지네이션:
```json
{
  "cursor": "다음 페이지 커서 ID",
  "limit": 20
}
```
