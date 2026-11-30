<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Building2, CalendarCheck2, ClipboardCheck, LoaderCircle, RefreshCw, Save, Trash2, UsersRound } from 'lucide-vue-next'
import { getClassOptions } from '@/api/class'
import { deleteDuty, getDailyDuties, getDutyPage, saveDailyDuties } from '@/api/teaching'
import type { ClassOption } from '@/types/class'
import type { DailyDutyItemRequest, DailyDutySlot, DutyRecord } from '@/types/teaching'
import { useToast } from '@/composables/toast'
import '@/styles/teaching.css'

const { show } = useToast()
const dutyDate = ref(localDate(new Date()))
const classSlots = ref<DailyDutySlot[]>([]), campusSlots = ref<DailyDutySlot[]>([])
const teachers = ref<ClassOption[]>([]), records = ref<DutyRecord[]>([])
const loading = ref(false), saving = ref(false)
const selectedTeachers = reactive<Record<string, number>>({})
const query = reactive({ pageNum:1,pageSize:10,startDate:'',endDate:'' })
const total = ref(0)
const assignedCount = computed(()=>[...classSlots.value,...campusSlots.value].filter(slot=>selectedTeachers[key(slot)]).length)

async function loadPanel(){loading.value=true;try{const view=await getDailyDuties(dutyDate.value);classSlots.value=view.classDutyList;campusSlots.value=view.campusDutyList;Object.keys(selectedTeachers).forEach(k=>delete selectedTeachers[k]);[...classSlots.value,...campusSlots.value].forEach(slot=>selectedTeachers[key(slot)]=slot.teacherId||0)}catch(error){show(error instanceof Error?error.message:'值班面板加载失败','error')}finally{loading.value=false}}
async function loadHistory(){try{const page=await getDutyPage({...query,startDate:query.startDate||undefined,endDate:query.endDate||undefined});records.value=page.list;total.value=page.total}catch(error){show(error instanceof Error?error.message:'值班历史加载失败','error')}}
async function save(){const classDutyList:DailyDutyItemRequest[]=classSlots.value.filter(s=>selectedTeachers[key(s)]).map(s=>({classId:s.classId!,teacherId:selectedTeachers[key(s)],dutyType:s.dutyType,remark:s.remark||undefined}));const campusDutyList:DailyDutyItemRequest[]=campusSlots.value.filter(s=>selectedTeachers[key(s)]).map(s=>({campusId:s.campusId,teacherId:selectedTeachers[key(s)],dutyType:'EVENING_STUDY_CAMPUS',remark:s.remark||undefined}));saving.value=true;try{const count=await saveDailyDuties(dutyDate.value,classDutyList,campusDutyList);show(`已保存 ${count} 条值班安排`,'success');await Promise.all([loadPanel(),loadHistory()])}catch(error){show(error instanceof Error?error.message:'日期值班保存失败','error')}finally{saving.value=false}}
async function remove(record:DutyRecord){if(!record.id||!window.confirm(`确认删除 ${record.dutyDate} 的值班记录吗？`))return;try{await deleteDuty(record.id);show('值班记录已删除','success');await Promise.all([loadHistory(),record.dutyDate===dutyDate.value?loadPanel():Promise.resolve()])}catch(error){show(error instanceof Error?error.message:'值班删除失败','error')}}
function key(slot:DailyDutySlot){return slot.classId?`class-${slot.classId}-${slot.dutyType}`:`campus-${slot.campusId}`}
function dutyLabel(type:string){return {EVENING_STUDY_CLASS:'班级晚自习',EVENING_STUDY_CAMPUS:'校区统一值班',SELF_STUDY_CLASS:'自习日值班'}[type]||type}
function localDate(date:Date){const y=date.getFullYear(),m=String(date.getMonth()+1).padStart(2,'0'),d=String(date.getDate()).padStart(2,'0');return `${y}-${m}-${d}`}
onMounted(async()=>{try{teachers.value=(await getClassOptions()).teachers;await Promise.all([loadPanel(),loadHistory()])}catch(error){show(error instanceof Error?error.message:'值班管理初始化失败','error')}})
</script>

