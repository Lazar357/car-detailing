package rs.ac.signidunum.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ac.signidunum.entity.Customer;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Integer> {

    List<Customer> findByDeletedAtIsNull();

    Optional<Customer> findByIdAndDeletedAtIsNull(Integer id);

    Optional<Customer> findFirstByPhoneAndDeletedAtIsNullOrderByIdDesc(String phone);

    Optional<Customer> findFirstByPhoneOrderByIdDesc(String phone);

    Optional<Customer> findFirstByEmailIgnoreCaseAndDeletedAtIsNullOrderByIdDesc(String email);

    Optional<Customer> findFirstByEmailIgnoreCaseOrderByIdDesc(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);
}
