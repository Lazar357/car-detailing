package rs.ac.signidunum.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import rs.ac.signidunum.entity.Booking;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Integer> {

    @EntityGraph(attributePaths = "customer")
    List<Booking> findByDeletedAtIsNullOrderByDateAscTimeAsc();

    @EntityGraph(attributePaths = "customer")
    Optional<Booking> findByIdAndDeletedAtIsNull(Integer id);

    boolean existsByDateAndTimeAndDeletedAtIsNull(LocalDate date, LocalTime time);

    boolean existsByCustomerIdAndDeletedAtIsNull(Integer customerId);
}
