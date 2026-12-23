package com.krikbuzz.repo;import com.krikbuzz.model.ChatMessage;import org.springframework.data.jpa.repository.JpaRepository;import java.time.Instant;import java.util.*;
public interface ChatRepository extends JpaRepository<ChatMessage,Long>{List<ChatMessage> findTop100ByMatchIdOrderByCreatedAtDesc(String m);long countByUserIdAndCreatedAtAfter(Long u,Instant t);}
