<template>
  <div class="module-page">
    <el-tabs v-model="activeTab" type="border-card" @tab-change="onTabChange">
      <el-tab-pane label="新建采购" name="apply">
        <div class="apply-form" style="max-width: 920px">
          <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
            <el-form-item label="审批模板" prop="templateId">
              <el-select v-model="form.templateId" placeholder="请选择审批模板" style="width:100%">
                <el-option v-for="t in templates" :key="t.id" :label="t.name" :value="t.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="采购类型" prop="category">
              <el-select v-model="form.category" placeholder="请选择" style="width:100%">
                <el-option label="办公设备" value="EQUIPMENT" /><el-option label="办公用品" value="OFFICE" />
                <el-option label="软件/服务" value="SOFTWARE" /><el-option label="固定资产" value="FIXED_ASSET" /><el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
            <el-form-item label="采购说明" prop="description"><el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit /></el-form-item>
            <el-form-item label="总金额"><span class="total-display">¥{{ totalAmount.toFixed(2) }}</span></el-form-item>
            <el-form-item label="采购明细">
              <el-table :data="form.items" border size="small" empty-text="点击下方添加明细行">
                <el-table-column prop="itemName" label="品名" width="130"><template #default="{row}"><el-input v-model="row.itemName" size="small"/></template></el-table-column>
                <el-table-column prop="specification" label="规格" width="120"><template #default="{row}"><el-input v-model="row.specification" size="small"/></template></el-table-column>
                <el-table-column prop="quantity" label="数量" width="75"><template #default="{row}"><el-input-number v-model="row.quantity" :min="1" size="small" controls-position="right" style="width:65px"/></template></el-table-column>
                <el-table-column prop="unitPrice" label="单价(元)" width="100"><template #default="{row}"><el-input-number v-model="row.unitPrice" :min="0" :precision="2" size="small" controls-position="right" style="width:85px"/></template></el-table-column>
                <el-table-column label="小计" width="85" align="right"><template #default="{row}">¥{{((Number(row.quantity)||0)*(Number(row.unitPrice)||0)).toFixed(2)}}</template></el-table-column>
                <el-table-column width="55" align="center"><template #default="{$index}"><el-button link type="danger" size="small" @click="form.items.splice($index,1)" :disabled="form.items.length<=1"><i class="el-icon-delete"/></el-button></template></el-table-column>
              </el-table>
              <el-button type="primary" plain size="small" icon="el-icon-plus" style="margin-top:6px" @click="form.items.push({itemName:'',specification:'',quantity:1,unitPrice:null})">添加明细</el-button>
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
          <el-table-column prop="category" label="类型" width="100"><template #default="{row}"><el-tag size="small">{{typeMap[row.category]||row.category}}</el-tag></template></el-table-column>
          <el-table-column prop="description" label="说明" min-width="160" show-overflow-tooltip />
          <el-table-column label="总金额" width="100" align="right"><template #default="{row}">¥{{Number(row.totalAmount||0).toFixed(2)}}</template></el-table-column>
          <el-table-column label="状态" width="85" align="center"><template #default="{row}"><StatusDot :status="row.status" /></template></el-table-column>
          <el-table-column prop="createdAt" label="申请时间" width="155" />
          <el-table-column width="70"><template #default="{row}"><el-button link type="primary" size="small" @click.stop="viewDetail(row.id)">查看</el-button></template></el-table-column>
        </el-table>
        <el-pagination small layout="total,sizes,prev,pager,next" :total="pageTotal" v-model:current-page="pageNum" v-model:page-size="pageSize" @change="loadList" style="margin-top:12px;justify-content:flex-end" />
      </el-tab-pane>

      <el-tab-pane label="采购详情" name="detail" :disabled="!detailId">
        <div v-loading="loadingDetail" v-if="detailId">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="编号">{{ detail?.id }}</el-descriptions-item>
            <el-descriptions-item label="类型"><el-tag size="small">{{typeMap[detail?.category]||detail?.category}}</el-tag></el-descriptions-item>
            <el-descriptions-item label="总金额">¥{{ Number(detail?.totalAmount||0).toFixed(2) }}</el-descriptions-item>
            <el-descriptions-item label="申请人">{{ detail?.applicantName }}</el-descriptions-item>
            <el-descriptions-item label="状态"><StatusDot :status="detail?.approval?.status || detail?.status" /></el-descriptions-item>
          </el-descriptions>
          <div class="detail-section"><strong>采购说明</strong><p class="detail-text">{{ detail?.description }}</p></div>
          <div v-if="detail?.items?.length" class="detail-section"><strong>采购明细</strong>
            <el-table :data="detail.items" border size="small" style="margin-top:8px" show-summary :summary-method="sumFn">
              <el-table-column prop="itemName" label="品名" /><el-table-column prop="specification" label="规格" />
              <el-table-column prop="quantity" label="数量" align="center" />
              <el-table-column prop="unitPrice" label="单价" align="right"><template #default="{row}">¥{{Number(row.unitPrice||0).toFixed(2)}}</template></el-table-column>
              <el-table-column label="小计" align="right"><template #default="{row}">¥{{((Number(row.quantity||0))*(Number(row.unitPrice||0))).toFixed(2)}}</template></el-table-column>
            </el-table>
          </div>
          <ApprovalSteps :approval="detail?.approval" :applicant-id="detail?.applicantId" @approved="loadDetail" @rejected="loadDetail" @withdrawn="goList" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { submitPurchaseRequest, getPurchaseRequests, getPurchaseDetail } from '@/api/business'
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
const form = reactive({ templateId: null, category:'', description:'', items:[{itemName:'',specification:'',quantity:1,unitPrice:null}] })
const rules = { templateId:[{required:true,message:'请选择审批模板'}], category:[{required:true}], description:[{required:true}] }
const list=ref([]), filterStatus=ref(''), pageNum=ref(1), pageSize=ref(10), pageTotal=ref(0), detailId=ref(null), detail=ref(null)
const templates = ref([])
const typeMap={ EQUIPMENT:'办公设备', OFFICE:'办公用品', SOFTWARE:'软件/服务', FIXED_ASSET:'固定资产', OTHER:'其他' }

