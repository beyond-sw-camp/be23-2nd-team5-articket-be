package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.UserConcert;
import com.beyond.ticketing.member.domain.Member;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserConcertRepository extends JpaRepository<UserConcert, Long> {
    Optional<UserConcert> findByConcertAndMember(Concert concert, Member member);

    // 공연별 통계: 평균 평점, 후기 수, 좋아요 수
    @Query("SELECT AVG(uc.rating), COUNT(uc.reviewContent), SUM(CASE WHEN uc.isLiked = true THEN 1 ELSE 0 END) " +
           "FROM UserConcert uc WHERE uc.concert.id = :concertId")
    List<Object[]> findStatsByConcertId(@Param("concertId") Long concertId);

    // 공연별 최신 후기 목록 (평점이 있는 경우만)
    @Query("SELECT uc FROM UserConcert uc JOIN FETCH uc.member WHERE uc.concert.id = :concertId AND uc.rating IS NOT NULL")
    Page<UserConcert> findReviewsByConcertId(@Param("concertId") Long concertId, Pageable pageable);

    // 전체 중 베스트 후기 목록 (평점이 있는 경우만)
    @Query("SELECT uc FROM UserConcert uc JOIN FETCH uc.member JOIN FETCH uc.concert WHERE uc.rating IS NOT NULL")
    Page<UserConcert> findBestReviews(Pageable pageable);

    @Query("SELECT uc FROM UserConcert uc JOIN FETCH uc.concert WHERE uc.member = :member AND uc.isLiked = true")
    List<UserConcert> findByMemberAndIsLikedTrue(@Param("member") Member member);

    @Query(value = "SELECT uc FROM UserConcert uc JOIN FETCH uc.concert WHERE uc.member = :member AND uc.isLiked = true",
           countQuery = "SELECT COUNT(uc) FROM UserConcert uc WHERE uc.member = :member AND uc.isLiked = true")
    Page<UserConcert> findByMemberAndIsLikedTrue(@Param("member") Member member, Pageable pageable);

    @Query("SELECT uc FROM UserConcert uc JOIN FETCH uc.concert WHERE uc.member = :member AND uc.reviewContent IS NOT NULL")
    List<UserConcert> findByMemberAndReviewContentIsNotNull(@Param("member") Member member);
}
