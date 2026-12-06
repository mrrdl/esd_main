package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Hostel;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HostelRepository extends JpaRepository<Hostel, Long> {

    Optional<Hostel> findByStudentId(Long studentId);

    boolean existsByNameIgnoreCaseAndRoomNumberIgnoreCase(String name, String roomNumber);

    List<Hostel> findAllByOrderByNameAscRoomNumberAsc();

    /** Rooms that currently have an occupant (candidates for swapping). */
    List<Hostel> findByStudentIsNotNull();

    /** Locks rows in id order so that concurrent swaps cannot deadlock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Hostel h where h.id in :ids order by h.id")
    List<Hostel> lockByIds(@Param("ids") List<Long> ids);
}
