package tn.iit.eventbooking.announcement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.iit.eventbooking.announcement.model.Announcement;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    // Newest first (the id decides when two have the same createdAt)
    List<Announcement> findAllByOrderByCreatedAtDescIdDesc();

    // Used by create: is this title already taken?
    boolean existsByTitle(String title);

    // Used by update: is this title taken by ANOTHER announcement?
    boolean existsByTitleAndIdNot(String title, Long id);
}
