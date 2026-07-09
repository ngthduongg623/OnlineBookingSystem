package com.obs.booking.repository;

import com.obs.booking.entity.Showtime;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {
    @Query("select s from Showtime s join fetch s.program where s.active = true order by s.startsAt")
    List<Showtime> findActiveWithProgram();

    @Query("""
            select s from Showtime s
            join fetch s.program
            where s.startsAt between :from and :to
            order by s.startsAt
            """)
    List<Showtime> findWithProgramByStartsAtBetween(@Param("from") LocalDateTime from,
                                                    @Param("to") LocalDateTime to);
}
