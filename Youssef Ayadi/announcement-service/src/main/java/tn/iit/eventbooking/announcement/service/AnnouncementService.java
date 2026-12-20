package tn.iit.eventbooking.announcement.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import tn.iit.eventbooking.announcement.dto.AnnouncementDTO;
import tn.iit.eventbooking.announcement.exception.ConflictException;
import tn.iit.eventbooking.announcement.exception.ResourceNotFoundException;
import tn.iit.eventbooking.announcement.model.Announcement;
import tn.iit.eventbooking.announcement.repository.AnnouncementRepository;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;

    public AnnouncementService(AnnouncementRepository announcementRepository) {
        this.announcementRepository = announcementRepository;
    }

    public List<AnnouncementDTO> findAll() {
        List<AnnouncementDTO> result = new ArrayList<>();
        for (Announcement announcement : announcementRepository.findAllByOrderByCreatedAtDescIdDesc()) {
            result.add(toDTO(announcement));
        }
        return result;
    }

    public AnnouncementDTO findById(Long id) {
        return toDTO(findAnnouncement(id));
    }

    public AnnouncementDTO create(AnnouncementDTO dto) {
        if (announcementRepository.existsByTitle(dto.getTitle())) {
            throw titleConflict(dto.getTitle());
        }
        Announcement announcement = new Announcement(dto.getTitle(), dto.getMessage(), dto.getAuthor());
        return toDTO(announcementRepository.save(announcement));
    }

    public AnnouncementDTO update(Long id, AnnouncementDTO dto) {
        Announcement announcement = findAnnouncement(id);
        // Keeping its own title is allowed, taking the title of another one is not
        if (announcementRepository.existsByTitleAndIdNot(dto.getTitle(), id)) {
            throw titleConflict(dto.getTitle());
        }
        announcement.setTitle(dto.getTitle());
        announcement.setMessage(dto.getMessage());
        announcement.setAuthor(dto.getAuthor());
        return toDTO(announcementRepository.save(announcement));
    }

    public void delete(Long id) {
        announcementRepository.delete(findAnnouncement(id));
    }

    private ConflictException titleConflict(String title) {
        return new ConflictException("An announcement with title '" + title + "' already exists");
    }

    private Announcement findAnnouncement(Long id) {
        Optional<Announcement> optional = announcementRepository.findById(id);
        if (optional.isEmpty()) {
            throw new ResourceNotFoundException("Announcement " + id + " not found");
        }
        return optional.get();
    }

    private AnnouncementDTO toDTO(Announcement announcement) {
        return new AnnouncementDTO(announcement.getId(), announcement.getTitle(), announcement.getMessage(),
                announcement.getAuthor(), announcement.getCreatedAt());
    }
}