const totalAmount = computed(() => form.items.reduce((n, r) => n + (Number(r.quantity)||0) * (Number(r.unitPrice)||0), 0))

onMounted(async () => { try { templates.value = await getAvailableTemplates() } catch { /* ignore */ } })

function sumFn(c){const s=[];c.forEach((col,i)=>{if(i===0)s[i]='合计';else if(col.property==='unitPrice')s[i]='¥'+data.reduce((n,r)=>n+(Number(r.quantity||0)*Number(r.unitPrice||0)),0).toFixed(2);else if(col.property==='quantity')s[i]=data.reduce((n,r)=>n+(Number(r.quantity)||0),0);else s[i]=""});return s}
function onTabChange(t){if(t==='list'&&!list.value.length)loadList();if(t==='detail'&&detailId.value)loadDetail()}
async function handleSubmit(){formRef.value?.validate(async ok=>{if(!ok)return;submitting.value=true;try{const p={templateId:form.templateId,category:form.category,totalAmount:totalAmount.value,description:form.description,items:form.items};const r=await submitPurchaseRequest(p);ElMessage.success('提交成功');viewDetail(r.id||r.requestId)}catch(e){ElMessage.error(e||'失败')}finally{submitting.value=false}})}
async function loadList(){loadingList.value=true;try{const p={page:pageNum.value-1,size:pageSize.value};if(filterStatus.value)p.status=filterStatus.value;const r=await getPurchaseRequests(p);list.value=extractList(r);pageTotal.value=extractTotal(r)}catch(e){ElMessage.error('失败')}finally{loadingList.value=false}}
function viewDetail(id){detailId.value=id;activeTab.value='detail';loadDetail()}
async function loadDetail(){loadingDetail.value=true;try{detail.value=await getPurchaseDetail(detailId.value)}catch(e){ElMessage.error('失败')}finally{loadingDetail.value=false}}
function goList(){activeTab.value='list';loadList()}
onMounted(()=>{if(route.query.id)viewDetail(route.query.id);else loadList()})
</script>

<style scoped>.module-page{ }.list-filter{margin-bottom:10px;display:flex;gap:8px;align-items:center}.total-display{font-size:18px;font-weight:700;color:#f5222d}
.detail-section{margin-top:18px;padding:14px;background:#fafbfc;border-radius:8px}.detail-section strong{color:#303133;font-size:14px}.detail-text{margin:6px 0 0;line-height:1.7;color:#606266;white-space:pre-wrap}</style>
