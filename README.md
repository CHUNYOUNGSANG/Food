# 🍽️ 맛집 리뷰 플랫폼 (FineEat)

맛집을 검색하고 **평점 · 사진이 담긴 리뷰, 댓글 · 대댓글, 좋아요**로 소통하는 커뮤니티 플랫폼의 백엔드 REST API 입니다.

## 프로젝트 소개

맛집 정보는 카카오 Local API 로 수집해 DB 에 동기화하고, 대표 이미지는 네이버 이미지 검색으로 받아 S3 에 저장합니다. 사용자는 맛집별로 리뷰를 쓰고 댓글 · 좋아요로 소통합니다. 이메일 로그인과 **카카오 소셜 로그인**을 지원하고, 인증은 JWT Access Token + Redis Refresh Token 으로 처리합니다.

| 항목 | 내용 |
|---|---|
| 기간 | 2026.01.07 ~ 2026.04.01 (약 12주) |
| 인원 | 2명 (백엔드) |
| 핵심 | 카카오 · 네이버 연동 맛집 데이터, JWT + 카카오 OAuth, Redis 캐시 · 조회수 버퍼, S3 이미지 업로드 |
| 배포 | GitHub Actions → ECR → EC2, API 서버 `https://api.fineeat.kro.kr` |

## 주요 기능

| 기능 | 설명 |
|---|---|
| 회원 | 이메일 회원가입 · 로그인, 카카오 로그인, 프로필 이미지 · 닉네임 수정, 탈퇴 |
| 맛집 | 카카오 Local API 동기화(관리자), 통합 검색, 추천(평점) · 인기(리뷰 수) 랭킹 커서 페이지네이션 |
| 리뷰(게시글) | 평점 · 본문 · 이미지 최대 10장 · 태그, 목록 · 검색 · 회원별 조회 |
| 댓글 | 댓글 · 대댓글(자기참조), 논리 삭제로 부모가 지워져도 대댓글 유지 |
| 좋아요 | 게시글 · 댓글 좋아요 추가 · 취소 · 토글, 내가 좋아요한 목록 |
| 관리자 | 맛집 동기화, 회원 목록 (ADMIN 역할) |

