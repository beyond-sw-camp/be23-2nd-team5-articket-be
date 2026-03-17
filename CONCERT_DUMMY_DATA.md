-- 현재 날짜 기준: 2026-03-16

-- Concert
# TODO : member_id, seat_map_id 변경 필요
INSERT INTO concert (title, category, status, member_id, seat_map_id, age_limit, thum_img_url)
VALUES
-- ===== MUSICAL (8개: 상태 완전 조합) =====
('캣츠 내한공연', 'MUSICAL', 'AVAILABLE', 2, 1, 8, 'https://images.unsplash.com/photo-1604213439235-b330aebc17ae?w=400'),
('오페라의 유령', 'MUSICAL', 'AVAILABLE', 2, 1, 8, 'https://images.unsplash.com/photo-1578662996442-48f60103fc96?w=400'),
('레미제라블', 'MUSICAL', 'UPCOMING', 2, 1, 8, 'https://images.unsplash.com/photo-1519501521715-7f20b31630d1?w=400'),
('맘마미아!', 'MUSICAL', 'UPCOMING', 2, 1, 8, 'https://images.unsplash.com/photo-1579586140626-7d2dc5a1c1cd?w=400'),
('시카고', 'MUSICAL', 'DRAFT', 2, 1, 12, 'https://images.unsplash.com/photo-1604213439235-b330aebc17ae?w=400'),
('위키드', 'MUSICAL', 'DRAFT', 2, 1, 8, 'https://images.unsplash.com/photo-1578662996442-48f60103fc96?w=400'),
('2025 라이온킹', 'MUSICAL', 'CLOSED', 2, 1, 8, 'https://images.unsplash.com/photo-1519501521715-7f20b31630d1?w=400'),
('버터플라이', 'MUSICAL', 'CLOSED', 2, 1, 8, 'https://images.unsplash.com/photo-1579586140626-7d2dc5a1c1cd?w=400'),

