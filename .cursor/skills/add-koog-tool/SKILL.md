---
name: add-koog-tool
description: Add a new Koog Tool to the GitHub code Q&A agent following project patterns. Use when adding tools like getFile, getTree, searchByCode, searchBySemantic, or any new GitHub API tool. Applies the CachedGitHubClient wrapper pattern and CacheStore conventions defined in the project rules.
---

# Koog Tool 추가

## 체크리스트

- [ ] Tool 함수 정의 (`koog-tools` DSL)
- [ ] Tool body에 캐시 로직 인라인 금지 → `CachedGitHubClient` 위임
- [ ] 캐시 키 prefix `csagent:v1:` 준수
- [ ] Tool을 Strategy/Agent에 등록
- [ ] 테스트에서 `InMemoryCacheStore`로 교체

## Tool 구조

```kotlin
val getFileTool = tool("get_file") {
    description("GitHub 파일 본문을 가져온다")
    input {
        string("owner", "GitHub 소유자")
        string("repo", "레포지토리 이름")
        string("path", "파일 경로")
        string("ref", "브랜치 또는 commit SHA")
    }
    execute { input ->
        val content = cachedClient.getFile(
            owner = input["owner"],
            repo = input["repo"],
            path = input["path"],
            ref = input["ref"],
        )
        ToolResult.text(content)
    }
}
```

## 캐싱이 필요한 Tool (SHA 영구 캐시)

- `getFile` — blob SHA 키
- `getTree` — commit SHA 키

## 캐싱이 필요 없는 Tool

- `searchByCode` — 항상 최신 결과 필요
- `getRepoInfo` — TTL 캐시 (5분)

## Tool 등록

```kotlin
val agent = AIAgent(
    // ...
    tools = listOf(getFileTool, getTreeTool, searchByCodeTool, getRepoInfoTool),
)
```

## GitHub 인증

`GITHUB_TOKEN`은 `local.properties`에서 로드. Ktor 헤더에 주입:

```kotlin
// local.properties → GITHUB_TOKEN
defaultRequest {
    header("Authorization", "Bearer $githubToken")
    header("Accept", "application/vnd.github+json")
}
```

퍼블릭 레포: `public_repo` read-only 권한. 프라이빗 레포: `repo` read 권한.

## 테스트 패턴

```kotlin
val agent = CodeQAAgent(
    executor = executor,
    // 테스트에서 global githubClient를 InMemory 기반으로 교체
)
githubClient = CachedGitHubClient(
    real = FakeGitHubClient(),
    store = InMemoryCacheStore(),
)
```
