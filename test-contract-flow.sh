#!/bin/bash
BASE="http://localhost:8081"
CT="Content-Type: application/json"

echo "=== 1. 各用户登录 ==="
# admin
ADMIN_TOKEN=$(curl -s -X POST $BASE/api/auth/login -H "$CT" -d '{"account":"admin","password":"admin123"}' | python -c "import sys,json; print(json.load(sys.stdin)['data']['token'])")
echo "admin token: ${ADMIN_TOKEN:0:20}..."

# 市场部员工
MKT_TOKEN=$(curl -s -X POST $BASE/api/auth/login -H "$CT" -d '{"account":"user_mkt","password":"admin123"}' | python -c "import sys,json; print(json.load(sys.stdin)['data']['token'])")
echo "user_mkt token: ${MKT_TOKEN:0:20}..."

# 财务部员工
FIN_TOKEN=$(curl -s -X POST $BASE/api/auth/login -H "$CT" -d '{"account":"user_fin","password":"admin123"}' | python -c "import sys,json; print(json.load(sys.stdin)['data']['token'])")
echo "user_fin token: ${FIN_TOKEN:0:20}..."

# 行政部员工
ADM_TOKEN=$(curl -s -X POST $BASE/api/auth/login -H "$CT" -d '{"account":"user_adm","password":"admin123"}' | python -c "import sys,json; print(json.load(sys.stdin)['data']['token'])")
echo "user_adm token: ${ADM_TOKEN:0:20}..."

echo ""
echo "=== 2. 提交合同 ==="
echo "--- 2a. 市场部：好合同 IT设备采购 85k ---"
curl -s -X POST $BASE/api/contract/requests -H "Authorization: Bearer $MKT_TOKEN" -H "$CT" -d '{"templateId":7,"contractTitle":"IT设备采购合同-Dell服务器","partyB":"戴尔（中国）有限公司","contractAmount":85000,"contractType":"PURCHASE","startDate":"2026-09-01","endDate":"2027-08-31","paymentTerms":"签约付30%，验收付60%，质保期满付10%","keyClauses":"质保3年/7×24响应/违约金0.05%/北京仲裁","remark":"10台PowerEdge R750"}'

echo ""
echo "--- 2b. 财务部：漏洞合同 ERP开发 350k（超10万触发总经理） ---"
FIN_RESP=$(curl -s -X POST $BASE/api/contract/requests -H "Authorization: Bearer $FIN_TOKEN" -H "$CT" -d '{"templateId":7,"contractTitle":"ERP系统定制开发合同","partyB":"用友网络科技股份有限公司","contractAmount":350000,"contractType":"SERVICE","startDate":"2026-10-01","endDate":"2027-09-30","paymentTerms":"签约后3日内一次性支付全款","keyClauses":"知识产权归乙方/数据安全赔偿上限为合同额10%/甲方不得解除合同/争议由乙方所在地法院管辖","remark":"包含财务人事采购模块"}')
echo "$FIN_RESP" | python -c "import sys,json; d=json.load(sys.stdin); print('ERP合同 ID:', d['data']['id'], '审批实例ID:', d['data']['approval']['id'])"

echo ""
echo "--- 2c. 行政部：NDA保密协议 0元 ---"
curl -s -X POST $BASE/api/contract/requests -H "Authorization: Bearer $ADM_TOKEN" -H "$CT" -d '{"templateId":7,"contractTitle":"NDA保密协议-华为供应商评估","partyB":"华为技术有限公司","contractAmount":0,"contractType":"NDA","keyClauses":"保密期限5年/违约赔偿不低于100万元/终止后继续有效","remark":"云计算产品线供应商评估"}'

echo ""
echo "=== 3. 管理员查全部合同 ==="
curl -s "$BASE/api/contract/requests/all?page=0&size=10" -H "Authorization: Bearer $ADMIN_TOKEN" | python -c "import sys,json; d=json.load(sys.stdin); [print(f'#{r[\"id\"]} {r[\"contractTitle\"]} ¥{r[\"contractAmount\"]} 状态:{r[\"approval\"][\"status\"]} 申请人:{r[\"applicantName\"]}') for r in d['data']['records']]"

echo ""
echo "=== 4. 管理员审批 ERP合同（部门负责人通过） ==="
# 查待审批，找到 ERP 合同的 record
PENDING=$(curl -s "$BASE/api/approval/pending?page=0&size=10" -H "Authorization: Bearer $ADMIN_TOKEN")
echo "待审批列表:"
echo "$PENDING" | python -c "import sys,json; d=json.load(sys.stdin); [print(f'recordId={r[\"pendingRecordId\"]} title={r[\"title\"]}') for r in d['data']['records']]"

# 取第一个待审批记录的 recordId
RECORD_ID=$(echo "$PENDING" | python -c "import sys,json; d=json.load(sys.stdin); print(d['data']['records'][0]['pendingRecordId'])")
echo ""
echo "通过 recordId=$RECORD_ID"
curl -s -X PUT "$BASE/api/approval/records/$RECORD_ID/approve" -H "Authorization: Bearer $ADMIN_TOKEN" -H "$CT" -d '{"comment":"ERP系统属于年度IT规划项目，同意。"}'

echo ""
echo "=== 5. AI 分析 ERP 合同 ==="
# 取 ERP 合同的审批实例 ID（从提交时返回的）
ERP_INSTANCE_ID=$(echo "$FIN_RESP" | python -c "import sys,json; print(json.load(sys.stdin)['data']['approval']['id'])")
curl -s -X POST "$BASE/api/ai/approval/insight" -H "Authorization: Bearer $ADMIN_TOKEN" -H "$CT" -d "{\"instanceId\":$ERP_INSTANCE_ID}" | python -m json.tool

echo ""
echo "=== 完成 ==="
echo "已创建3份合同："
echo "  1. IT设备采购 ¥85k - 好合同 - 待审批"
echo "  2. ERP开发 ¥350k - 漏洞合同 - 部门负责人已通过，待法务审批"
echo "  3. NDA保密协议 ¥0 - 标准合同 - 待审批"
echo "管理员登录后可在「合同管理」->「全部合同」查看，在「审批工作台」处理待批"
