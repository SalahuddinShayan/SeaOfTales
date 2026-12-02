package com.seaoftales.identity.controller;

import com.seaoftales.identity.dto.AdminPeopleDtos;
import com.seaoftales.identity.service.AdminPeopleService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/admin/people")
public class AdminPeopleController {
    private final AdminPeopleService people;

    public AdminPeopleController(AdminPeopleService people) {
        this.people = people;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestParam(required = false) String search,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        try {
            return ResponseEntity.ok(people.list(search, page, size));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }

    @GetMapping("/{userId}")
    public ResponseEntity<?> details(@PathVariable Long userId,
                                     @RequestParam(defaultValue = "0") int contributionPage,
                                     @RequestParam(defaultValue = "20") int contributionSize) {
        try {
            return ResponseEntity.ok(people.details(userId, contributionPage, contributionSize));
        } catch (NoSuchElementException exception) {
            return ResponseEntity.notFound().build();
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }
}