<template>
  <div class="teaching-page page-enter">
    <section class="teaching-hero duty-hero"><div><p class="eyebrow">DUTY ROSTER / DAILY CONTROL</p><h2>值班管理</h2><p>从当天实际课表生成待排班槽位，同时安排班级值班与校区统一值班。</p></div><div class="teaching-hero__metric"><ClipboardCheck :size="28"/><span>已安排槽位</span><strong>{{ assignedCount }}</strong><small>{{ dutyDate }}</small></div></section>
    <section class="teaching-toolbar"><label><span>排班日期</span><input v-model="dutyDate" type="date" @change="loadPanel" /></label><div class="duty-rule"><CalendarCheck2 :size="18"/><p>班级晚自习 19:00–21:00 · 校区统一值班 21:00–22:30 · 自习日 09:00–18:00</p></div><button class="button button--ghost" @click="loadPanel"><RefreshCw :size="16"/>刷新</button><button class="button teaching-primary" :disabled="saving" @click="save"><LoaderCircle v-if="saving" class="spin" :size="16"/><Save v-else :size="16"/>覆盖保存当天</button></section>
    <div v-if="loading" class="teaching-loading"><LoaderCircle class="spin"/>正在根据课表生成值班槽位…</div><div v-else class="duty-columns"><section class="duty-panel"><header><span><UsersRound :size="20"/></span><div><p>CLASS DUTY</p><h3>班级值班</h3></div><b>{{ classSlots.length }}</b></header><div v-if="!classSlots.length" class="teaching-empty">当天没有正常上课或自习班级</div><article v-for="slot in classSlots" :key="key(slot)"><div><small>{{ slot.campusLocation }} · {{ dutyLabel(slot.dutyType) }}</small><strong>{{ slot.classPeriod }}</strong><span>{{ slot.startTime }} — {{ slot.endTime }}</span></div><select v-model.number="selectedTeachers[key(slot)]"><option :value="0">暂不安排</option><option v-for="teacher in teachers" :key="teacher.id" :value="teacher.id">{{ teacher.name }}</option></select></article></section><section class="duty-panel campus-duty"><header><span><Building2 :size="20"/></span><div><p>CAMPUS DUTY</p><h3>校区统一值班</h3></div><b>{{ campusSlots.length }}</b></header><div v-if="!campusSlots.length" class="teaching-empty">当天没有需要统一值班的校区</div><article v-for="slot in campusSlots" :key="key(slot)"><div><small>21:00 — 22:30</small><strong>{{ slot.campusLocation }}</strong><span>覆盖该校区当天所有班级</span></div><select v-model.number="selectedTeachers[key(slot)]"><option :value="0">暂不安排</option><option v-for="teacher in teachers" :key="teacher.id" :value="teacher.id">{{ teacher.name }}</option></select></article></section></div>
    <section class="duty-history"><header><div><p>DUTY ARCHIVE</p><h3>值班记录</h3></div><div><input v-model="query.startDate" type="date"/><span>至</span><input v-model="query.endDate" type="date"/><button @click="loadHistory">查询</button></div></header><div class="duty-table-wrap"><table><thead><tr><th>日期</th><th>范围</th><th>类型 / 时间</th><th>值班讲师</th><th>备注</th><th></th></tr></thead><tbody><tr v-for="record in records" :key="record.id || `${record.dutyDate}-${record.dutyType}-${record.teacherId}`"><td>{{ record.dutyDate }}</td><td><strong>{{ record.classPeriod || record.campusLocation }}</strong><small>{{ record.classPeriod ? record.campusLocation : '校区统一' }}</small></td><td><strong>{{ dutyLabel(record.dutyType) }}</strong><small>{{ record.startTime }}–{{ record.endTime }}</small></td><td>{{ record.teacherName }}</td><td>{{ record.remark || '—' }}</td><td><button class="danger-icon" @click="remove(record)"><Trash2 :size="15"/></button></td></tr><tr v-if="!records.length"><td colspan="6"><div class="teaching-empty">暂无值班记录</div></td></tr></tbody></table></div><footer>共 {{ total }} 条记录</footer></section>
  </div>
</template>
