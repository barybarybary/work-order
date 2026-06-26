<template>
  <div class="module-page">
    <el-tabs v-model="activeTab" type="border-card" @tab-change="onTabChange">
      <el-tab-pane label="新建用章" name="apply">
        <div class="apply-form" style="max-width: 720px">
          <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
            <el-form-item label="印章类型" prop="sealType">
              <el-select v-model="form.sealType" placeholder="请选择" style="width:100%">
                <el-option label="公章" value="COMPANY_SEAL" /><el-option label="合同专用章" value="CONTRACT_SEAL" />
                <el-option label="财务专用章" value="FINANCE_SEAL" /><el-option label="法人章" value="LEGAL_SEAL" />
                <el-option label="发票专用章" value="INVOICE_SEAL" /><el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
            <el-form-item label="用章用途" prop="purpose">
              <el-input v-model="form.purpose" type="textarea" :rows="3" placeholder="用章事由和文件名称..." maxlength="300" show-word-limit />
            </el-form-item>
            <el-form-item label="用章份数" prop="copies"><el-input-number v-model="form.copies" :min="1" :max="99" /></el-form-item>
            <el-form-item label="使用日期" prop="useDate">
              <el-date-picker v-model="form.useDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            </el-form-item>
            <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="可选" /></el-form-item>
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
          <el-table-column label="印章类型" width="115"><template #default="{row}"><el-tag size="small">{{sealMap[row.sealType]||row.sealType}}</el-tag></template></el-table-column>
          <el-table-column prop="purpose" label="用途" min-width="180" show-overflow-tooltip />
          <el-table-column prop="copies" label="份数" width="60" align="center" />
          <el-table-column label="状态" width="85" align="center"><template #default="{row}"><StatusDot :status="row.status" /></template></el-table-column>
          <el-table-column prop="useDate" label="使用日期" width="110" />
          <el-table-column prop="createdAt" label="申请时间" width="155" />
          <el-table-column width="70"><template #default="{row}"><el-button link type="primary" size="small" @click.stop="viewDetail(row.id)">查看</el-button></template></el-table-column>
        </el-table>
        <el-pagination small layout="total,sizes,prev,pager,next" :total="pageTotal" v-model:current-page="pageNum" v-model:page-size="pageSize" @change="loadList" style="margin-top:12px;justify-content:flex-end" />
      </el-tab-pane>

      <el-tab-pane label="用章详情" name="detail" :disabled="!detailId">
        <div v-loading="loadingDetail" v-if="detailId">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="编号">{{ detail?.id }}</el-descriptions-item>
            <el-descriptions-item label="印章类型"><el-tag size="small">{{sealMap[detail?.sealType]||detail?.sealType}}</el-tag></el-descriptions-item>
            <el-descriptions-item label="用途" :span="2">{{ detail?.purpose }}</el-descriptions-item>
            <el-descriptions-item label="份数">{{ detail?.copies }} 份</el-descriptions-item>
            <el-descriptions-item label="使用日期">{{ detail?.useDate }}</el-descriptions-item>
            <el-descriptions-item label="申请人">{{ detail?.applicantName }}</el-descriptions-item>
            <el-descriptions-item label="状态"><StatusDot :status="detail?.approval?.status || detail?.status" /></el-descriptions-item>
          </el-descriptions>
          <div v-if="detail?.remark" class="detail-section"><strong>备注</strong><p class="detail-text">{{ detail.remark }}</p></div>
          <ApprovalSteps :approval="detail?.approval" :applicant-id="detail?.applicantId" @approved="loadDetail" @rejected="loadDetail" @withdrawn="goList" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { submitSealRequest, getSealRequests, getSealDetail } from '@/api/business'
import { extractList, extractTotal } from '@/utils/format'
import { ElMessage } from 'element-plus'
import ApprovalSteps from '@/components/ApprovalSteps.vue'
import StatusDot from '../leave/StatusDot.vue'

const route = useRoute()
const activeTab = ref('list'); const formRef=ref(null); const submitting=ref(false); const loadingList=ref(false); const loadingDetail=ref(false)
const form = reactive({ sealType:'', purpose:'', copies:1, useDate:'', remark:'' })
const rules = { sealType:[{required:true}], purpose:[{required:true}], copies:[{required:true}], useDate:[{required:true}] }
const list=ref([]), filterStatus=ref(''), pageNum=ref(1), pageSize=ref(10), pageTotal=ref(0), detailId=ref(null), detail=ref(null)
const sealMap={ COMPANY_SEAL:'公章', CONTRACT_SEAL:'合同专用章', FINANCE_SEAL:'财务专用章', LEGAL_SEAL:'法人章', INVOICE_SEAL:'发票专用章', OTHER:'其他' }

function onTabChange(t){if(t==='list'&&!list.value.length)loadList();if(t==='detail'&&detailId.value)loadDetail()}
async function handleSubmit(){formRef.value?.validate(async ok=>{if(!ok)return;submitting.value=true;try{const r=await submitSealRequest(form);ElMessage.success('提交成功');viewDetail(r.id||r.requestId)}catch(e){ElMessage.error(e||'失败')}finally{submitting.value=false}})}
async function loadList(){loadingList.value=true;try{const p={page:pageNum.value-1,size:pageSize.value};if(filterStatus.value)p.status=filterStatus.value;const r=await getSealRequests(p);list.value=extractList(r);pageTotal.value=extractTotal(r)}catch(e){ElMessage.error('失败')}finally{loadingList.value=false}}
function viewDetail(id){detailId.value=id;activeTab.value='detail';loadDetail()}
async function loadDetail(){loadingDetail.value=true;try{detail.value=await getSealDetail(detailId.value)}catch(e){ElMessage.error('失败')}finally{loadingDetail.value=false}}
function goList(){activeTab.value='list';loadList()}
onMounted(()=>{if(route.query.id)viewDetail(route.query.id);else loadList()})
</script>

<style scoped>.module-page{ }.list-filter{margin-bottom:10px;display:flex;gap:8px;align-items:center}
.detail-section{margin-top:18px;padding:14px;background:#fafbfc;border-radius:8px}.detail-section strong{color:#303133;font-size:14px}.detail-text{margin:6px 0 0;line-height:1.7;color:#606266;white-space:pre-wrap}</style>