전체 API 49개는 [API 명세](#api-명세)와 Swagger UI(`/swagger-ui/index.html`)에서 볼 수 있습니다.

**실행 화면**

<table>
  <tr>
    <th>메인 페이지</th>
    <th>리뷰 목록</th>
    <th>리뷰 작성</th>
  </tr>
  <tr>
    <td><img src="docs/images/main.png" width="280" alt="메인 페이지"></td>
    <td><img src="docs/images/post-list.png" width="280" alt="리뷰 목록"></td>
    <td><img src="docs/images/post-create.png" width="280" alt="리뷰 작성"></td>
  </tr>
  <tr>
    <th>카카오 로그인</th>
    <th>맛집 상세</th>
    <th>마이페이지</th>
  </tr>
  <tr>
    <td><img src="docs/images/kakao-login.png" width="280" alt="카카오 로그인"></td>
    <td><img src="docs/images/restaurant-detail.png" width="280" alt="맛집 상세"></td>
    <td><img src="docs/images/my-page.png" width="280" alt="마이페이지"></td>
  </tr>
</table>

## 기술 스택

| 분야 | 기술 |
|---|---|
| Backend | ![Java](https://img.shields.io/badge/Java-17-007396?style=flat-square&logo=openjdk&logoColor=white) ![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.7-6DB33F?style=flat-square&logo=springboot&logoColor=white) ![Spring Data JPA](https://img.shields.io/badge/Spring_Data_JPA-Hibernate-59666C?style=flat-square&logo=hibernate&logoColor=white) |
| Database | ![MySQL](https://img.shields.io/badge/MySQL-AWS_RDS-4479A1?style=flat-square&logo=mysql&logoColor=white) ![Redis](https://img.shields.io/badge/Redis-7-DC382D?style=flat-square&logo=redis&logoColor=white) |
| Security | ![Spring Security](https://img.shields.io/badge/Spring_Security-JWT-6DB33F?style=flat-square&logo=springsecurity&logoColor=white) ![Kakao](https://img.shields.io/badge/Kakao-OAuth2-FFCD00?style=flat-square&logo=kakao&logoColor=black) |
| External API | ![Kakao](https://img.shields.io/badge/Kakao-Local_·_Geo-FFCD00?style=flat-square&logo=kakao&logoColor=black) ![Naver](https://img.shields.io/badge/Naver-Image_Search-03C75A?style=flat-square&logo=naver&logoColor=white) |
| Storage | ![AWS S3](https://img.shields.io/badge/AWS-S3-569A31?style=flat-square&logo=amazons3&logoColor=white) |
| Infra / CI | ![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white) ![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-CD-2088FF?style=flat-square&logo=githubactions&logoColor=white) ![AWS EC2](https://img.shields.io/badge/AWS-ECR_·_EC2-FF9900?style=flat-square&logo=amazonec2&logoColor=white) |
| Docs | ![Swagger](https://img.shields.io/badge/Swagger-springdoc-85EA2D?style=flat-square&logo=swagger&logoColor=black) |
| Test | ![JUnit](https://img.shields.io/badge/JUnit-5-25A162?style=flat-square&logo=junit5&logoColor=white) ![Testcontainers](https://img.shields.io/badge/Testcontainers-MySQL_·_Redis-291A3F?style=flat-square&logo=testcontainers&logoColor=white) |

## 시스템 아키텍처

![시스템 아키텍처](docs/images/architecture.png)

| 구성 | 역할 |
|---|---|
| 프론트엔드 | 정적 웹 페이지(`fineeat.kro.kr`). API 서버를 HTTPS 도메인으로 호출합니다 (CORS 허용 오리진 설정) |
| Spring Boot 앱 (EC2) | REST API. Docker 컨테이너로 실행됩니다 |
| MySQL (RDS) | 회원 · 맛집 · 리뷰 · 댓글 · 태그 · 좋아요의 원본 데이터 |
| Redis | Refresh Token(TTL), 조회수 증가분 버퍼, 맛집 · 게시글 목록 캐시 |
| S3 | 리뷰 이미지(`post/`), 프로필 이미지(`profile/`), 맛집 대표 이미지 |
| 카카오 | Local API(맛집 검색 · 동기화), Geo, OAuth(소셜 로그인) |
| 네이버 | 이미지 검색으로 맛집 대표 이미지를 찾아 S3 에 저장 |
| GitHub Actions | `develop` 푸시 시 빌드(테스트 포함) → Docker 이미지 → ECR 푸시 → EC2 컨테이너 교체 |

## ERD

![ERD](docs/images/erd.png)

- **계층형 댓글**: `comment.parent_comment_id` 자기참조 + 논리 삭제(`deleted`).
- **게시글-태그 다대다**: `post_tag` 연결 테이블.
- **좋아요 중복 방지**: `post_like` · `comment_like` 에 (member_id, 대상 id) 유니크 키.

## 동작 흐름

```mermaid
flowchart LR
    U[사용자] -->|카카오 인가 코드| K[카카오 OAuth]
    K --> A[회원 조회 / 생성]
    A --> J["JWT 발급<br/>Access 30분 · Refresh 7일"]
    J -. Refresh 저장 (TTL) .-> R[(Redis)]
    U -->|리뷰 작성 · 이미지| P[PostService]
    P --> S3[(S3)]
    P --> DB[(MySQL)]
    P -. 목록 캐시 삭제 .-> R
    U -->|리뷰 조회| V[조회수 INCR]
    V -.-> R
    R -. 1분마다 증가분 반영 .-> DB
```

## 프로젝트 구조

```txt
src/main/java/project/food
├── domain/                    # 도메인별 controller · dto · entity · repository · service
│   ├── member/                # 회원, 로그인 · 토큰 재발급, 카카오 로그인
│   ├── restaurant/            # 맛집, 카카오 동기화, 추천 · 인기 랭킹
│   ├── post/                  # 리뷰(게시글), 이미지
│   ├── comment/               # 댓글 · 대댓글
│   ├── tag/                   # 태그, PostTag
│   └── like/                  # postlike · commentlike
└── global/                    # 공통
    ├── api/                   # 카카오 · 네이버 API 클라이언트
    ├── common/                # BaseTimeEntity(생성 · 수정 시각), CachedPage
    ├── config/                # Security, Swagger, JPA, Redis 캐시, Web
    ├── exception/             # ErrorCode, CustomException, @RestControllerAdvice
    ├── file/                  # S3 파일 저장
    ├── jwt/                   # JWT 발급 · 검증 필터, Refresh Token
    └── redis/                 # 조회수 · 좋아요 수 카운터
```

## 핵심 개선

- **게시글 목록 N+1**: 작성자 · 맛집은 `@EntityGraph` JOIN, 이미지 · 태그는 `default_batch_fetch_size` IN 일괄 조회 → 게시글 20개 기준 SQL **84 → 5개**
- **회원 탈퇴 쿼리 폭증**: 게시글 · 댓글마다 돌던 삭제를 ID 조회 + JPQL `DELETE … IN` 일괄 삭제로 변경 → 게시글 · 댓글 수와 무관하게 쿼리 **4개**로 고정
- **Redis 캐시 역직렬화 500**: `PageImpl` 의 `pageable` 을 Jackson 이 복원하지 못함 → `PageImpl` 을 상속한 `CachedPage` 에 `@JsonCreator` 생성자 추가, 두 번째 조회부터 나던 500 해결

> SQL 수는 Testcontainers MySQL 통합 테스트에서 Hibernate Statistics 로 센 값입니다.

## 한계

- 리뷰 하나가 바뀌어도 `allEntries = true` 로 목록 캐시 전체를 지웁니다. 트래픽이 늘면 키 단위 무효화가 필요합니다.
- 목록의 조회수는 Redis 증가분이 DB 에 반영될 때까지 최대 1분 늦을 수 있습니다.
- 맛집 데이터는 관리자가 동기화를 호출할 때만 갱신됩니다.

## API 명세

인증 열: **불필요** = 비로그인 허용 · **로그인** = `Authorization: Bearer {accessToken}` 필요 · **ADMIN** = 관리자 역할 필요.

<details>
<summary>전체 API 49개 펼치기</summary>

### 회원 · 인증

| Method | URL | 설명 | 인증 |
|---|---|---|---|
| GET | `/api/members` | 전체 회원 목록 조회 | ADMIN |
| POST | `/api/members` | 회원가입 (multipart) | 불필요 |
| GET | `/api/members/check-email` | 이메일 중복 확인 | 불필요 |
| GET | `/api/members/check-nickname` | 닉네임 중복 확인 | 불필요 |
| POST | `/api/members/login` | 로그인 | 불필요 |
| POST | `/api/members/logout` | 로그아웃 | 로그인 |
| POST | `/api/members/refresh` | 토큰 재발급 | 불필요 |
| GET | `/api/members/{id}` | 회원 정보 조회 | 로그인 |
| PUT | `/api/members/{id}` | 회원 정보 수정 (multipart) | 로그인 |
| DELETE | `/api/members/{id}` | 회원 탈퇴 | 로그인 |
| PUT | `/api/members/{id}/password` | 비밀번호 변경 | 로그인 |
| GET | `/api/oauth/kakao` | 카카오 로그인 (`code`) | 불필요 |

### 맛집

| Method | URL | 설명 | 인증 |
|---|---|---|---|
| GET | `/api/restaurants` | 맛집 목록 · 통합 검색 (`q`) | 불필요 |
| GET | `/api/restaurants/popular` | 인기 맛집 (리뷰 수순, 커서) | 불필요 |
| GET | `/api/restaurants/recommended` | 추천 맛집 (평점순, 커서) | 불필요 |
| GET | `/api/restaurants/{restaurantId}` | 맛집 상세 조회 | 불필요 |
| GET | `/api/restaurants/{restaurantId}/posts` | 맛집별 리뷰 목록 | 불필요 |
| GET | `/admin/restaurants/sync` | 카카오 Local API 맛집 동기화 | ADMIN |

### 리뷰(게시글)

| Method | URL | 설명 | 인증 |
|---|---|---|---|
| GET | `/api/posts` | 게시글 목록 (최신순) | 불필요 |
| POST | `/api/posts` | 게시글 작성 (multipart) | 로그인 |
| GET | `/api/posts/search` | 게시글 검색 | 불필요 |
| GET | `/api/posts/search/restaurant` | 음식점 장소 검색 | 불필요 |
| GET | `/api/posts/{postId}` | 게시글 상세 조회 | 불필요 |
| PUT | `/api/posts/{postId}` | 게시글 수정 (multipart) | 로그인 |
| DELETE | `/api/posts/{postId}` | 게시글 삭제 | 로그인 |
| GET | `/api/posts/member/{memberId}` | 회원별 게시글 조회 | 불필요 |

### 댓글

| Method | URL | 설명 | 인증 |
|---|---|---|---|
| GET | `/api/posts/{postId}/comments` | 게시글의 댓글 목록 (오래된 순) | 불필요 |
| POST | `/api/posts/{postId}/comments` | 댓글 작성 | 로그인 |
| PUT | `/api/posts/{postId}/comments/{commentId}` | 댓글 수정 | 로그인 |
| DELETE | `/api/posts/{postId}/comments/{commentId}` | 댓글 삭제 | 로그인 |
| GET | `/api/members/{memberId}/comments` | 회원의 댓글 목록 | 불필요 |

### 좋아요

| Method | URL | 설명 | 인증 |
|---|---|---|---|
| GET | `/api/posts/{postId}/likes` | 게시글의 좋아요 목록 | 불필요 |
| POST | `/api/posts/{postId}/likes` | 게시글 좋아요 추가 | 로그인 |
| DELETE | `/api/posts/{postId}/likes` | 게시글 좋아요 취소 | 로그인 |
| PUT | `/api/posts/{postId}/likes/toggle` | 게시글 좋아요 토글 | 로그인 |
| GET | `/api/posts/{postId}/likes/count` | 게시글 좋아요 개수 | 불필요 |
| GET | `/api/posts/likes/member/{memberId}` | 회원이 좋아요한 게시글 목록 | 불필요 |
| GET | `/api/comments/{commentId}/likes` | 댓글의 좋아요 목록 | 로그인 |
| POST | `/api/comments/{commentId}/likes` | 댓글 좋아요 추가 | 로그인 |
| DELETE | `/api/comments/{commentId}/likes` | 댓글 좋아요 취소 | 로그인 |
| PUT | `/api/comments/{commentId}/likes/toggle` | 댓글 좋아요 토글 | 로그인 |
| GET | `/api/comments/{commentId}/likes/count` | 댓글 좋아요 개수 | 불필요 |
| GET | `/api/comments/likes/member/{memberId}` | 회원이 좋아요한 댓글 목록 | 로그인 |

### 태그

| Method | URL | 설명 | 인증 |
|---|---|---|---|
| GET | `/api/tags` | 태그 전체 목록 | 불필요 |
| POST | `/api/tags` | 태그 생성 | 로그인 |
| GET | `/api/tags/search` | 태그 검색 | 불필요 |
| GET | `/api/tags/{tagId}` | 태그 단건 조회 | 불필요 |
| PUT | `/api/tags/{tagId}` | 태그 수정 | 로그인 |
| DELETE | `/api/tags/{tagId}` | 태그 삭제 | 로그인 |

### 공통 에러 응답

```json
{
  "status": 403,
  "code": "M005",
  "message": "접근 권한이 없습니다.",
  "timestamp": "2026-11-30 16:30:00"
}
```

코드 접두사: `G` 공통 · `M` 회원 · `P` 게시글 · `C` 댓글 · `L` 좋아요 · `T` 태그 · `F` 파일 · `J` JWT · `R` 맛집 · `K` 카카오 API

</details>

## 설정 및 실행

### 1. 필요한 것

- Java 17
- Docker (Docker Desktop 또는 OrbStack): 로컬 MySQL · Redis, 테스트용 Testcontainers
- 카카오 REST API 키 · OAuth Redirect URI, 네이버 검색 API Client ID/Secret, AWS S3 버킷

### 2. 로컬 MySQL · Redis 실행

```bash
# .env.dev 에 MYSQL_ROOT_PASSWORD, MYSQL_DATABASE=food_dev 입력
docker compose -f docker-compose.dev.yml up -d   # MySQL 3307, Redis 6379
```

### 3. `application-secret.yml` 작성

`src/main/resources/application-secret.yml` 을 만들고 값을 채웁니다. 이 파일은 `.gitignore` 에 포함돼 커밋되지 않습니다.

```yaml
DB_URL: jdbc:mysql://localhost:3307/food_dev?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8
DB_USERNAME:
DB_PASSWORD:

cors:
  allowed-origins: http://localhost:5501,http://127.0.0.1:5501

kakao:
  api:
    key:                 # 카카오 REST API 키
  oauth:
    redirect-uri:        # 카카오 로그인 Redirect URI

naver:
  api:
    client-id:
    client-secret:

jwt:
  secret:                # 32자 이상 문자열 (예: openssl rand -base64 32)

admin:
  email:                 # 기동 시 만들어지는 관리자 계정
  password:

spring:
  cloud:
    aws:
      credentials:
        access-key:
        secret-key:
      s3:
        bucket:
      region:
        static: ap-northeast-2
```

### 4. 실행

```bash
./gradlew bootRun               # dev 프로필, http://localhost:8080
```

| 화면 | 주소 |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui/index.html |

### 5. 테스트

Docker 가 켜져 있으면 MySQL 8.4 · Redis 7 컨테이너가 자동으로 뜨고 종료 시 정리됩니다 (Testcontainers).

```bash
./gradlew test                  # 전체 테스트
```

### 배포

`develop` 브랜치에 푸시하면 GitHub Actions(`.github/workflows/deploy.yml`)가 빌드 → ECR 푸시 → EC2 배포를 진행합니다. DB · JWT · AWS · 카카오 키는 GitHub Secrets 와 환경 변수로 주입합니다 (`docker-compose.yml` 참고).
