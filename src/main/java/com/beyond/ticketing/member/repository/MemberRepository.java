package com.beyond.ticketing.member.repository;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.OrganizerStatus;
import com.beyond.ticketing.member.domain.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Member,Long> {
    Optional<Member> findByEmail(String email);

    Optional<Member> findByEmailAndDelYn(String email, String delYn);
    Optional<Member> findBySocialIdAndDelYn(String socialId, String delYn);

    Page<Member> findAll(Specification<Member> specification, Pageable pageable);

    Page<Member> findByOrganizerStatus(OrganizerStatus status, Pageable pageable);

    List<Member> findByRole(Role role);
}
