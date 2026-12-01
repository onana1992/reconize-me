package com.kyc.repositories;

import com.kyc.entities.StaffMediaGrant;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StaffMediaGrantRepository extends JpaRepository<StaffMediaGrant, String> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update StaffMediaGrant g
               set g.consumedAt = :now
             where g.token = :token
               and g.staffUserId = :staffUserId
               and g.consumedAt is null
               and g.expiresAt > :now
            """)
    int consume(@Param("token") String token, @Param("staffUserId") UUID staffUserId, @Param("now") Instant now);
}
