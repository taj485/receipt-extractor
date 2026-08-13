package com.expensetracker.receiptanalyser.repository;

import com.expensetracker.receiptanalyser.model.ExtractionJob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ExtractionJobRepository extends JpaRepository<ExtractionJob, UUID> {
}
