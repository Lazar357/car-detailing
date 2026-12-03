package rs.ac.signidunum.repo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import rs.ac.signidunum.entity.Booking;
import rs.ac.signidunum.entity.BookingStatus;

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

    @EntityGraph(attributePaths = "customer")
    List<Booking> findByCreatedBy_IdAndDeletedAtIsNullOrderByDateDescTimeDesc(Integer userId);

    boolean existsByDateAndTimeAndStatusNotAndDeletedAtIsNull(
            LocalDate date, LocalTime time, BookingStatus status);

    boolean existsByCustomerIdAndDeletedAtIsNull(Integer customerId);
}
