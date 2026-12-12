package com.example.myapplication.data.repository

import android.util.Log
import java.util.concurrent.locks.ReentrantLock

/**
 * 6대 Repository 공통 단일 동기화 잠금 매니저 (RepositoryLock)
 *
 * [기술적 디자인 이유 및 동시성 정책]
 * 1. ReentrantLock 채택: 동일 스레드의 중첩(Reentrant) 진입을 허용하여 데드락(Deadlock)을 방지하고,
 *    `try-finally` 구문을 통해 예외 발생 시에도 잠금이 100% 안전하게 해제됨을 보장합니다.
 * 2. 락 내부 제약: 잠금 임계 구역(Critical Section) 내부에서 타 Repository 메서드 교차 호출 및
 *    비동기 suspend 연산, 장시간 I/O를 엄격히 금지합니다.
 * 3. 단일 프로세스 보장: AndroidManifest 정적 분석에 따라 단일 JVM 프로세스 내 스레드 안전성을 보장합니다.
 */
object RepositoryLock {

    private const val TAG = "RepositoryLock"
    private val lock = ReentrantLock()

    /**
     * 안전한 임계 구역 실행 유틸리티 (Exception-safe Block Execution)
     */
    fun <T> withLock(block: () -> T): T {
        lock.lock()
        try {
            return block()
        } catch (e: Exception) {
            try {
                Log.e(TAG, "Exception occurred inside RepositoryLock block", e)
            } catch (_: Throwable) {
                // Ignore JVM unmocked Log exception during unit tests
            }
            throw e
        } finally {
            lock.unlock()
        }
    }

    /**
     * Non-blocking 잠금 시도 (tryLock)
     */
    fun tryLock(): Boolean = lock.tryLock()

    /**
     * 명시적 잠금 해제
     */
    fun unlock() {
        if (lock.isHeldByCurrentThread) {
            lock.unlock()
        }
    }

    /**
     * 현재 잠금이 보유(Hold) 상태인지 여부 확인
     */
    fun isLocked(): Boolean = lock.isLocked

    /**
     * 현재 스레드가 잠금을 보유하고 있는지 여부 확인
     */
    fun isHeldByCurrentThread(): Boolean = lock.isHeldByCurrentThread
}
