package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.dtos.ConcertListDto;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ConcertService {

    private final ConcertRepository concertRepository;

    @Autowired
    public ConcertService(ConcertRepository concertRepository) {
        this.concertRepository = concertRepository;
    }

    // 공연목록
    @Transactional(readOnly = true)
    public Page<ConcertListDto> findAll(Pageable pageable, ConcertListDto dto) {

        Specification<Concert> specification = (Root<Concert> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (dto != null) {
                // title 검색 (부분일치)
                if (dto.getTitle() != null && !dto.getTitle().isBlank()) {
                    predicates.add(cb.like(root.get("title"), "%" + dto.getTitle().trim() + "%"));
                }

                // status 필터 (정확일치) - status가 enum이면 타입 맞춰 변환 필요
                if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
                    predicates.add(cb.equal(root.get("status"), dto.getStatus().trim()));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Concert> concertPage = concertRepository.findAll(specification, pageable);

        return concertPage.map(ConcertListDto::fromEntity);
    }
}
