package com.huong.callbackservice.repository;

import com.huong.callbackservice.domain.ProcessedCallback;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedCallbackRepository extends JpaRepository<ProcessedCallback,Long> {
    boolean existsByProviderAndEventId(String provider, String eventId);
}