-- ===== CONCERT (8개: 상태 완전 조합) =====
('임영웅 IM HERO', 'CONCERT', 'AVAILABLE', 2, 2, 0, 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400'),
('세븐틴 월드투어', 'CONCERT', 'AVAILABLE', 2, 2, 0, 'https://images.unsplash.com/photo-1611945387125-b519f50f583c?w=400'),
('BTS 2026 투어', 'CONCERT', 'UPCOMING', 2, 3, 0, 'https://images.unsplash.com/photo-1611945387125-b519f50f583c?w=400'),
('뉴진스 팬미팅', 'CONCERT', 'UPCOMING', 2, 4, 0, 'https://images.unsplash.com/photo-1622253692010-333f2da6031e?w=400'),
('아이유 2026 콘서트', 'CONCERT', 'DRAFT', 2, 2, 0, 'https://images.unsplash.com/photo-1613466206114-c4c1cecf9188?w=400'),
('트롯어워즈 2026', 'CONCERT', 'DRAFT', 2, 2, 0, 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400'),
('2025 SM타운', 'CONCERT', 'CLOSED', 2, 3, 0, 'https://images.unsplash.com/photo-1611945387125-b519f50f583c?w=400'),
('TXT 팬콘 2025', 'CONCERT', 'CLOSED', 2, 3, 0, 'https://images.unsplash.com/photo-1622253692010-333f2da6031e?w=400'),

-- ===== FESTIVAL (4개) =====
('2026 서울 재즈 페스티벌', 'FESTIVAL', 'AVAILABLE', 2, 6, 0,
'https://images.unsplash.com/photo-1511632765486-a01980e01a18?w=400'),
('2026 부산 불꽃페스티벌', 'FESTIVAL', 'UPCOMING', 2, 6, 0,
'https://images.unsplash.com/photo-1511632765486-a01980e01a18?w=400'),
('워터밤 2025', 'FESTIVAL', 'CLOSED', 2, 6, 0, 'https://images.unsplash.com/photo-1613466206114-c4c1cecf9188?w=400'),
('K-POP 페스티벌 2025', 'FESTIVAL', 'CLOSED', 2, 6, 0,
'https://images.unsplash.com/photo-1511632765486-a01980e01a18?w=400'),

-- ===== THEATRE (4개) =====
('햄릿', 'THEATRE', 'AVAILABLE', 2, 1, 12, 'https://images.unsplash.com/photo-1519501521715-7f20b31630d1?w=400'),
('맥베스', 'THEATRE', 'UPCOMING', 2, 1, 12, 'https://images.unsplash.com/photo-1519501521715-7f20b31630d1?w=400'),
('2025 오딧세이아', 'THEATRE', 'DRAFT', 2, 1, 12, 'https://images.unsplash.com/photo-1519501521715-7f20b31630d1?w=400'),
('2024 로미오줄리엣', 'THEATRE', 'CLOSED', 2, 1, 12, 'https://images.unsplash.com/photo-1519501521715-7f20b31630d1?w=400'),

-- ===== CLASSIC (4개) =====
('조성진 피아노 리사이틀', 'CLASSIC', 'AVAILABLE', 2, 4, 8,
'https://images.unsplash.com/photo-1582286893511-76d0f8dd9e9c?w=400'),
('백건우 바이올린 독주회', 'CLASSIC', 'UPCOMING', 2, 4, 8, 'https://images.unsplash.com/photo-1582286893511-76d0f8dd9e9c?w=400'),
('2026 서울심포니', 'CLASSIC', 'DRAFT', 2, 4, 8, 'https://images.unsplash.com/photo-1582286893511-76d0f8dd9e9c?w=400'),
('2025 KBS교향악단', 'CLASSIC', 'CLOSED', 2, 4, 8, 'https://images.unsplash.com/photo-1582286893511-76d0f8dd9e9c?w=400'),

-- ===== SPORTS (4개) =====
('KBO LG vs 두산 3월', 'SPORTS', 'AVAILABLE', 2, 5, 0, 'https://images.unsplash.com/photo-1553778263-73a83a6ac398?w=400'),
('KBO 삼성 vs 롯데 4월', 'SPORTS', 'UPCOMING', 2, 5, 0, 'https://images.unsplash.com/photo-1553778263-73a83a6ac398?w=400'),
('KBO NC vs KT 2026', 'SPORTS', 'DRAFT', 2, 5, 0, 'https://images.unsplash.com/photo-1553778263-73a83a6ac398?w=400'),
('KBO 2025 플레이오프', 'SPORTS', 'CLOSED', 2, 5, 0, 'https://images.unsplash.com/photo-1553778263-73a83a6ac398?w=400'),

-- ===== EXHIBITION (4개) =====
('반 고흐 인사이드', 'EXHIBITION', 'AVAILABLE', 2, 6, 0,
'https://images.unsplash.com/photo-1578662996442-48f60103fc96?w=400'),
('모네 수련', 'EXHIBITION', 'UPCOMING', 2, 6, 0, 'https://images.unsplash.com/photo-1578662996442-48f60103fc96?w=400'),
('피카소 전', 'EXHIBITION', 'DRAFT', 2, 6, 0, 'https://images.unsplash.com/photo-1578662996442-48f60103fc96?w=400'),
('2025 루브르', 'EXHIBITION', 'CLOSED', 2, 6, 0, 'https://images.unsplash.com/photo-1578662996442-48f60103fc96?w=400'),

-- ===== FAMILY (4개) =====
('핑크퐁 상어가족', 'FAMILY', 'AVAILABLE', 2, 7, 0, 'https://images.unsplash.com/photo-1511671782779-cb56e65ed9bc?w=400'),
('뽀로로 크리스마스', 'FAMILY', 'UPCOMING', 2, 7, 0, 'https://images.unsplash.com/photo-1511671782779-cb56e65ed9bc?w=400'),
('타요 더 리틀 버스', 'FAMILY', 'DRAFT', 2, 7, 0, 'https://images.unsplash.com/photo-1511671782779-cb56e65ed9bc?w=400'),
('2025 로보카', 'FAMILY', 'CLOSED', 2, 7, 0, 'https://images.unsplash.com/photo-1511671782779-cb56e65ed9bc?w=400');


-- ConcertSchedule
# TODO : concert_id, play_time, booking_start, booking_end 변경 필요
-- ===== MUSICAL ConcertSchedule =====
-- C1: 캣츠 내한공연 (AVAILABLE - 혼합 상태: 가장 복잡)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (1, '2026-03-15 20:00:00', '2026-02-15 10:00:00', '2026-03-14 23:59:59', 'CLOSED'), -- 어제 종료
(1, '2026-03-16 20:00:00', '2026-02-15 10:00:00', '2026-03-16 17:00:00', 'OPEN'),   -- 오늘 4시간 후 마감
(1, '2026-03-17 14:00:00', '2026-02-15 10:00:00', '2026-03-16 23:59:59', 'OPEN'),   -- 내일 낮 (주말)
(1, '2026-03-17 20:00:00', '2026-02-15 10:00:00', '2026-03-16 23:59:59', 'OPEN'),   -- 내일 밤
(1, '2026-03-20 20:00:00', '2026-03-18 10:00:00', '2026-03-19 23:59:59', 'READY'),  -- 화요일 예매대기
(1, '2026-04-01 20:00:00', '2026-03-25 10:00:00', '2026-03-31 23:59:59', 'READY');
-- 한달 후
-- C2: 오페라의 유령 (AVAILABLE - 모든 OPEN)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (2, '2026-03-21 19:30:00', '2026-02-21 10:00:00', '2026-03-20 23:59:59', 'OPEN'),
(2, '2026-03-22 14:00:00', '2026-02-21 10:00:00', '2026-03-21 23:59:59', 'OPEN'),
(2, '2026-03-22 19:30:00', '2026-02-21 10:00:00', '2026-03-21 23:59:59', 'OPEN'),
(2, '2026-03-23 14:00:00', '2026-02-21 10:00:00', '2026-03-22 23:59:59', 'OPEN');

-- C3: 레미제라블 (UPCOMING - 모든 READY)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (3, '2026-04-10 19:30:00', '2026-03-25 10:00:00', '2026-04-09 23:59:59', 'READY'),
(3, '2026-04-11 14:00:00', '2026-03-25 10:00:00', '2026-04-10 23:59:59', 'READY'),
(3, '2026-04-11 19:30:00', '2026-03-25 10:00:00', '2026-04-10 23:59:59', 'READY');

-- C4: 맘마미아! (UPCOMING - READY + 미래 READY)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (4, '2026-04-15 20:00:00', '2026-04-01 10:00:00', '2026-04-14 23:59:59', 'READY'),
(4, '2026-04-16 20:00:00', '2026-04-08 10:00:00', '2026-04-15 23:59:59', 'READY');

-- C5: 시카고 (DRAFT - DRAFT 상태)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (5, '2026-05-01 19:30:00', NULL, NULL, 'DRAFT'),
(5, '2026-05-02 14:00:00', NULL, NULL, 'DRAFT');

-- C6: 위키드 (DRAFT - DRAFT 상태)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (6, '2026-05-10 20:00:00', NULL, NULL, 'DRAFT'),
(6, '2026-05-11 14:00:00', NULL, NULL, 'DRAFT');

-- C7: 2025 라이온킹 (CLOSED - 과거 CLOSED)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (7, '2025-12-25 19:30:00', '2025-11-25 10:00:00', '2025-12-24 23:59:59', 'CLOSED'),
(7, '2025-12-26 14:00:00', '2025-11-25 10:00:00', '2025-12-25 23:59:59', 'CLOSED');

-- C8: 버터플라이 (CLOSED - 최근 종료)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (8, '2026-03-10 20:00:00', '2026-02-10 10:00:00', '2026-03-09 23:59:59', 'CLOSED'),
(8, '2026-03-11 14:00:00', '2026-02-10 10:00:00', '2026-03-10 23:59:59', 'CLOSED');

-- ===== CONCERT ConcertSchedule =====

-- C9: 임영웅 IM HERO (AVAILABLE - 시간 경계 테스트)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (9, '2026-03-17 20:00:00', '2026-02-17 10:00:00', '2026-03-16 19:55:00', 'CLOSED'), -- 33분 전 마감
(9, '2026-03-21 18:00:00', '2026-02-21 10:00:00', '2026-03-20 23:59:59', 'OPEN'),   -- 토요일 메인
(9, '2026-03-22 17:00:00', '2026-02-21 10:00:00', '2026-03-21 23:59:59', 'OPEN'),   -- 일요일 앙코르
(9, '2026-03-23 20:00:00', '2026-03-18 10:00:00', '2026-03-22 23:59:59', 'READY');
-- 월요일 예매대기

-- C10: 세븐틴 월드투어 (AVAILABLE - 매일 공연)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (10, '2026-03-20 19:00:00', '2026-02-20 10:00:00', '2026-03-19 23:59:59', 'OPEN'),
(10, '2026-03-21 18:00:00', '2026-02-20 10:00:00', '2026-03-20 23:59:59', 'OPEN'),
(10, '2026-03-22 19:00:00', '2026-02-20 10:00:00', '2026-03-21 23:59:59', 'OPEN');

-- C11: BTS 2026 투어 (UPCOMING - 대형 READY)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (11, '2026-05-01 18:00:00', '2026-04-15 10:00:00', '2026-04-30 23:59:59', 'READY'),
(11, '2026-05-02 18:00:00', '2026-04-15 10:00:00', '2026-05-01 23:59:59', 'READY');

-- C12: 뉴진스 팬미팅 (UPCOMING - 소규모)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (12, '2026-04-20 17:00:00', '2026-04-01 10:00:00', '2026-04-19 23:59:59', 'READY'),
(12, '2026-04-21 16:00:00', '2026-04-01 10:00:00', '2026-04-20 23:59:59', 'READY');

-- C13: 아이유 2026 콘서트 (DRAFT)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (13, '2026-06-01 19:00:00', NULL, NULL, 'DRAFT'),
(13, '2026-06-02 18:00:00', NULL, NULL, 'DRAFT');

-- C14: 트롯어워즈 2026 (DRAFT)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (14, '2026-07-01 19:00:00', NULL, NULL, 'DRAFT'),
(14, '2026-07-02 18:00:00', NULL, NULL, 'DRAFT');

-- C15: 2025 SM타운 (CLOSED - 멀리 과거)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (15, '2025-08-01 19:00:00', '2025-07-01 10:00:00', '2025-07-31 23:59:59', 'CLOSED'),
(15, '2025-08-02 19:00:00', '2025-07-01 10:00:00', '2025-08-01 23:59:59', 'CLOSED');

-- C16: TXT 팬콘 2025 (CLOSED - 최근)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (16, '2026-02-28 18:00:00', '2026-01-28 10:00:00', '2026-02-27 23:59:59', 'CLOSED'),
(16, '2026-02-29 19:00:00', '2026-01-28 10:00:00', '2026-02-28 23:59:59', 'CLOSED');

-- ===== FESTIVAL =====

-- C17: 2026 서울 재즈 페스티벌 (AVAILABLE - 다회차)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (17, '2026-04-25 16:00:00', '2026-03-25 10:00:00', '2026-04-24 23:59:59', 'OPEN'),
(17, '2026-04-26 17:00:00', '2026-03-25 10:00:00', '2026-04-25 23:59:59', 'OPEN');

-- C18: 2026 부산 불꽃페스티벌 (UPCOMING)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (18, '2026-05-15 20:00:00', '2026-04-15 10:00:00', '2026-05-14 23:59:59', 'READY');

-- C19: 워터밤 2025 (CLOSED)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (19, '2025-07-20 18:00:00', '2025-06-20 10:00:00', '2025-07-19 23:59:59', 'CLOSED');

-- C20: K-POP 페스티벌 2025 (CLOSED)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (20, '2025-09-01 17:00:00', '2025-08-01 10:00:00', '2025-08-31 23:59:59', 'CLOSED');

-- ===== THEATRE, CLASSIC, SPORTS, EXHIBITION, FAMILY (간략화 - 패턴 동일) =====

-- THEATRE C21-24 (4회차씩)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (21, '2026-03-25 19:30:00', '2026-02-25 10:00:00', '2026-03-24 23:59:59', 'OPEN'),
(21, '2026-03-26 14:00:00', '2026-02-25 10:00:00', '2026-03-25 23:59:59', 'OPEN'),
(21, '2026-03-27 19:30:00', '2026-02-25 10:00:00', '2026-03-26 23:59:59', 'OPEN'),
(21, '2026-03-28 19:30:00', '2026-03-23 10:00:00', '2026-03-27 23:59:59', 'READY'),
(22, '2026-04-05 19:30:00', '2026-03-25 10:00:00', '2026-04-04 23:59:59', 'READY'),
(22, '2026-04-06 14:00:00', '2026-03-25 10:00:00', '2026-04-05 23:59:59', 'READY'),
(23, '2026-05-01 19:30:00', NULL, NULL, 'DRAFT'),
(23, '2026-05-02 14:00:00', NULL, NULL, 'DRAFT'),
(24, '2026-01-15 19:30:00', '2025-12-15 10:00:00', '2026-01-14 23:59:59', 'CLOSED'),
(24, '2026-01-16 14:00:00', '2025-12-15 10:00:00', '2026-01-15 23:59:59', 'CLOSED');

-- CLASSIC C25-28
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (25, '2026-03-30 19:30:00', '2026-02-28 10:00:00', '2026-03-29 23:59:59', 'OPEN'),
(25, '2026-03-31 19:30:00', '2026-02-28 10:00:00', '2026-03-30 23:59:59', 'OPEN'),
(26, '2026-04-20 19:30:00', '2026-04-01 10:00:00', '2026-04-19 23:59:59', 'READY'),
(27, '2026-06-01 19:30:00', NULL, NULL, 'DRAFT'),
(28, '2026-02-10 19:30:00', '2026-01-10 10:00:00', '2026-02-09 23:59:59', 'CLOSED');

-- SPORTS C29-32 (주말 경기 패턴)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (29, '2026-03-22 14:00:00', '2026-03-15 10:00:00', '2026-03-21 23:59:59', 'OPEN'),
(29, '2026-03-23 14:00:00', '2026-03-16 10:00:00', '2026-03-22 23:59:59', 'READY'),
(30, '2026-04-05 14:00:00', '2026-03-25 10:00:00', '2026-04-04 23:59:59', 'READY'),
(31, '2026-07-01 14:00:00', NULL, NULL, 'DRAFT'),
(32, '2025-10-15 14:00:00', '2025-09-15 10:00:00', '2025-10-14 23:59:59', 'CLOSED');

-- EXHIBITION C33-36 (기간제 - 다회차)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (33, '2026-03-20 10:00:00', '2026-02-20 10:00:00', '2026-03-19 23:59:59', 'OPEN'),
(33, '2026-03-20 14:00:00', '2026-02-20 10:00:00', '2026-03-19 23:59:59', 'OPEN'),
(33, '2026-03-20 18:00:00', '2026-02-20 10:00:00', '2026-03-19 23:59:59', 'OPEN'),
(34, '2026-04-10 10:00:00', '2026-03-25 10:00:00', '2026-04-09 23:59:59', 'READY'),
(34, '2026-04-10 14:00:00', '2026-03-25 10:00:00', '2026-04-09 23:59:59', 'READY'),
(35, '2026-06-01 10:00:00', NULL, NULL, 'DRAFT'),
(36, '2026-01-20 10:00:00', '2025-12-20 10:00:00', '2026-01-19 23:59:59', 'CLOSED');

-- FAMILY C37-40 (주말 낮)
INSERT INTO concert_schedule (concert_id, play_time, booking_start, booking_end, status)
VALUES (37, '2026-03-22 11:00:00', '2026-03-01 10:00:00', '2026-03-21 23:59:59', 'OPEN'),
(37, '2026-03-23 11:00:00', '2026-03-01 10:00:00', '2026-03-22 23:59:59', 'OPEN'),
(38, '2026-04-13 11:00:00', '2026-03-25 10:00:00', '2026-04-12 23:59:59', 'READY'),
(39, '2026-05-10 11:00:00', NULL, NULL, 'DRAFT'),
(40, '2026-01-25 11:00:00', '2025-12-25 10:00:00', '2026-01-24 23:59:59', 'CLOSED');
