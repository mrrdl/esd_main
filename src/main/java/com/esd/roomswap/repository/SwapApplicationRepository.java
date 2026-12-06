package com.esd.roomswap.repository;

import com.esd.roomswap.entity.SwapApplication;
import com.esd.roomswap.entity.SwapStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SwapApplicationRepository extends JpaRepository<SwapApplication, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SwapApplication s where s.id = :id")
    Optional<SwapApplication> findByIdForUpdate(@Param("id") Long id);

    List<SwapApplication> findByApplicantIdOrderByCreatedAtDesc(Long applicantId);

    List<SwapApplication> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);

    List<SwapApplication> findAllByOrderByCreatedAtDesc();

    /** Is there already a pending request between these two students (either direction)? */
    @Query("select count(s) > 0 from SwapApplication s where s.status = :status and "
         + "((s.applicant.id = :a and s.recipient.id = :b) or (s.applicant.id = :b and s.recipient.id = :a))")
    boolean existsBetween(@Param("a") Long a, @Param("b") Long b, @Param("status") SwapStatus status);

    /** Other pending requests touching any of the given students (used for cascading cancel). */
    @Query("select s from SwapApplication s where s.status = :status and s.id <> :excludeId and "
         + "(s.applicant.id in :studentIds or s.recipient.id in :studentIds)")
    List<SwapApplication> findPendingInvolving(@Param("studentIds") Collection<Long> studentIds,
                                               @Param("excludeId") Long excludeId,
                                               @Param("status") SwapStatus status);

    boolean existsByApplicantIdOrRecipientId(Long applicantId, Long recipientId);

    boolean existsByApplicantRoomIdOrRecipientRoomId(Long applicantRoomId, Long recipientRoomId);
}
