<template>
  <div class="max-w-2xl mx-auto">
    <h1 class="text-2xl font-bold mb-6">공연장 등록</h1>
    
    <form @submit.prevent="submitForm" class="bg-white shadow-md rounded px-8 pt-6 pb-8 mb-4 space-y-4">
      <!-- 공연장 이름 -->
      <div>
        <label class="block text-gray-700 text-sm font-bold mb-2">
          공연장 이름 <span class="text-red-500">*</span>
        </label>
        <input 
          v-model="form.name" 
          required 
          class="shadow appearance-none border rounded w-full py-2 px-3 text-gray-700 leading-tight focus:outline-none focus:shadow-outline"
          placeholder="공연장 이름을 입력하세요"
        />
      </div>

      <!-- 주소 검색 -->
      <div>
        <label class="block text-gray-700 text-sm font-bold mb-2">
          주소 <span class="text-red-500">*</span>
        </label>
        <div class="flex gap-2">
          <input 
            v-model="form.roadAddress" 
            readonly 
            placeholder="주소 검색을 클릭하세요"
            class="shadow appearance-none border rounded w-full py-2 px-3 text-gray-700 leading-tight focus:outline-none focus:shadow-outline bg-gray-50"
          />
          <button 
            type="button" 
            @click="openPostcode"
            class="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded focus:outline-none focus:shadow-outline"
          >
            검색
          </button>
        </div>
      </div>

      <!-- 상세 주소 -->
      <div>
        <label class="block text-gray-700 text-sm font-bold mb-2">
          상세 주소
        </label>
        <input 
          v-model="form.addressDetail" 
          class="shadow appearance-none border rounded w-full py-2 px-3 text-gray-700 leading-tight focus:outline-none focus:shadow-outline"
          placeholder="상세 주소를 입력하세요 (예: 3층, 대강당)"
        />
      </div>

      <!-- 위도 / 경도 -->
      <div class="grid grid-cols-2 gap-4">
        <div>
          <label class="block text-gray-700 text-sm font-bold mb-2">위도 (Latitude)</label>
          <input 
            v-model.number="form.latitude" 
            type="number" 
            step="any" 
            class="shadow appearance-none border rounded w-full py-2 px-3 text-gray-700 leading-tight focus:outline-none focus:shadow-outline"
          />
        </div>
        <div>
          <label class="block text-gray-700 text-sm font-bold mb-2">경도 (Longitude)</label>
          <input 
            v-model.number="form.longitude" 
            type="number" 
            step="any" 
            class="shadow appearance-none border rounded w-full py-2 px-3 text-gray-700 leading-tight focus:outline-none focus:shadow-outline"
          />
        </div>
      </div>

      <!-- 에러 메시지 -->
      <p v-if="errorMessage" class="text-red-500 text-xs italic">{{ errorMessage }}</p>

      <!-- 버튼 -->
      <div class="flex items-center justify-between mt-6">
        <button 
          type="submit" 
          :disabled="isSubmitting"
          class="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded focus:outline-none focus:shadow-outline disabled:opacity-50"
        >
          {{ isSubmitting ? '등록 중...' : '등록' }}
        </button>
        <router-link to="/admin/venues" class="inline-block align-baseline font-bold text-sm text-blue-500 hover:text-blue-800">
          취소
        </router-link>
      </div>
    </form>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import venueService from '@/services/venueService';

const router = useRouter();
const isSubmitting = ref(false);
const errorMessage = ref('');

const form = ref({
  name: '',
  roadAddress: '',
  addressDetail: '',
  postCode: '',
  sido: '',
  sigungu: '',
  eupmyeondong: '',
  road: '',
  latitude: null,
  longitude: null
});

onMounted(() => {
  const script = document.createElement('script');
  script.src = '//t1.daumcdn.net/mapjsapi/bundle/postcode/prod/postcode.v2.js';
  document.head.appendChild(script);

  // 카카오 지도 API (Geocoding 용)
  const mapScript = document.createElement('script');
  mapScript.src = '//dapi.kakao.com/v2/maps/sdk.js?autoload=false&appkey=2cad4c772108d71145e2b1986355aefb&libraries=services';
  document.head.appendChild(mapScript);
});

const openPostcode = () => {
  if (!window.daum || !window.daum.Postcode) {
    alert('우편번호 서비스가 로드되지 않았습니다. 잠시 후 다시 시도해주세요.');
    return;
  }

  new window.daum.Postcode({
    oncomplete: function(data) {
      form.value.roadAddress = data.roadAddress || data.jibunAddress;
      form.value.postCode = data.zonecode;
      form.value.sido = data.sido;
      form.value.sigungu = data.sigungu;
      form.value.eupmyeondong = data.bname;
      form.value.road = data.roadname;

      // 주소로 좌표 검색 (Geocoding)
      if (window.kakao && window.kakao.maps) {
        window.kakao.maps.load(() => {
          const geocoder = new window.kakao.maps.services.Geocoder();
          const addr = data.roadAddress || data.jibunAddress;

          geocoder.addressSearch(addr, (result, status) => {
            if (status === window.kakao.maps.services.Status.OK) {
              // API 결과는 문자열일 수 있으므로 숫자로 변환
              form.value.latitude = Number(result[0].y); // 위도
              form.value.longitude = Number(result[0].x); // 경도
            }
          });
        });
      }
    }
  }).open();
};

const submitForm = async () => {
  isSubmitting.value = true;
  errorMessage.value = '';

  try {
    // 백엔드 DTO 구조(VenueCreateReqDto)에 맞게 데이터 변환
    const payload = {
      name: form.value.name,
      addressDetail: form.value.addressDetail,
      venueAddressReqDto: {
        formattedAddress: form.value.roadAddress,
        road: form.value.road,
        postCode: form.value.postCode,
        sido: form.value.sido,
        sigungu: form.value.sigungu,
        eupmyeondong: form.value.eupmyeondong,
        latitude: form.value.latitude,
        longitude: form.value.longitude
      }
    };

    await venueService.create(payload);
    router.push('/admin/venues');
  } catch (error) {
    console.error(error);
    errorMessage.value = error.response?.data?.message || '공연장 등록에 실패했습니다.';
  } finally {
    isSubmitting.value = false;
  }
};
</script>
