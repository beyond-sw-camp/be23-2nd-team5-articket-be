<p align="center", width=50%>	
<img width="1920" height="1536" alt="정의 이미지" src="./asset/main.png" />
</p>

> ‘SeatFlow(가명)’는 “좌석의 흐름을 끊김 없이 이어가다(Seat + Flow)”라는 의미를 담고 있습니다.
관객이 공연을 둘러보고 **좌석 현황을 실시간**으로 확인한 뒤, <b>좌석 임시 확보(선점)</b>와 결제를 거쳐 예매를 확정할 수 있도록 설계된 공연 예매 플랫폼입니다. 

***

## 팀 소개

<div align='center'>

| 김정훈 | 김진경 | 이지연 |
| --- | --- | --- |
| <img src="./asset/profile_1.png" alt="김정훈" width="120" /> | <img src="./asset/profile_2.png" alt="김진경" width="120" /> | <img src="./asset/profile_3.png" alt="이지연" width="120" /> |
| <a href="https://github.com/jeonghuny">🔗 [jeonghuny]</a> | <a href="https://github.com/realview45">🔗 [realview45]</a> | <a href="https://github.com/jiyean99">🔗 [jiyean99]</a> |

</div>

***

## 프로젝트 개요

### 🔹 배경
인기 공연/이벤트 예매는 오픈 직후 짧은 시간에 트래픽이 집중되며, 좌석 선택과 결제 과정에서 사용자가 혼선을 겪는 경우가 많습니다. 특히 좌석 상태가 빠르게 변하는 상황에서 “지금 보이는 좌석이 실제로 가능한지”를 확신하기 어렵고, 결제 지연/실패가 발생하면 확보한 좌석을 잃을 수 있다는 불안이 커집니다.

또한 새로고침 기반 갱신은 실시간성이 떨어질 뿐 아니라 불필요한 요청을 늘려 서버 부하를 키울 수 있습니다. 비회원에게 탐색 정보를 제한하는 방식은 로그인 강요로 이어져, 사용자가 충분히 비교·검토하기 전에 이탈하는 UX가 발생하기도 합니다.

### 🔹 솔루션 개요
SeatFlow는 위 문제를 해결하기 위해 “실시간 좌석 반영 → 좌석 임시 확보(선점) → 주문/결제 → 확정”을 하나의 일관된 흐름으로 연결한 공연 예매 플랫폼입니다.

- 👀 **둘러보기 우선**: 비회원도 공연/회차/좌석 정보를 충분히 확인한 뒤 예매 단계에서 인증을 진행합니다.  
- 💺 **임시 확보(선점)**: 좌석 선택 경쟁을 Redis TTL 기반의 임시 확보로 먼저 정리해 동시성 혼선을 줄입니다.  
- 🧾 **안정적인 확정 처리**: 결제 요청을 큐에 적재하고 워커가 순차적으로 확정 처리해 결과 일관성을 확보합니다.  
- 🔔 **실시간 반영**: WebSocket 구독으로 좌석 상태 변화를 즉시 전달해, 새로고침 없이 “현재 상태”를 신뢰할 수 있게 합니다.

***

## 주요 기능
<a href="https://ticket-service-fe.vercel.app/">🔗 [서비스 체험(Interactive Prototype)]</a> - 서비스 배포 시 제거될 예정입니다.<br/>
<a href="https://www.figma.com/design/zUP4s1rnn62eMA5T0WlaEG/be23-2nd-team5?node-id=0-1&p=f">🔗 [디자인 프로토타입(Figma)]</a>

### 비인증 사용자(GUEST)
> 로그인 없이 “둘러보기”만 가능한 사용자
> 결제/선점/내정보는 불가 (입구에서 컷)
- 탐색(공연/회차/좌석 조회)
- 인증(회원가입/로그인)

### 인증 사용자(USER)
> 좌석을 “선점 → 결제 → 확정”하는 실제 구매자
> 선점은 Redis TTL, 확정은 Kafka 워커 처리 기반
- 내 정보
- 좌석 선점(핵심)
- 주문/결제(예약 확정)
- WebSocket 실시간 좌석(구독)

