package tn.iit.eventbooking.user.dto;

import tn.iit.eventbooking.user.entity.User;

/** What the API returns: {id, fullName, email}. */
public record UserResponse(Long id, String fullName, String email) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail());
    }
}
