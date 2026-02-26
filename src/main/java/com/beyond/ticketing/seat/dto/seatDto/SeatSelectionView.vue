<template>
  <div class="mx-auto max-w-7xl p-4 py-10 md:p-8">
    <h1 class="text-2xl font-bold mb-6 text-slate-900">좌석 선택</h1>

    <div class="flex flex-col lg:flex-row gap-6">
      <!-- 좌석 배치도 영역 -->
      <div class="flex-1">
        <div class="relative w-full h-[600px] bg-slate-100 border border-slate-300 overflow-hidden rounded-xl shadow-inner">

          <!-- 로딩 중 표시 -->
          <div v-if="loading" class="absolute inset-0 flex items-center justify-center bg-white/50 z-10">
            <span class="text-slate-500 font-medium">좌석 정보를 불러오는 중...</span>
          </div>

          <!-- 구역(Section) 단위 렌더링 -->
          <div
            v-for="section in groupedSections"
            :key="section.sectionId"
            class="absolute border border-blue-200 bg-blue-50/30 transition-all duration-300"
            :style="getSectionStyle(section)"
          >
            <!-- 구역 이름 -->
            <div class="absolute -top-6 left-0 w-full text-center text-xs font-bold text-slate-500 whitespace-nowrap">
              {{ section.sectionName }}
            </div>

            <!-- 구역 내 좌석들 -->
            <div class="relative">
              <button
                v-for="seat in section.seats"
                :key="seat.seatId"
                class="absolute flex items-center justify-center text-[10px] rounded-sm transition-colors shadow-sm"
                :class="getSeatColorClass(seat)"
                :style="getSeatStyle(seat)"
                :disabled="isSeatDisabled(seat)"
                @click="toggleSeat(seat)"
                :title="`${seat.grade}석 ${seat.rowNo}열 ${seat.seatNo}번`"
              >
                <span class="scale-75">{{ seat.seatNo }}</span>
              </button>
            </div>
          </div>

        </div>
      </div>

      <!-- 우측 선택 정보 패널 -->
      <div class="w-full lg:w-80 space-y-4">

        <!-- 선점 타이머 (첫 좌석 선택 시 등장) -->
        <transition name="timer-fade">
          <div
            v-if="selectedSeats.length > 0"
            :class="timerCardClass"
            class="rounded-xl p-4 border transition-colors duration-500"
          >
            <div class="flex items-center justify-between mb-2">
              <span class="text-sm font-semibold flex items-center gap-1">
                <span>⏰</span> 선점 제한 시간
              </span>
              <span :class="timerTextClass" class="text-2xl font-mono font-bold tabular-nums">
                {{ timerDisplay }}
              </span>
            </div>

            <!-- 프로그레스 바 -->
            <div class="w-full bg-white/50 rounded-full h-2 overflow-hidden">
              <div
                :class="timerBarClass"
                class="h-2 rounded-full transition-all duration-1000"
                :style="{ width: timerProgress + '%' }"
              ></div>
            </div>

            <p :class="timerSubTextClass" class="text-xs mt-2">
              <template v-if="remainingSeconds > 60">
                선택하신 좌석은 {{ timerDisplay }} 후 자동 해제됩니다.
              </template>
              <template v-else-if="remainingSeconds > 0">
                곧 선점이 만료됩니다! 서둘러 예매를 완료해주세요.
              </template>
              <template v-else>
                선점 시간이 만료되었습니다.
              </template>
            </p>
          </div>
        </transition>

        <div class="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
          <h3 class="font-bold text-lg mb-3 text-slate-800">선택된 좌석</h3>

          <div v-if="selectedSeats.length === 0" class="text-slate-400 text-sm py-4 text-center">
            좌석을 선택해주세요.
          </div>

          <ul v-else class="space-y-2 mb-4">
            <li v-for="seat in selectedSeats" :key="seat.seatId" class="flex justify-between items-center text-sm p-2 bg-slate-50 rounded border border-slate-100">
              <div>
                <span class="font-bold text-slate-700">{{ seat.sectionName }}</span>
                <span class="text-slate-500 ml-1">{{ seat.rowNo }}열 {{ seat.seatNo }}번</span>
              </div>
              <div class="font-medium text-blue-600">
                {{ seat.price.toLocaleString() }}원
              </div>
            </li>
          </ul>

          <div class="border-t border-slate-100 pt-3 flex justify-between items-center font-bold text-slate-900">
            <span>총 결제금액</span>
            <span class="text-xl text-blue-600">{{ totalPrice.toLocaleString() }}원</span>
          </div>

          <button
            class="w-full mt-4 bg-blue-600 hover:bg-blue-700 text-white font-bold py-3 rounded-lg transition-colors disabled:bg-slate-300 disabled:cursor-not-allowed"
            :disabled="selectedSeats.length === 0"
          >
            예매하기
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { useApi } from '../../composables/useApi'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'

