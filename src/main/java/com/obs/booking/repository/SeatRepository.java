package com.obs.booking.repository;

import com.obs.booking.entity.Seat;
import com.obs.booking.entity.SeatStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByShowtimeIdOrderByRowLabelAscSeatNumberAsc(Long showtimeId);

    long countByShowtimeId(Long showtimeId);

    long countByShowtimeIdAndStatus(Long showtimeId, SeatStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.id in :ids")
    List<Seat> lockAllById(@Param("ids") Collection<Long> ids);
}
