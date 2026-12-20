package tn.iit.eventbooking.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Body of POST and PUT /api/users. Validated with @Valid in the controller. */
public record UserRequest(
        @NotBlank(message = "fullName must not be blank")
        String fullName,

        @NotBlank(message = "email must not be blank")
        @Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "email must be a valid email address")
        String email
) {
}