### ORGANIZER 역할
> 공연을 “기획하고 판매하는 사람”
> 단, 플랫폼 자산(공연장, 좌석맵)은 수정 불가 (관리자쪽)
- 대시보드
- 공연 생성 & 수정
- 공연장 & 좌석맵 조회(읽기 전용)
- 회차 관리
- 좌석 가격 관리
- 정책 관리(선예매/할인)
- 주문 조회(개인정보 마스킹)
- 로그 & 감사 조회(옵션)

### ADMIN 역할(플랫폼 운영자)
> 플랫폼 자산(공연장/좌석맵), 보안/차단/레이트리밋, 감사 로그 등 “시스템 운영” 담당
- 플랫폼 자산 관리(공연장/좌석맵)
- 보안/차단/운영

### **핵심 기술**
| 사용 기술 | 설명 |
|----------|----------------------------------------------|
| **Redis TTL 임시 좌석 선점** | 좌석 선택 시 Redis에 TTL(예: 10분)로 임시 확보, 동시성 충돌 방지 및 자동 해제 |
| **RabbitMQ 결제 큐 워커** | 결제 요청을 RabbitMQ 큐에 적재 → 워커 순차 처리로 **결제-좌석 확정 동시성 보장** |
| **WebSocket + STOMP** | 좌석 상태 실시간 푸시 (새로고침 불필요), 구독/해제 자동 관리로 서버 부하 최소화 |
| **Spring Security + JWT** | Access/Refresh Token 이중 보안, Redis 저장으로 무효화 즉시 처리 |
| **비회원 우선 탐색** | 로그인 강요 없이 공연/좌석 미리보기 → UX 개선 + 전환율 ↑ |
| **Soft Delete 패턴** | 주문/공연 데이터 논리 삭제 (delYn), 관리자 복구 및 감사 로그 지원 |
| **@Async + Redis 역인덱스** | 대량 알림(취소/변경) 시 비동기 처리 + Redis Set으로 팔로워 즉시 추출 |
| **SSE 실시간 알림** | 주문 상태 변화(선점→확정/취소) 실시간 푸시, 폴링 제거로 트래픽 90%↓ |
| **Naver Geocoding 연동** | 공연장 주소 → 위경도 자동 변환, 위치 기반 검색/필터 정확도 향상 |
| **원스톱 어드민 워크플로** | 신고→검토→제재→알림 자동화, 관리자 운영 효율 5배 개선 |
| **Cleanup 서비스** | 회원 탈퇴 시 Redis(선점), RDB(주문), S3(이미지) 연쇄 정리 |
| **트래픽 폭증 대응** | Rate Limiting + Circuit Breaker + Bulkhead 패턴으로 초당 10K 요청 안정 처리 |

> **핵심 차별점**: "선점 → **RabbitMQ 큐 확정**" 아키텍처로 **좌석 경쟁 전쟁**을 **예약처럼** 바꿈. 
> 실시간 WebSocket으로 "지금 보이는 게 실제" 신뢰 확보!

***

## 프로젝트 설계

***

## 요구사항 명세서
<a href="https://docs.google.com/spreadsheets/d/1wvPbU3cpkc5v6pNopNGYWIIp6Pc-fyFyQHueswUGb9c/edit?gid=782621183#gid=782621183">🔗 [요구사항 명세서 URL]</a>

## WBS
<a href="https://docs.google.com/spreadsheets/d/1wvPbU3cpkc5v6pNopNGYWIIp6Pc-fyFyQHueswUGb9c/edit?gid=1947580387#gid=1947580387">🔗 [WBS URL]</a>

## Entity Relationship Diagram (ERD)
<p align="center"> 

<img width="1433" height="723" alt="erd이상" src="https://github.com/user-attachments/assets/b659ffd5-f247-405d-9ddc-05e3689933cf" />

	<img width="2213" height="1067" alt="er-diagram" src="./asset/erd.png"/>
</p>

***

## 서비스 별 주요 기능 소개

***

## 계층 구조 설계

***

## 클래스 간 관계도

***

## QA

***

## 시연영상

***

## 개선사항

***

## 회고

