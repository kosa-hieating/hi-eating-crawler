# hi-eating-crawler

hi-eating 프로젝트의 초기 mock 데이터를 만들기 위한 Java Maven 크롤러입니다.

Greating 카테고리 페이지에서 depth 1 카테고리 중 설정에 정의된 카테고리만 수집하고, 각 카테고리의 상품 목록 API를 호출해 상품 데이터를 Oracle DB에 저장합니다.

## 수집 대상

기본 수집 카테고리는 다음 6개입니다.

- 메인요리/반찬
- 국/탕/찌개
- 밥/면/죽
- 샐러드/디저트/분식
- 식재료
- 건강식품

상품은 메인 화면 홍보 상품이 아니라 각 카테고리 상품 목록에서 가져옵니다.

## 저장 대상

크롤러는 hi-eating DB 스키마의 다음 테이블에 데이터를 저장합니다.

- `categories`
- `products`
- `product_pictures`
- `product_options`

`product_pictures.picture_saved_location`에는 크롤링 대상에서 얻은 이미지 URL을 저장합니다. 이미지 파일을 별도 서버에 복사해서 운영 서비스 형태로 맞추는 작업은 크롤러 밖에서 처리합니다.

## 요구 사항

- JDK 17
- Maven
- Oracle DB
- hi-eating 프로젝트의 DB 스키마가 먼저 생성되어 있어야 합니다.

## 설정

실제 DB 접속 정보는 Git에 올리지 않습니다. 예시 설정을 복사해서 로컬 설정 파일을 만듭니다.

```powershell
Copy-Item src/main/resources/application-example.properties src/main/resources/application.properties
```

그 다음 `src/main/resources/application.properties`의 DB 정보를 로컬 환경에 맞게 수정합니다.

```properties
db.url=jdbc:oracle:thin:@localhost:1521/XEPDB1
db.username=your_username
db.password=your_password
```

환경 변수나 JVM 시스템 프로퍼티로도 같은 값을 덮어쓸 수 있습니다. 예를 들어 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` 환경 변수를 사용할 수 있습니다.

## 실행

테스트:

```powershell
mvn test
```

크롤러 실행:

```powershell
mvn -q org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=kr.or.hieating.hi_eating_crawler.App
```

실행하면 설정된 카테고리를 수집하고, 상품/대표 이미지 경로/기본 옵션을 DB에 저장합니다.

## 주의 사항

- 크롤러는 mock 데이터 생성을 위한 도구입니다.
- `products`는 카테고리와 상품명을 기준으로 있으면 갱신하고, 없으면 추가합니다.
- `product_options`는 상품에 옵션이 없을 때만 기본 옵션을 추가합니다.
- 크롤링 대상 사이트의 응답 구조가 바뀌면 수집 로직도 함께 수정해야 합니다.
