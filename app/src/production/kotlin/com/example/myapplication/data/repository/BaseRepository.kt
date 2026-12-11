package com.example.myapplication.data.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * 6대 Repository 공통 트랜잭션 및 회복성 베이스 인터페이스 (BaseRepository)
 *
 * [Step 1 공통 기반 계약]
 * - 기존 저장소 키, 파일 포맷, 호출 경로를 일절 변경하지 않으며, 캡슐화 어댑터의 공통 규격만을 정의합니다.
 * - 본 단계에서는 기존 구현체(GlobalCheerManager 등)와 직접 연결하지 않아 회귀 위험 0%를 보장합니다.
 */
interface BaseRepository<T> {

    /**
     * 데이터 도메인의 최신 상태를 읽기 전용 Reactive Flow로 방출
     */
    val stateFlow: StateFlow<T>

    /**
     * 디스크 영속성 저장 성공 여부를 포함하는 원자적 갱신 계약
     */
    fun updateAtomic(transform: (T) -> T): Boolean

    /**
     * Cold-Start 시 디스크 원본 무결성 검증 및 판독
     */
    fun verifyAndRefresh(): Boolean
}
