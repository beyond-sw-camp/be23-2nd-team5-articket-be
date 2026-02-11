package com.beyond.ticketing.performer.service;

import com.beyond.ticketing.performer.domain.Performer;
import com.beyond.ticketing.performer.dtos.PerformerCreateDto;
import com.beyond.ticketing.performer.repository.PerformerRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PerformerService {
    private final PerformerRepository performerRepository;
    @Autowired
    public PerformerService(PerformerRepository performerRepository) {
        this.performerRepository = performerRepository;
    }

    public Long save(@Valid PerformerCreateDto dto) {
        Performer performer = performerRepository.save(dto.toEntity());
        return performer.getId();
    }
}
