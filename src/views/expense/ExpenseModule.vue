<template>
  <div class="module-page">
    <el-tabs v-model="activeTab" type="border-card" @tab-change="onTabChange">
      <!-- 申请 -->
      <el-tab-pane label="新建报销" name="apply">
        <div class="apply-form" style="max-width: 900px">
          <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
            <el-form-item label="报销类型" prop="expenseType">
              <el-select v-model="form.expenseType" placeholder="请选择" style="width:100%">
                <el-option label="差旅费" value="TRAVEL" /><el-option label="交通费" value="TRANSPORT" />
                <el-option label="餐饮费" value="MEAL" /><el-option label="办公用品" value="OFFICE" />
                <el-option label="业务招待" value="ENTERTAINMENT" /><el-option label="培训费用" value="TRAINING" /><el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
            <el-form-item label="报销金额" prop="amount">
              <el-input-number v-model="form.amount" :min="0" :precision="2" :step="100" controls-position="right" /> 元
            </el-form-item>
            <el-form-item label="发生日期" prop="expenseDate">
              <el-date-picker v-model="form.expenseDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            </el-form-item>
            <el-form-item label="费用说明" prop="description">
              <el-input v-model="form.description" type="textarea" :rows="4" maxlength="800" show-word-limit />
            </el-form-item>
            <el-form-item label="费用明细">
              <el-table :data="form.items" border size="small" empty-text="点击下方添加明细">
                <el-table-column prop="itemName" label="项目" width="140"><template #default="{row}"><el-input v-model="row.itemName" size="small" placeholder="如：机票"/></template></el-table-column>
                <el-table-column prop="itemAmount" label="金额" width="120"><template #default="{row}"><el-input-number v-model="row.itemAmount" :min="0" :precision="2" size="small" controls-position="right" style="width:100px"/></template></el-table-column>
                <el-table-column prop="remark" label="备注" min-width="120"><template #default="{row}"><el-input v-model="row.remark" size="small"/></template></el-table-column>
                <el-table-column width="55" align="center"><template #default="{$index}"><el-button link type="danger" size="small" @click="form.items.splice($index,1)" :disabled="form.items.length<=1"><i class="el-icon-delete"/></el-button></template></el-table-column>
              </el-table>
              <el-button type="primary" plain size="small" icon="el-icon-plus" style="margin-top:6px" @click="form.items.push({itemName:'',itemAmount:null,remark:''})">添加明细</el-button>
            </el-form-item>
            <el-form-item><el-button type="primary" @click="handleSubmit" :loading="submitting">提交报销</el-button></el-form-item>
          </el-form>
        </div>
      </el-tab-pane>

      <!-- 列表 -->
      <el-tab-pane label="我的记录" name="list">
        <div class="list-filter">
          <el-select v-model="filterStatus" clearable placeholder="状态" size="small" style="width:120px" @change="loadList">
            <el-option label="待审批" value="PENDING" /><el-option label="已通过" value="APPROVED" /><el-option label="已驳回" value="REJECTED" />
          </el-select>
        </div>
        <el-table :data="list" border size="small" v-loading="loadingList" @row-click="r=>viewDetail(r.id)">
          <el-table-column prop="id" label="ID" width="65" />
          <el-table-column label="类型" width="100"><template #default="{row}"><el-tag size="small">{{typeMap[row.expenseType]||row.expenseType}}</el-tag></template></el-table-column>
          <el-table-column prop="description" label="说明" min-width="150" show-overflow-tooltip />
          <el-table-column label="金额" width="105" align="right"><template #default="{row}"><b style="color:#f5222d">¥{{Number(row.amount).toFixed(2)}}</b></template></el-table-column>
          <el-table-column label="状态" width="85" align="center"><template #default="{row}"><StatusDot :status="row.status" /></template></el-table-column>
          <el-table-column prop="createdAt" label="申请时间" width="155" />
          <el-table-column width="70"><template #default="{row}"><el-button link type="primary" size="small" @click.stop="viewDetail(row.id)">查看</el-button></template></el-table-column>
        </el-table>
        <el-pagination small layout="total,sizes,prev,pager,next" :total="pageTotal" v-model:current-page="pageNum" v-model:page-size="pageSize" @change="loadList" style="margin-top:12px;justify-content:flex-end" />
      </el-tab-pane>

      <!-- 详情 -->
      <el-tab-pane label="报销详情" name="detail" :disabled="!detailId">
        <div v-loading="loadingDetail" v-if="detailId">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="编号">{{ detail?.id }}</el-descriptions-item>
            <el-descriptions-item label="类型"><el-tag size="small">{{typeMap[detail?.expenseType]||detail?.expenseType}}</el-tag></el-descriptions-item>
            <el-descriptions-item label="金额"><b style="color:#f5222d;font-size:16px">¥{{Number(detail?.amount).toFixed(2)}}</b></el-descriptions-item>
            <el-descriptions-item label="发生日期">{{ detail?.expenseDate }}</el-descriptions-item>
            <el-descriptions-item label="申请人">{{ detail?.applicantName }}</el-descriptions-item>
            <el-descriptions-item label="状态"><StatusDot :status="detail?.approval?.status || detail?.status" /></el-descriptions-item>
          </el-descriptions>
          <div class="detail-section"><strong>费用说明</strong><p class="detail-text">{{ detail?.description }}</p></div>
          <div v-if="detail?.items?.length" class="detail-section"><strong>费用明细</strong>
            <el-table :data="detail.items" border size="small" style="margin-top:8px" show-summary :summary-method="sumFn">
              <el-table-column prop="itemName" label="项目" /><el-table-column prop="itemAmount" label="金额" align="right"><template #default="{row}">¥{{Number(row.itemAmount).toFixed(2)}}</template></el-table-column><el-table-column prop="remark" label="备注" />
            </el-table>
          </div>
          <ApprovalSteps :approval="detail?.approval" :applicant-id="detail?.applicantId" @approved="loadDetail" @rejected="loadDetail" @withdrawn="goList" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { submitExpenseReport, getExpenseReports, getExpenseDetail } from '@/api/business'
