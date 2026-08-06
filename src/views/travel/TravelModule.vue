<template>
  <div class="module-page">
    <el-tabs v-model="activeTab" type="border-card" @tab-change="onTabChange">
      <el-tab-pane label="新建出差" name="apply">
        <div class="apply-form" style="max-width: 820px">
          <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
            <el-form-item label="审批模板" prop="templateId">
              <el-select v-model="form.templateId" placeholder="请选择审批模板" style="width:100%">
                <el-option v-for="t in templates" :key="t.id" :label="t.name" :value="t.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="出差目的地" prop="destination">
              <el-input v-model="form.destination" placeholder="如：北京、上海" />
            </el-form-item>
            <el-form-item label="出差事由" prop="reason">
              <el-input v-model="form.reason" type="textarea" :rows="3" placeholder="出差目的和内容" />
            </el-form-item>
            <el-form-item label="开始日期" prop="startDate">
              <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            </el-form-item>
            <el-form-item label="结束日期" prop="endDate">
              <el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            </el-form-item>
            <el-form-item label="出差天数"><el-input-number v-model="form.days" :min="0.5" :step="0.5" :precision="1" /></el-form-item>
            <el-form-item label="预算金额" prop="budget">
              <el-input-number v-model="form.budget" :min="0" :precision="2" :step="100" controls-position="right" /> 元
            </el-form-item>
            <el-form-item><el-button type="primary" @click="handleSubmit" :loading="submitting">提交申请</el-button></el-form-item>
          </el-form>
        </div>
      </el-tab-pane>

      <el-tab-pane label="我的记录" name="list">
        <div class="list-filter">
          <el-select v-model="filterStatus" clearable placeholder="状态" size="small" style="width:120px" @change="loadList">
            <el-option label="待审批" value="PENDING" /><el-option label="已通过" value="APPROVED" /><el-option label="已驳回" value="REJECTED" />
          </el-select>
        </div>
        <el-table :data="list" border size="small" v-loading="loadingList" @row-click="r=>viewDetail(r.id)">
          <el-table-column prop="id" label="ID" width="65" />
          <el-table-column v-if="isAdmin" prop="applicantName" label="申请人" width="90" />
          <el-table-column prop="destination" label="目的地" width="110" />
          <el-table-column prop="reason" label="事由" min-width="150" show-overflow-tooltip />
          <el-table-column label="日期" width="170"><template #default="{row}">{{row.startDate}} ~ {{row.endDate}}</template></el-table-column>
          <el-table-column label="预算" width="95" align="right"><template #default="{row}">¥{{Number(row.budget||0).toFixed(2)}}</template></el-table-column>
          <el-table-column label="状态" width="85" align="center"><template #default="{row}"><StatusDot :status="row.status" /></template></el-table-column>
          <el-table-column prop="createdAt" label="申请时间" width="155" />
          <el-table-column width="70"><template #default="{row}"><el-button link type="primary" size="small" @click.stop="viewDetail(row.id)">查看</el-button></template></el-table-column>
        </el-table>
        <el-pagination small layout="total,sizes,prev,pager,next" :total="pageTotal" v-model:current-page="pageNum" v-model:page-size="pageSize" @change="loadList" style="margin-top:12px;justify-content:flex-end" />
      </el-tab-pane>

      <el-tab-pane label="出差详情" name="detail" :disabled="!detailId">
        <div v-loading="loadingDetail" v-if="detailId">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="编号">{{ detail?.id }}</el-descriptions-item>
            <el-descriptions-item label="目的地">{{ detail?.destination }}</el-descriptions-item>
            <el-descriptions-item label="事由" :span="2">{{ detail?.reason }}</el-descriptions-item>
            <el-descriptions-item label="开始日期">{{ detail?.startDate }}</el-descriptions-item>
            <el-descriptions-item label="结束日期">{{ detail?.endDate }}</el-descriptions-item>
            <el-descriptions-item label="天数">{{ detail?.days }} 天</el-descriptions-item>
            <el-descriptions-item label="预算">¥{{ Number(detail?.budget||0).toFixed(2) }}</el-descriptions-item>
            <el-descriptions-item label="申请人">{{ detail?.applicantName }}</el-descriptions-item>
            <el-descriptions-item label="状态"><StatusDot :status="detail?.approval?.status || detail?.status" /></el-descriptions-item>
          </el-descriptions>
          <ApprovalSteps :approval="detail?.approval" :applicant-id="detail?.applicantId" @approved="loadDetail" @rejected="loadDetail" @withdrawn="goList" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { submitTravelRequest, getTravelRequests, getTravelDetail } from '@/api/business'
import { getAvailableTemplates } from '@/api/approval'
import { extractList, extractTotal } from '@/utils/format'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import ApprovalSteps from '@/components/ApprovalSteps.vue'
import StatusDot from '../leave/StatusDot.vue'

const route = useRoute()
const userStore = useUserStore()
const isAdmin = computed(() => userStore.user?.role === 'ADMIN')
const activeTab = ref('list'); const formRef=ref(null); const submitting=ref(false); const loadingList=ref(false); const loadingDetail=ref(false)
const form = reactive({ templateId: null, destination:'', reason:'', startDate:'', endDate:'', days:1, budget:null })
const rules = { templateId:[{required:true,message:'请选择审批模板'}], destination:[{required:true,message:'请输入目的地'}], reason:[{required:true}], startDate:[{required:true}], endDate:[{required:true}] }
const list=ref([]), filterStatus=ref(''), pageNum=ref(1), pageSize=ref(10), pageTotal=ref(0), detailId=ref(null), detail=ref(null)
const templates = ref([])

onMounted(async () => { try { templates.value = await getAvailableTemplates() } catch { /* ignore */ } })

watch([()=>form.startDate, ()=>form.endDate],([s,e])=>{if(s&&e){const d=(new Date(e)-new Date(s))/86400000;if(d>0)form.days=Math.round(d*2)/2}})
function onTabChange(t){if(t==='list'&&!list.value.length)loadList();if(t==='detail'&&detailId.value)loadDetail()}
async function handleSubmit(){formRef.value?.validate(async ok=>{if(!ok)return;submitting.value=true;try{const r=await submitTravelRequest(form);ElMessage.success('提交成功');viewDetail(r.id||r.requestId)}catch(e){ElMessage.error(e||'失败')}finally{submitting.value=false}})}
async function loadList(){loadingList.value=true;try{const p={page:pageNum.value-1,size:pageSize.value};if(filterStatus.value)p.status=filterStatus.value;const r=await getTravelRequests(p);list.value=extractList(r);pageTotal.value=extractTotal(r)}catch(e){ElMessage.error('失败')}finally{loadingList.value=false}}
function viewDetail(id){detailId.value=id;activeTab.value='detail';loadDetail()}
async function loadDetail(){loadingDetail.value=true;try{detail.value=await getTravelDetail(detailId.value)}catch(e){ElMessage.error('失败')}finally{loadingDetail.value=false}}
function goList(){activeTab.value='list';loadList()}
onMounted(()=>{if(route.query.id)viewDetail(route.query.id);else loadList()})
</script>

<style scoped>.module-page{ }.list-filter{margin-bottom:10px;display:flex;gap:8px;align-items:center}</style>
