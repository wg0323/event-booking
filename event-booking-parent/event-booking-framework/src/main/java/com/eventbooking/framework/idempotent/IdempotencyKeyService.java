package com.eventbooking.framework.idempotent;

/**
 * 幂等状态读写服务。
 */
public interface IdempotencyKeyService {

    IdempotencyResult acquire(String scope, String userId, String key, String fingerprint);

    void complete(String scope, String userId, String key,
                  String fingerprint, String executionId, String resultJson);

    void release(String scope, String userId, String key, String fingerprint, String executionId);
}
