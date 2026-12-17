package rs.ac.signidunum.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Serves the application's HTML pages (Thymeleaf templates).
 * Business logic and REST APIs remain under /api/**.
 */
@Controller
public class PageController {

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String register() {
        return "register";
    }

    @GetMapping("/my-bookings")
    public String myBookings() {
        return "my-bookings";
    }

    @GetMapping("/customers")
    public String customers() {
        return "customer";
    }

    @GetMapping("/customers/new")
    public String newCustomer() {
        return "new/customer";
    }

    @GetMapping("/customers/edit")
    public String editCustomer() {
        return "edit/customer";
    }

    @GetMapping("/reservations")
    public String reservations() {
        return "reservation";
    }

    @GetMapping("/reservations/new")
    public String newReservation() {
        return "new/reservation";
    }

    @GetMapping("/reservations/edit")
    public String editReservation() {
        return "edit/reservation";
    }

    @GetMapping("/services/{name}")
    public String service(@PathVariable String name) {
        return switch (name) {
            case "basic" -> "services/basic";
            case "standard" -> "services/standard";
            case "premium" -> "services/premium";
            default -> "redirect:/";
        };
    }
}
