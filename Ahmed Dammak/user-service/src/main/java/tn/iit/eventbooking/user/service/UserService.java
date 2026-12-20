package tn.iit.eventbooking.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.eventbooking.user.dto.UserRequest;
import tn.iit.eventbooking.user.dto.UserResponse;
import tn.iit.eventbooking.user.entity.User;
import tn.iit.eventbooking.user.exception.EmailAlreadyExistsException;
import tn.iit.eventbooking.user.exception.UserNotFoundException;
import tn.iit.eventbooking.user.repository.UserRepository;

import java.util.List;

/**
 * Business logic. Holds the rule "two users cannot have the same email"
 * and converts entities to DTOs so the controller never sees an entity.
 */
@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponse create(UserRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyExistsException(email);
        }
        User saved = userRepository.save(new User(request.fullName().trim(), email));
        return UserResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getOrThrow(id));
    }

    public UserResponse update(Long id, UserRequest request) {
        User user = getOrThrow(id);                       // 404 first
        String email = normalize(request.email());
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new EmailAlreadyExistsException(email); // 409 if another user has it
        }
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        return UserResponse.from(userRepository.saveAndFlush(user));
    }

    public void delete(Long id) {
        User user = getOrThrow(id);
        userRepository.delete(user);
    }

    private User getOrThrow(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    /** "Ali@Mail.com " and "ali@mail.com" count as the same email. */
    private static String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
