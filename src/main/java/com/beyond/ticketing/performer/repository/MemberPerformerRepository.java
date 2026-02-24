package com.beyond.ticketing.performer.repository;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.performer.domain.Performer;
import com.beyond.ticketing.performer.domain.PerformerMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberPerformerRepository extends JpaRepository <PerformerMember, Long>{
    Optional<PerformerMember> findByPerformerAndMember(Performer performer, Member member);
    List<PerformerMember> findByMember(Member member);
    long countByPerformer(Performer performer);
}
