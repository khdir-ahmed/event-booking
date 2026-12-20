package tn.iit.eventbooking.announcement.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.iit.eventbooking.announcement.dto.AnnouncementDTO;
import tn.iit.eventbooking.announcement.service.AnnouncementService;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @PostMapping
    public ResponseEntity<AnnouncementDTO> create(@Valid @RequestBody AnnouncementDTO dto) {
        AnnouncementDTO created = announcementService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<AnnouncementDTO> getAll() {
        return announcementService.findAll();
    }

    @GetMapping("/{id}")
    public AnnouncementDTO getById(@PathVariable Long id) {
        return announcementService.findById(id);
    }

    @PutMapping("/{id}")
    public AnnouncementDTO update(@PathVariable Long id, @Valid @RequestBody AnnouncementDTO dto) {
        return announcementService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        announcementService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
