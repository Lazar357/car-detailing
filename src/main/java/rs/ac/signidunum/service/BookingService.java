package rs.ac.signidunum.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ac.signidunum.dto.BookingRequest;
import rs.ac.signidunum.dto.BookingResponse;
import rs.ac.signidunum.dto.BookingUpdateRequest;
import rs.ac.signidunum.dto.CustomerDTO;
import rs.ac.signidunum.entity.Booking;
import rs.ac.signidunum.entity.Customer;
import rs.ac.signidunum.entity.Role;
import rs.ac.signidunum.entity.User;
import rs.ac.signidunum.exception.ConflictException;
import rs.ac.signidunum.exception.ResourceNotFoundException;
import rs.ac.signidunum.repo.BookingRepository;
import rs.ac.signidunum.repo.CustomerRepository;
import rs.ac.signidunum.util.TextUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingService {
    private static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    private static final LocalTime CLOSING_TIME = LocalTime.of(17, 0);

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findByDeletedAtIsNullOrderByDateAscTimeAsc().stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Integer id) {
        return BookingResponse.from(getBookingEntity(id));
    }

    @Transactional(readOnly = true)
    public boolean isSlotAvailable(LocalDate date, LocalTime time) {
        return !bookingRepository.existsByDateAndTimeAndDeletedAtIsNull(date, time);
    }

    @Transactional
    public BookingResponse createBooking(BookingRequest request, User actingUser) {
        validateSlot(request.getDate(), request.getTime(), true);
        if (bookingRepository.existsByDateAndTimeAndDeletedAtIsNull(request.getDate(), request.getTime())) {
            throw new ConflictException("Već postoji rezervacija u tom terminu");
        }

        Customer customer = resolveCustomer(request.getCustomer(), actingUser);

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setService(request.getService());
        booking.setDate(request.getDate());
        booking.setTime(request.getTime());
        booking.setVehicle(request.getVehicle().trim());
        booking.setSlotKey(slotKey(request.getDate(), request.getTime()));
        booking.setCreatedBy(actingUser);

        return persist(booking);
    }

    @Transactional
    public BookingResponse updateBooking(Integer id, BookingUpdateRequest request) {
        Booking booking = getBookingEntity(id);
        validateSlot(request.getDate(), request.getTime(), false);

        boolean slotChanged = !booking.getDate().equals(request.getDate())
                || !booking.getTime().equals(request.getTime());
        if (slotChanged && bookingRepository.existsByDateAndTimeAndDeletedAtIsNull(
                request.getDate(), request.getTime())) {
            throw new ConflictException("Već postoji rezervacija u tom terminu");
        }

        booking.setDate(request.getDate());
        booking.setTime(request.getTime());
        booking.setService(request.getService());
        booking.setVehicle(request.getVehicle().trim());
        booking.setSlotKey(slotKey(request.getDate(), request.getTime()));
        if (request.getCustomer() != null) {
            updateCustomerDetails(booking.getCustomer(), request.getCustomer());
        }
        booking.setUpdatedAt(LocalDateTime.now());

        return persist(booking);
    }

    @Transactional
    public void deleteBooking(Integer id) {
        Booking booking = getBookingEntity(id);
        booking.setDeletedAt(LocalDateTime.now());
        booking.setSlotKey(null);
        bookingRepository.save(booking);
    }

    private BookingResponse persist(Booking booking) {
        try {
            return BookingResponse.from(bookingRepository.saveAndFlush(booking));
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Već postoji rezervacija u tom terminu");
        }
    }

    private Booking getBookingEntity(Integer id) {
        return bookingRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nije nadjena rezervacija sa id: " + id));
    }

    private Customer resolveCustomer(CustomerDTO request, User actingUser) {
        String name;
        String phone;
        String email;

        if (actingUser != null && actingUser.getRole() == Role.USER) {
            // Regular users can only book in their own name. Customer data sent in the
            // request body is ignored to prevent impersonation.
            name = actingUser.getName().trim();
            phone = TextUtils.normalizePhone(actingUser.getPhone());
            email = TextUtils.normalizeEmail(actingUser.getEmail());
        } else {
            if (request == null) {
                throw new IllegalArgumentException("Unesite podatke korisnika");
            }
            name = TextUtils.requireText(request.getName(), "Unesite ime i prezime");
            phone = TextUtils.requireText(TextUtils.normalizePhone(request.getPhone()), "Unesite broj telefona");
            email = TextUtils.normalizeEmail(request.getEmail());
            if (email.isEmpty()) {
                throw new IllegalArgumentException("Unesite email adresu");
            }
        }

        Customer customer = findCustomer(email, phone);
        if (customer == null) {
            customer = new Customer();
        } else {
            boolean emailBelongsToAnother = !customer.getEmail().equalsIgnoreCase(email)
                    && customerRepository.existsByEmailIgnoreCaseAndIdNot(email, customer.getId());
            if (emailBelongsToAnother) {
                throw new ConflictException("Korisnik sa ovim email-om već postoji");
            }
        }

        customer.setName(name);
        customer.setPhone(phone);
        customer.setEmail(email);
        customer.setDeletedAt(null);
        customer.setUpdatedAt(LocalDateTime.now());
        return customerRepository.save(customer);
    }

    private Customer findCustomer(String email, String phone) {
        return customerRepository.findFirstByEmailIgnoreCaseAndDeletedAtIsNullOrderByIdDesc(email)
                .or(() -> customerRepository.findFirstByEmailIgnoreCaseOrderByIdDesc(email))
                .or(() -> customerRepository.findFirstByPhoneAndDeletedAtIsNullOrderByIdDesc(phone))
                .or(() -> customerRepository.findFirstByPhoneOrderByIdDesc(phone))
                .orElse(null);
    }

    private void updateCustomerDetails(Customer customer, CustomerDTO details) {
        String name = TextUtils.requireText(details.getName(), "Unesite ime i prezime");
        String phone = TextUtils.requireText(TextUtils.normalizePhone(details.getPhone()), "Unesite broj telefona");
        String email = TextUtils.normalizeEmail(details.getEmail());

        if (!email.isEmpty() && !customer.getEmail().equalsIgnoreCase(email)) {
            if (customerRepository.existsByEmailIgnoreCaseAndIdNot(email, customer.getId())) {
                throw new ConflictException("Korisnik sa ovim email-om već postoji");
            }
            customer.setEmail(email);
        }

        customer.setName(name);
        customer.setPhone(phone);
        customer.setUpdatedAt(LocalDateTime.now());
        customerRepository.save(customer);
    }

    private void validateSlot(LocalDate date, LocalTime time, boolean mustBeInFuture) {
        DayOfWeek day = date.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            throw new IllegalArgumentException("Termini su dostupni samo radnim danima");
        }
        if (time.isBefore(OPENING_TIME) || time.isAfter(CLOSING_TIME)) {
            throw new IllegalArgumentException("Radno vreme je od 08:00 do 17:00");
        }
        if (time.getMinute() % 30 != 0 || time.getSecond() != 0 || time.getNano() != 0) {
            throw new IllegalArgumentException("Termin mora početi na pun sat ili pola sata");
        }
        if (mustBeInFuture) {
            LocalDate today = LocalDate.now();
            if (date.isBefore(today)) {
                throw new IllegalArgumentException("Datum rezervacije ne može biti u prošlosti");
            }
            if (date.isEqual(today) && !time.isAfter(LocalTime.now())) {
                throw new IllegalArgumentException("Vreme rezervacije mora biti u budućnosti");
            }
        }
    }

    private String slotKey(LocalDate date, LocalTime time) {
        return date + "T" + time;
    }
}
