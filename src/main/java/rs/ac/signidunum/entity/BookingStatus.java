package rs.ac.signidunum.entity;

/**
 * Lifecycle of a booking. New bookings start as {@link #CONFIRMED} because the
 * slot is validated at creation time. Cancelled bookings keep their row for
 * history but release the time slot.
 */
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    COMPLETED,
    CANCELLED,
    NO_SHOW
}