export default {
  name: 'SeatSelectionView',
  data() {
    return {
      api: null,
      scheduleId: 1, // 실제로는 route params에서 가져와야 함
      seatList: [],
      selectedSeats: [],
      loading: false,
      seatSize: 24,
      seatGap: 4,
      stompClient: null,
      // ─── 타이머 ─────────────────────────────────────────────────────────
      remainingSeconds: 300,
      countdownInterval: null,
    }
  },
  computed: {
    // ─── 타이머 computed ────────────────────────────────────────────────────
    timerDisplay() {
      const m = Math.floor(this.remainingSeconds / 60);
      const s = this.remainingSeconds % 60;
      return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
    },
    timerProgress() {
      return (this.remainingSeconds / 300) * 100;
    },
    // 남은 시간에 따라 카드 색상 변경
    timerCardClass() {
      if (this.remainingSeconds > 60) return 'bg-blue-50 border-blue-200';
      if (this.remainingSeconds > 30) return 'bg-orange-50 border-orange-300';
      return 'bg-red-50 border-red-400';
    },
    timerTextClass() {
      if (this.remainingSeconds > 60) return 'text-blue-600';
      if (this.remainingSeconds > 30) return 'text-orange-500';
      return 'text-red-600 animate-pulse';
    },
    timerBarClass() {
      if (this.remainingSeconds > 60) return 'bg-blue-500';
      if (this.remainingSeconds > 30) return 'bg-orange-400';
      return 'bg-red-500';
    },
    timerSubTextClass() {
      if (this.remainingSeconds > 60) return 'text-blue-400';
      if (this.remainingSeconds > 30) return 'text-orange-400';
      return 'text-red-500 font-semibold';
    },
    groupedSections() {
      const sections = {};
      this.seatList.forEach(seat => {
        if (!sections[seat.sectionId]) {
          sections[seat.sectionId] = {
            sectionId: seat.sectionId,
            sectionName: seat.sectionName,
            x: seat.sectionX || 0,
            y: seat.sectionY || 0,
            rotation: seat.sectionRotation || 0,
            seats: []
          };
        }
        sections[seat.sectionId].seats.push(seat);
      });
      return Object.values(sections);
    },
    totalPrice() {
      return this.selectedSeats.reduce((sum, seat) => sum + seat.price, 0);
    }
  },
  created() {
    this.api = useApi();
  },
  mounted() {
    this.fetchSeats();
    this.connectWebSocket();
    // 브라우저 닫기 / 새로고침 / 외부 URL 이동 시 선점 해제
    window.addEventListener('beforeunload', this.handleBeforeUnload);
  },
  beforeUnmount() {
    // Vue Router 내 SPA 페이지 이동 시 선점 해제
    this.releaseAllSeats();
    this.stopCountdown();
    this.disconnectWebSocket();
    window.removeEventListener('beforeunload', this.handleBeforeUnload);
  },
  methods: {
    // ─── 좌석 데이터 로드 ───────────────────────────────────────────────────
    async fetchSeats() {
      this.loading = true;
      try {
        const response = await this.api.get(`/concerts/schedules/${this.scheduleId}/seats`);
        this.seatList = response;
      } catch (error) {
        console.error('좌석 정보를 불러오는데 실패했습니다.', error);
      } finally {
        this.loading = false;
      }
    },

    // ─── WebSocket ──────────────────────────────────────────────────────────
    connectWebSocket() {
      this.stompClient = new Client({
        webSocketFactory: () => new SockJS('http://localhost:8082/ws-seatHold'),
        onConnect: () => {
          // 전체 좌석 상태 변경 구독
          this.stompClient.subscribe('/topic/seat', (message) => {
            const { seatId, status } = JSON.parse(message.body);
            this.applyRemoteSeatStatus(seatId, status);
          });
        },
        onStompError: (frame) => {
          console.error('WebSocket 연결 오류:', frame);
        },
      });
      this.stompClient.activate();
    },
    disconnectWebSocket() {
      if (this.stompClient) {
        this.stompClient.deactivate();
        this.stompClient = null;
      }
    },
    // WebSocket 메시지를 받아 좌석 상태 반영
    applyRemoteSeatStatus(seatId, status) {
      const seat = this.seatList.find(s => s.seatId === seatId);
      if (!seat) return;

      if (status === 'HOLD') {
        // 내가 선점한 좌석의 HOLD 메시지는 무시 (toggleSeat에서 이미 처리)
        const isMine = this.selectedSeats.some(s => s.seatId === seatId);
        if (!isMine) seat.status = 'HOLD';

      } else if (status === 'RELEASE') {
        seat.status = 'AVAILABLE';

        // 내가 선점한 좌석이 TTL 만료로 해제된 경우 → selectedSeats에서 제거 후 재선점 가능하게
        const index = this.selectedSeats.findIndex(s => s.seatId === seatId);
        if (index !== -1) {
          const expired = this.selectedSeats[index];
          this.selectedSeats.splice(index, 1);
          // 모든 좌석이 만료로 해제된 경우 타이머 초기화
          if (this.selectedSeats.length === 0) {
            this.stopCountdown();
          }
          alert(
            `⏰ ${expired.sectionName} ${expired.rowNo}열 ${expired.seatNo}번 좌석의\n` +
            `선점 시간(5분)이 만료되었습니다.\n다시 선택하시면 재선점됩니다.`
          );
        }
      }
    },

    // ─── 좌석 선택 / 해제 ──────────────────────────────────────────────────
    async toggleSeat(seat) {
      const index = this.selectedSeats.findIndex(s => s.seatId === seat.seatId);

      if (index === -1) {
        // 선점 요청
        try {
          await this.api.post(`/seat-holds/${seat.seatId}`);
          this.selectedSeats.push(seat);
          seat.status = 'HOLD';
          // 첫 번째 좌석 선택 시 카운트다운 시작
          if (this.selectedSeats.length === 1) {
            this.startCountdown();
          }
        } catch (error) {
          const msg = error.response?.data?.message || '좌석 선점에 실패했습니다.';
          alert(msg);
        }
      } else {
        // 선점 해제 요청
        try {
          await this.api.delete(`/seat-holds/${seat.seatId}`);
          this.selectedSeats.splice(index, 1);
          seat.status = 'AVAILABLE';
          // 모든 좌석 해제 시 타이머 초기화
          if (this.selectedSeats.length === 0) {
            this.stopCountdown();
          }
        } catch (error) {
          console.error('좌석 해제 실패:', error);
        }
      }
    },

    // ─── 창 닫기 처리 ───────────────────────────────────────────────────────
    /**
     * beforeunload: 브라우저 닫기 / 새로고침 / 외부 URL 이동
     * keepalive: true → 페이지가 닫혀도 요청이 완료될 때까지 브라우저가 유지
     */
    handleBeforeUnload() {
      const token = localStorage.getItem('accessToken');
      this.selectedSeats.forEach(seat => {
        fetch(`/api/seat-holds/${seat.seatId}`, {
          method: 'DELETE',
          headers: { 'Authorization': `Bearer ${token}` },
          keepalive: true,
        });
      });
    },
    /**
     * beforeUnmount: SPA 내 Vue Router 페이지 이동
     * (beforeunload는 발생하지 않으므로 여기서 API 호출)
     */
    async releaseAllSeats() {
      if (this.selectedSeats.length === 0) return;
      const promises = this.selectedSeats.map(seat =>
        this.api.delete(`/seat-holds/${seat.seatId}`).catch(() => {})
      );
      await Promise.all(promises);
    },

    // ─── 타이머 ─────────────────────────────────────────────────────────────
    startCountdown() {
      this.remainingSeconds = 300;
      this.countdownInterval = setInterval(() => {
        if (this.remainingSeconds > 0) {
          this.remainingSeconds--;
        } else {
          // 0초 도달: 타이머 멈춤 (실제 해제는 WebSocket RELEASE 메시지가 처리)
          this.stopCountdown();
        }
      }, 1000);
    },
    stopCountdown() {
      if (this.countdownInterval) {
        clearInterval(this.countdownInterval);
        this.countdownInterval = null;
      }
      this.remainingSeconds = 300;
    },

    // ─── 스타일 헬퍼 ────────────────────────────────────────────────────────
    /**
     * 내 선택 좌석 여부를 status보다 먼저 체크해야
     * 내가 선점한 좌석이 회색으로 보이는 버그 방지
     */
    getSeatColorClass(seat) {
      const isSelected = this.selectedSeats.some(s => s.seatId === seat.seatId);
      if (isSelected) return 'bg-purple-600 text-white border border-purple-600 z-10 ring-2 ring-purple-200';
      if (seat.status !== 'AVAILABLE') return 'bg-slate-300 text-slate-400 cursor-not-allowed border border-slate-300';

      if (seat.grade === 'VIP') return 'bg-pink-100 text-pink-700 border border-pink-200 hover:bg-pink-200';
      if (seat.grade === 'R') return 'bg-green-100 text-green-700 border border-green-200 hover:bg-green-200';
      return 'bg-blue-100 text-blue-700 border border-blue-200 hover:bg-blue-200';
    },
    // 내가 선점한 좌석은 다시 클릭해서 해제할 수 있어야 하므로 disabled 제외
    isSeatDisabled(seat) {
      const isSelected = this.selectedSeats.some(s => s.seatId === seat.seatId);
      if (isSelected) return false;
      return seat.status !== 'AVAILABLE';
    },
    getSectionStyle(section) {
      return {
        left: `${section.x}px`,
        top: `${section.y}px`,
        transform: `rotate(${section.rotation}deg)`,
        transformOrigin: 'top left',
      };
    },
    getSeatStyle(seat) {
      const colIndex = seat.seatNo - 1;
      const rowIndex = seat.rowNo - 1;
      return {
        width: `${this.seatSize}px`,
        height: `${this.seatSize}px`,
        left: `${colIndex * (this.seatSize + this.seatGap)}px`,
        top: `${rowIndex * (this.seatSize + this.seatGap)}px`
      };
    },
  }
}
</script>

<style scoped>
/* 타이머 카드 등장/퇴장 애니메이션 */
.timer-fade-enter-active,
.timer-fade-leave-active {
  transition: opacity 0.4s ease, transform 0.4s ease;
}
.timer-fade-enter-from,
.timer-fade-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