import { extractList, extractTotal } from '@/utils/format'
import { ElMessage } from 'element-plus'
import ApprovalSteps from '@/components/ApprovalSteps.vue'
import StatusDot from '../leave/StatusDot.vue'

const route = useRoute()
const activeTab = ref('list')
const formRef = ref(null); const submitting = ref(false); const loadingList = ref(false); const loadingDetail = ref(false)
const form = reactive({ expenseType:'', amount:null, expenseDate:'', description:'', items:[{itemName:'',itemAmount:null,remark:''}] })
const rules = { expenseType:[{required:true}], amount:[{required:true}], expenseDate:[{required:true}], description:[{required:true}] }
const list=ref([]), filterStatus=ref(''), pageNum=ref(1), pageSize=ref(10), pageTotal=ref(0), detailId=ref(null), detail=ref(null)
const typeMap={ TRAVEL:'差旅费', TRANSPORT:'交通费', MEAL:'餐饮费', OFFICE:'办公用品', ENTERTAINMENT:'业务招待', TRAINING:'培训费用', OTHER:'其他' }

function sumFn(c){const s=[];c.forEach((col,i)=>{if(i===0)s[i]='合计';else if(col.property==='itemAmount')s[i]='¥'+c.data.reduce((n,r)=>n+(Number(r.itemAmount)||0),0).toFixed(2);else s[i]=""});return s}
function onTabChange(t){if(t==='list'&&!list.value.length)loadList();if(t==='detail'&&detailId.value)loadDetail()}
async function handleSubmit(){formRef.value?.validate(async ok=>{if(!ok)return;submitting.value=true;try{const r=await submitExpenseReport(form);ElMessage.success('提交成功');viewDetail(r.id||r.reportId)}catch(e){ElMessage.error(e||'失败')}finally{submitting.value=false}})}
async function loadList(){loadingList.value=true;try{const p={page:pageNum.value-1,size:pageSize.value};if(filterStatus.value)p.status=filterStatus.value;const r=await getExpenseReports(p);list.value=extractList(r);pageTotal.value=extractTotal(r)}catch(e){ElMessage.error('失败')}finally{loadingList.value=false}}
function viewDetail(id){detailId.value=id;activeTab.value='detail';loadDetail()}
async function loadDetail(){loadingDetail.value=true;try{detail.value=await getExpenseDetail(detailId.value)}catch(e){ElMessage.error('失败')}finally{loadingDetail.value=false}}
function goList(){activeTab.value='list';loadList()}
onMounted(()=>{if(route.query.id)viewDetail(route.query.id);else loadList()})
</script>

<style scoped>
.module-page{max-width:1150px}.list-filter{margin-bottom:10px;display:flex;gap:8px;align-items:center}
.detail-section{margin-top:18px;padding:14px;background:#fafbfc;border-radius:8px}.detail-section strong{color:#303133;font-size:14px}
.detail-text{margin:6px 0 0;line-height:1.7;color:#606266;white-space:pre-wrap}
</style>
