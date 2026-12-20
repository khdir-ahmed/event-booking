package tn.iit.eventbooking.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.eventbooking.user.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    /** Used on create: is this email already taken? */
    boolean existsByEmailIgnoreCase(String email);

    /** Used on update: is this email taken by a user OTHER than the one being updated? */
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
