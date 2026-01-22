package com.luke.gambles.repository;

import com.luke.gambles.model.FormEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FormEntryRepository extends JpaRepository<FormEntry, Long> {
}
