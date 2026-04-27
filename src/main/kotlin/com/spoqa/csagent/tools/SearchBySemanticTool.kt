package com.spoqa.csagent.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool

@Tool("searchBySemantic")
@LLMDescription("의미(semantic) 기반으로 코드를 검색합니다. '할인 로직', '결제 처리' 같은 자연어 개념으로 관련 코드를 찾을 때 사용하세요. 현재는 준비 중입니다 — 이 도구가 '미인덱싱' 응답을 반환하면 searchByPath 또는 searchByCode를 대신 사용하세요.")
fun searchBySemantic(
    @LLMDescription("GitHub 소유자")
    owner: String,
    @LLMDescription("레포지토리 이름")
    repo: String,
    @LLMDescription("자연어 검색 쿼리 (예: '결제 흐름', '할인 계산 로직')")
    query: String,
): String {
    return "[미인덱싱] $owner/$repo 레포는 아직 시맨틱 인덱싱이 되어있지 않습니다. searchByPath 또는 searchByCode 를 사용해 주세요."
}
