
package com.sohbet.repository;

import com.sohbet.domain.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface StatusRepository extends JpaRepository<Status, Long> {

    List<Status> findByUser_IdAndExpiresAtAfterOrderByCreatedAtDesc(
            Long userId,
            LocalDateTime now
    );

    @Query("""
        SELECT s
        FROM Status s
        JOIN FETCH s.user u
        LEFT JOIN FETCH u.profileImage
        LEFT JOIN FETCH s.image
        LEFT JOIN FETCH s.originalStatus original
        LEFT JOIN FETCH original.user originalUser
        LEFT JOIN FETCH originalUser.profileImage
        WHERE s.expiresAt > :now
        AND u.id IN (
            SELECT f.id
            FROM User currentUser
            JOIN currentUser.friends f
            WHERE currentUser.id = :userId
        )
        ORDER BY s.createdAt DESC
    """)
    List<Status> findActiveStatusesOfUserAndFriends(
            @Param("userId") Long userId,
            @Param("now") LocalDateTime now
    );

    boolean existsByIdAndUser_Id(Long statusId, Long userId);

    // Yeniden paylaşılacak statusu gerekli ilişkileriyle getirir
    @Query("""
        SELECT s
        FROM Status s
        JOIN FETCH s.user u
        LEFT JOIN FETCH s.image
        WHERE s.id = :statusId
        AND s.expiresAt > :now
    """)
    java.util.Optional<Status> findActiveStatusById(
            @Param("statusId") Long statusId,
            @Param("now") LocalDateTime now
    );
}
