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
                :disabled="seat.status !== 'AVAILABLE'"
                @click="toggleSeat(seat)"
                :title="`${seat.grade}석 ${seat.rowNo}열 ${seat.seatNo}번`"
              >
                <!-- 좌석 번호가 작아서 안 보일 수 있으므로 필요시 숨김 처리 -->
                <span class="scale-75">{{ seat.seatNo }}</span>
              </button>
            </div>
          </div>

        </div>
      </div>

      <!-- 우측 선택 정보 패널 -->
      <div class="w-full lg:w-80 space-y-4">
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

export default {
  name: 'SeatSelectionView',
  data() {
    return {
      api: null,
      scheduleId: 1, // 테스트용 스케줄 ID (실제로는 route params에서 가져와야 함)
      seatList: [],
      selectedSeats: [],
      loading: false,
      seatSize: 24, // 좌석 크기 (px)
      seatGap: 4,   // 좌석 간격 (px)
    }
  },
  computed: {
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
  },
  methods: {
    async fetchSeats() {
      this.loading = true;
      try {
        // 백엔드 API 호출 (경로는 실제 API 명세에 맞게 수정 필요)
        const response = await this.api.get(`/concerts/schedules/${this.scheduleId}/seats`);
        this.seatList = response; // useApi는 response.data를 반환한다고 가정
      } catch (error) {
        console.error('좌석 정보를 불러오는데 실패했습니다.', error);
      } finally {
        this.loading = false;
      }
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
    getSeatColorClass(seat) {
      if (seat.status !== 'AVAILABLE') return 'bg-slate-300 text-slate-400 cursor-not-allowed border border-slate-300';
      
      const isSelected = this.selectedSeats.some(s => s.seatId === seat.seatId);
      if (isSelected) return 'bg-purple-600 text-white border border-purple-600 z-10 ring-2 ring-purple-200';

      // 등급별 색상
      if (seat.grade === 'VIP') return 'bg-pink-100 text-pink-700 border border-pink-200 hover:bg-pink-200';
      if (seat.grade === 'R') return 'bg-green-100 text-green-700 border border-green-200 hover:bg-green-200';
      return 'bg-blue-100 text-blue-700 border border-blue-200 hover:bg-blue-200';
    },
    toggleSeat(seat) {
      const index = this.selectedSeats.findIndex(s => s.seatId === seat.seatId);
      if (index === -1) {
        this.selectedSeats.push(seat);
      } else {
        this.selectedSeats.splice(index, 1);
      }
    }
  }
}
</script>