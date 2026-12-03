package rs.ac.signidunum.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ac.signidunum.dto.CustomerRequest;
import rs.ac.signidunum.dto.CustomerResponse;
import rs.ac.signidunum.entity.Customer;
import rs.ac.signidunum.exception.ConflictException;
import rs.ac.signidunum.exception.ResourceNotFoundException;
import rs.ac.signidunum.repo.BookingRepository;
import rs.ac.signidunum.repo.CustomerRepository;
import rs.ac.signidunum.util.TextUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;

    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllActiveCustomers() {
        return customerRepository.findByDeletedAtIsNull().stream()
                .map(CustomerResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Integer id) {
        return CustomerResponse.from(getCustomerEntity(id));
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        String email = requireEmail(request.getEmail());
        String name = request.getName().trim();
        String phone = TextUtils.normalizePhone(request.getPhone());

        Optional<Customer> activeWithEmail =
                customerRepository.findFirstByEmailIgnoreCaseAndDeletedAtIsNullOrderByIdDesc(email);
        if (activeWithEmail.isPresent()) {
            throw new ConflictException("Korisnik sa ovim email-om već postoji");
        }

        Customer customer = customerRepository.findFirstByEmailIgnoreCaseOrderByIdDesc(email)
                .map(existing -> reactivate(existing, name, phone, email))
                .orElseGet(() -> {
                    Customer created = new Customer();
                    created.setName(name);
                    created.setEmail(email);
                    created.setPhone(phone);
                    return created;
                });

        return CustomerResponse.from(customerRepository.save(customer));
    }

    @Transactional
    public CustomerResponse updateCustomer(Integer id, CustomerRequest request) {
        Customer customer = getCustomerEntity(id);

        String email = TextUtils.normalizeEmail(request.getEmail());
        if (email.isEmpty()) {
            email = customer.getEmail();
        }
        if (!customer.getEmail().equalsIgnoreCase(email)
                && customerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Korisnik sa ovim email-om već postoji");
        }

        customer.setName(request.getName().trim());
        customer.setEmail(email);
        customer.setPhone(TextUtils.normalizePhone(request.getPhone()));
        customer.setUpdatedAt(LocalDateTime.now());

        return CustomerResponse.from(customerRepository.save(customer));
    }

    @Transactional
    public void softDeleteCustomer(Integer id) {
        Customer customer = getCustomerEntity(id);
        if (bookingRepository.existsByCustomerIdAndDeletedAtIsNull(id)) {
            throw new ConflictException("Korisnik ima aktivne rezervacije i ne može biti obrisan");
        }
        customer.setDeletedAt(LocalDateTime.now());
        customerRepository.save(customer);
    }

    private Customer getCustomerEntity(Integer id) {
        return customerRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nije nadjen korisnik sa id: " + id));
    }

    private Customer reactivate(Customer existing, String name, String phone, String email) {
        existing.setDeletedAt(null);
        existing.setName(name);
        existing.setEmail(email);
        existing.setPhone(phone);
        existing.setUpdatedAt(LocalDateTime.now());
        return existing;
    }

    private String requireEmail(String email) {
        String normalized = TextUtils.normalizeEmail(email);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Email je obavezan");
        }
        return normalized;
    }
}
