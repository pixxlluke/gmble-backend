package com.luke.gambles.controller;

import com.luke.gambles.model.FormEntry;
import com.luke.gambles.service.FormEntryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.luke.gambles.model.User;

import java.util.List;

@RestController
@RequestMapping("/api/form")
@CrossOrigin(origins = "http://localhost:4200")
public class FormEntryController {

    private final FormEntryService service;

    public FormEntryController(FormEntryService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<?> submitForm(@RequestBody FormEntry entry) {
        try {
            FormEntry saved = service.saveForm(entry);
            return ResponseEntity.ok(saved);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Fehler beim Speichern: " + e.getMessage());
        }
    }


    @GetMapping
    public List<FormEntry> getAll() {
        return service.findAll();
    }
    @PatchMapping("/{id}/secondUser")
    public ResponseEntity<?> setSecondUser(
            @PathVariable Long id,
            @RequestBody User secondUser) {
        FormEntry entry = service.setSecondUser(id, secondUser);
        return ResponseEntity.ok(entry);
    }


}

