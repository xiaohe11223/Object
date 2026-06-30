<template>
  <el-card>
    <template #header>
      <div class="header-content">
        <span style="font-size: 22px; font-weight: bold;">维修订单</span>
        <div class="header-buttons">
          <el-button v-if="userStore && userStore.role && ['OWNER', 'RECEPTION'].includes(userStore.role)" type="primary" size="large" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新建订单
          </el-button>
          <el-button v-if="userStore && userStore.role && ['OWNER', 'FINANCE'].includes(userStore.role)" type="success" size="large" @click="handleExport">
            <el-icon><Download /></el-icon>
            导出Excel
          </el-button>
        </div>
      </div>
    </template>

    <div class="search-bar">
      <el-input v-model="keyword" placeholder="搜索客户或车牌号" clearable @clear="loadData" style="width: 250px">
        <template #append>
          <el-button icon="Search" @click="loadData" />
        </template>
      </el-input>
      <el-select v-model="status" placeholder="订单状态" clearable style="width: 120px; margin-left: 10px">
        <el-option label="待处理" value="PENDING" />
        <el-option label="进行中" value="IN_PROGRESS" />
        <el-option label="已完成" value="COMPLETED" />
        <el-option label="已取消" value="CANCELLED" />
      </el-select>

      <!-- 技师筛选 -->
      <el-select v-model="technicianFilter" placeholder="技师" clearable style="width: 120px; margin-left: 10px">
        <el-option v-for="option in technicianFilterOptions" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>

      <!-- 时间筛选 -->
      <el-select v-model="timeFilterType" placeholder="时间维度" clearable style="width: 120px; margin-left: 10px">
        <el-option label="创建时间" value="created_at" />
        <el-option label="完成时间" value="completed_at" />
      </el-select>

      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        :shortcuts="dateShortcuts"
        style="width: 300px; margin-left: 10px"
        @change="handleDateRangeChange"
      />
    </div>

    <el-table :data="tableData" border stripe style="font-size: 16px;">
      <el-table-column prop="id" label="订单号" width="80" align="center"/>
      <el-table-column prop="customerName" label="客户" width="120" align="center"/>
      <el-table-column prop="plateNumber" label="车牌" width="200" align="center"/>
      <el-table-column prop="technicianName" label="技师" width="140" align="center"/>
      <el-table-column prop="totalAmount" label="金额" width="140" align="center">
        <template #default="{ row }">
          ¥{{ row.totalAmount }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="140" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)" size="large">{{ getStatusName(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建日期" width="150" align="center">
        <template #default="{ row }">
          {{ formatDateOnly(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column prop="operations" label="操作" min-width="400" align="left">
        <template #default="{ row }">
          <el-button type="primary" size="large" style="font-size: 20px; margin-right: 8px;" @click="handleDetail(row)">详情</el-button>
          <el-button
            v-if="userStore && ['OWNER', 'TECH'].includes(userStore.role) && (row.status === 'PENDING' || row.status === 'IN_PROGRESS')"
            type="success"
            size="large"
            style="font-size: 20px; margin-right: 8px;"
            @click="handleUpdateStatus(row, 'IN_PROGRESS')"
          >
            开始维修
          </el-button>
          <el-button
            v-if="userStore && ['OWNER', 'TECH'].includes(userStore.role) && row.status === 'IN_PROGRESS'"
            type="warning"
            size="large"
            style="font-size: 20px; margin-right: 8px;"
            @click="handleUpdateStatus(row, 'COMPLETED')"
          >
            完成订单
          </el-button>
          <el-button
            v-if="['OWNER', 'RECEPTION'].includes(userStore.role) && row.status !== 'COMPLETED' && row.status !== 'CANCELLED'"
            type="danger"
            size="large"
            style="font-size: 20px;"
            @click="handleUpdateStatus(row, 'CANCELLED')"
          >
            取消订单
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="currentPage"
      v-model:page-size="pageSize"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="loadData"
      @current-change="loadData"
      style="margin-top: 20px; justify-content: center"
    />
  </el-card>

  <el-dialog v-model="createDialogVisible" title="新建订单" class="uniform-dialog" width="800px"> 
    <el-form :model="formData" :rules="rules" ref="formRef" label-width="100px">
      <el-form-item label="客户" prop="customerId">
        <el-select v-model="formData.customerId" placeholder="请选择客户" filterable>
          <el-option
            v-for="customer in customers"
            :key="customer.id"
            :label="customer.name"
            :value="customer.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="技师" prop="technicianId">
        <el-select v-model="formData.technicianId" placeholder="请选择技师" required>
          <el-option
            v-for="tech in technicianSelectOptions"
            :key="tech.value"
            :label="tech.label"
            :value="tech.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="车辆" prop="vehicleId">
        <el-select v-model="formData.vehicleId" placeholder="请选择车辆" filterable>
          <el-option
            v-for="vehicle in filteredVehicles"
            :key="vehicle.id"
            :label="vehicle.plateNumber + ' - ' + vehicle.brand"
            :value="vehicle.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input v-model="formData.remark" type="textarea" />
      </el-form-item>

      <div class="uniform-dialog">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px;">
          <span style="color: #606266; font-size: 18px;">服务项目</span>
          <el-button type="primary" size="normal" @click="addServiceItem" :disabled="formData.services.length >= 10">
            <el-icon><Plus /></el-icon>
            添加服务
          </el-button>
        </div>
        <table class="custom-services-table" border="1" style="width: 100%; margin-top: 10px; border-collapse: collapse;">
          <thead>
            <tr>
              <th style="width: 200px; padding: 8px; text-align: left; background-color: #f5f7fa;">服务名称</th>
              <th style="width: 150px; padding: 8px; text-align: left; background-color: #f5f7fa;">价格</th>
              <th style="width: 80px; padding: 8px; text-align: center; background-color: #f5f7fa;">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(service, index) in formData.services" :key="index" style="background-color: #fff;">
              <td style="padding: 8px;">
                <el-input v-model="service.serviceName" placeholder="服务名称" @input="updateServiceItem(index, 'serviceName', $event.target.value)" />
              </td>
              <td style="padding: 8px;">
                <el-input-number v-model="service.price" :min="0" :precision="2" @update:modelValue="updateServiceItem(index, 'price', $event)" />
              </td>
              <td style="padding: 8px; text-align: center;">
                <el-button type="danger" size="normal" @click.stop="removeServiceItem(index)">删除</el-button>
              </td>
            </tr>
            <tr v-if="formData.services.length === 0" style="color: #c0c4cc; text-align: center;">
              <td colspan="3" style="padding: 20px;">点击上方"添加服务"按钮开始添加</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div style="height: 20px;"></div>

      <div class="parts-add-area">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px;">
          <span style="color: #606266; font-size: 18px;">配件</span>
          <el-button type="primary" size="normal" @click="addPartItem" :disabled="formData.parts.length >= 10">
            <el-icon><Plus /></el-icon>
            添加配件
          </el-button>
        </div>
        <table class="custom-parts-table" border="1" style="width: 100%; margin-top: 10px; border-collapse: collapse;">
          <thead>
            <tr>
              <th style="width: 200px; padding: 8px; text-align: left; background-color: #f5f7fa;">配件</th>
              <th style="width: 150px; padding: 8px; text-align: left; background-color: #f5f7fa;">数量</th>
              <th style="width: 80px; padding: 8px; text-align: center; background-color: #f5f7fa;">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(part, index) in formData.parts" :key="index" style="background-color: #fff;">
              <td style="padding: 8px;">
                <el-select v-model="part.partId" placeholder="请选择配件" filterable>
                  <el-option v-for="item in parts" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </td>
              <td style="padding: 8px;">
                <el-input-number v-model="part.quantity" :min="1" />
              </td>
              <td style="padding: 8px; text-align: center;">
                <el-button type="danger" size="normal" @click.stop="removePartItem(index)">删除</el-button>
              </td>
            </tr>
            <tr v-if="formData.parts.length === 0" style="color: #c0c4cc; text-align: center;">
              <td colspan="3" style="padding: 20px;">点击上方"添加配件"按钮开始添加</td>
            </tr>
          </tbody>
        </table>
      </div>
    </el-form>
    <template #footer>
      <el-button @click="createDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="detailDialogVisible" title="订单详情" class="uniform-dialog" width="800px">
    <el-descriptions :column="2" border>
      <el-descriptions-item label="订单号">{{ orderDetail.id }}</el-descriptions-item>
      <el-descriptions-item label="客户">{{ orderDetail.customerName }}</el-descriptions-item>
      <el-descriptions-item label="车牌">{{ orderDetail.plateNumber }}</el-descriptions-item>
      <el-descriptions-item label="技师">{{ orderDetail.technicianName }}</el-descriptions-item>
      <el-descriptions-item label="总金额">¥{{ orderDetail.totalAmount }}</el-descriptions-item>
      <el-descriptions-item label="状态">
        <el-tag :type="getStatusType(orderDetail.status)">
          {{ getStatusName(orderDetail.status) }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="创建日期">
        {{ formatDateOnly(orderDetail.createdAt) }}
      </el-descriptions-item>
      <el-descriptions-item label="完成日期">
        {{ formatDateOnly(orderDetail.completedAt) }}
      </el-descriptions-item>
      <el-descriptions-item label="备注" :span="2">
        <!-- 非编辑状态 -->
        <div v-if="!isEditingRemark" style="display: flex; align-items: center;">
          <span>{{ orderDetail.remark || '暂无备注' }}</span>
          <el-button
            v-if="canEditRemark"
            type="text"
            size="large"
            icon="Edit"
            @click="startEditRemark"
            style="margin-left: 8px;"
          >
            编辑
          </el-button>
        </div>

        <!-- 编辑状态 -->
        <div v-else style="display: flex; align-items: center;">
          <el-input
            ref="remarkTextarea"
            v-model="editedRemark"
            type="textarea"
            :rows="2"
            placeholder="请输入备注内容"
            size="normal"
          />
          <div style="margin-left: 8px; white-space: nowrap;" >
            <el-button
              type="primary"
              size="normal"
              @click="saveRemark"
              :loading="savingRemark"
              style="margin-right: 4px;"
            >
              保存
            </el-button>
            <el-button
              type="text"
              size="normal"
              @click="cancelEditRemark"
            >
              取消
            </el-button>
          </div>
        </div>
      </el-descriptions-item>
    </el-descriptions>

    <el-divider>服务项目</el-divider>
    <el-table :data="orderDetail.services" border style="margin-bottom: 30px;">
      <el-table-column prop="serviceName" label="服务名称" />
      <el-table-column prop="price" label="价格">
        <template #default="{ row }">
          ¥{{ row.price }}
        </template>
      </el-table-column>
    </el-table>

    <el-divider>配件</el-divider>
    <el-table :data="orderDetail.parts" border>
      <el-table-column prop="partName" label="配件名称" />
      <el-table-column prop="specification" label="规格" />
      <el-table-column prop="quantity" label="数量" />
      <el-table-column prop="price" label="单价">
        <template #default="{ row }">
          ¥{{ row.price }}
        </template>
      </el-table-column>
      <el-table-column prop="totalPrice" label="小计">
        <template #default="{ row }">
          ¥{{ row.totalPrice }}
        </template>
      </el-table-column>
    </el-table>

    <template #footer>
      <el-button @click="detailDialogVisible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'//接收参数，显示该技师下的所有订单
import { onMounted } from 'vue'//页面加载的时候执行
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getOrderPage, createOrder, updateOrderStatus, getOrderById, updateOrderRemark } from '@/api/order'
import { getCustomerPage } from '@/api/customer'
import { getVehiclePage } from '@/api/vehicle'
import { getPartPage } from '@/api/part'
import request from '@/utils/request'

const userStore = useUserStore()
const route = useRoute() //获取路由参数的工具

onMounted(async () => {

  await loadTechnicians()//确保技师列表加载完成

  const technicianId = route.query.technicianId
  const technicianName = route.query.technicianName
  const customerId = route.query.customerId
  const customerName = route.query.customerName
  const vehicleId = route.query.vehicleId
  const plateNumber = route.query.plateNumber

  // 如果传了技师ID（说明是从员工页面跳转过来的）
  if (technicianId) {
    // 自动设置筛选条件
    technicianFilter.value = Number(technicianId)
    // 弹出提示
    ElMessage.info(`正在查看技师：${technicianName} 的订单`)
  }

  // 如果传了客户ID（说明是从客户页面跳转过来的）
  if (customerId) {
    // 设置关键词为客户姓名，以便后端进行模糊搜索
    keyword.value = customerName || ''
  }

  // 如果传了车辆ID（说明是从车辆页面跳转过来的）
  if (vehicleId) {
    // 设置关键词为车牌号，以便后端进行精确搜索
    keyword.value = plateNumber || ''
  }

  loadData()//最后加载数据
})

const keyword = ref('')
const status = ref('')
const customerFilter = ref('')  // 新增客户筛选器
const vehicleFilter = ref('')   // 新增车辆筛选器
const technicianFilter = ref('')
const technicianFilterOptions = ref([  // 用于主页面的筛选框（含"全部"）
  { label: '全部', value: '' }
])
const technicianSelectOptions = ref([])  // 用于新建订单弹窗（不含"全部"）

const timeFilterType = ref('')
const dateRange = ref([])
const tableData = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const createDialogVisible = ref(false)
const detailDialogVisible = ref(false)
const formData = ref({
  technicianId: null,
  services: [],
  parts: []
})
const orderDetail = ref({})
const submitting = ref(false)
const formRef = ref()
// Edit remarks functionality
const isEditingRemark = ref(false)
const originalRemark = ref('')
const editedRemark = ref('')
const remarkTextarea = ref()
const savingRemark = ref(false)

const customers = ref([])
const vehicles = ref([])
const parts = ref([])

const rules = {
  customerId: [{ required: true, message: '请选择客户', trigger: 'change' }],
  vehicleId: [{ required: true, message: '请选择车辆', trigger: 'change' }],
  technicianId: [{ required: true, message: '请选择技师', trigger: 'change' }]
}

const filteredVehicles = computed(() => {
  if (!formData.value.customerId) {
    return vehicles.value
  }
  return vehicles.value.filter(v => v.customerId === formData.value.customerId)
})

watch(() => formData.value.customerId, (newCustomerId) => {
  if (newCustomerId && !filteredVehicles.value.some(v => v.id === formData.value.vehicleId)) {
    formData.value.vehicleId = null
  }
})

const dateShortcuts = [
  {
    text: '今天',
    value: () => {
      const today = new Date()
      const start = new Date(today)
      start.setHours(0, 0, 0, 0)
      const end = new Date(today)
      end.setHours(23, 59, 59, 999)
      return [start, end]
    }
  },
  {
    text: '昨天',
    value: () => {
      const yesterday = new Date()
      yesterday.setDate(yesterday.getDate() - 1)
      const start = new Date(yesterday)
      start.setHours(0, 0, 0, 0)
      const end = new Date(yesterday)
      end.setHours(23, 59, 59, 999)
      return [start, end]
    }
  },
  {
    text: '最近7天',
    value: () => {
      const today = new Date()
      const start = new Date(today)
      start.setDate(start.getDate() - 6)
      start.setHours(0, 0, 0, 0)
      const end = new Date(today)
      end.setHours(23, 59, 59, 999)
      return [start, end]
    }
  },
  {
    text: '最近30天',
    value: () => {
      const today = new Date()
      const start = new Date(today)
      start.setDate(start.getDate() - 29)
      start.setHours(0, 0, 0, 0)
      const end = new Date(today)
      end.setHours(23, 59, 59, 999)
      return [start, end]
    }
  }
]

const getStatusName = (status) => {
  const map = {
    'PENDING': '待处理',
    'IN_PROGRESS': '进行中',
    'COMPLETED': '已完成',
    'CANCELLED': '已取消'
  }
  return map[status] || status
}

const handleDateRangeChange = () => {
  loadData()
}

const formatDateOnly = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const getStatusType = (status) => {
  const map = {
    'PENDING': 'info',
    'IN_PROGRESS': 'warning',
    'COMPLETED': 'success',
    'CANCELLED': 'danger'
  }
  return map[status] || 'info'
}

// Edit remark permissions
const canEditRemark = computed(() => {
  if (!userStore || !userStore.role) return false
  return ['OWNER', 'RECEPTION', 'TECH'].includes(userStore.role)
})

const loadData = async () => {
  try {
    // 确保 technicianFilter 是正确的类型
    let techIdParam = null
    if (technicianFilter.value) {
      // 如果是字符串，转换为数字；如果是数字，直接使用
      techIdParam = typeof technicianFilter.value === 'string' 
        ? parseInt(technicianFilter.value, 10) 
        : technicianFilter.value
    }

    const params = {
      current: currentPage.value,
      size: pageSize.value,
      status: status.value,
      technicianId: techIdParam,
      customerKeyword: keyword.value,
      plateKeyword: keyword.value
    }

    // 如果传入了车辆ID参数，则自动筛选该车辆的订单
    const vehicleIdParam = route.query.vehicleId
    if (vehicleIdParam) {
      vehicleFilter.value = vehicleIdParam
      // 设置关键词为车牌号，以便后端进行精确搜索
      const plateNum = route.query.plateNumber
      if (plateNum) {
        keyword.value = plateNum
      }
    } else {
      // 如果没有车辆ID参数，清空车辆筛选器
      vehicleFilter.value = ''
    }

    // 如果传入了客户ID参数，则自动筛选该客户的订单
    const customerId = route.query.customerId
    if (customerId) {
      customerFilter.value = customerId
      // 设置关键词为客户姓名，以便后端进行模糊搜索
      const customerName = route.query.customerName
      if (customerName) {
        keyword.value = customerName
      }
    } else {
      // 如果没有客户ID参数，清空客户筛选器
      customerFilter.value = ''
    }

    // 添加时间筛选参数
    if (timeFilterType.value && dateRange.value) {
      if (dateRange.value.length === 2) {
        // 完整日期范围
        const [startDate, endDate] = dateRange.value
        params.timeFilterType = timeFilterType.value
        params.startDate = startDate.getFullYear() + '-' +
                          String(startDate.getMonth() + 1).padStart(2, '0') + '-' +
                          String(startDate.getDate()).padStart(2, '0') + ' 00:00:00'
        params.endDate = endDate.getFullYear() + '-' +
                        String(endDate.getMonth() + 1).padStart(2, '0') + '-' +
                        String(endDate.getDate()).padStart(2, '0') + ' 23:59:59'
      } else if (dateRange.value.length === 1) {
        // 单个日期 - Element Plus daterange的常见情况
        const singleDate = dateRange.value[0]
        params.timeFilterType = timeFilterType.value
        params.startDate = singleDate.getFullYear() + '-' +
                          String(singleDate.getMonth() + 1).padStart(2, '0') + '-' +
                          String(singleDate.getDate()).padStart(2, '0') + ' 00:00:00'
        params.endDate = singleDate.getFullYear() + '-' +
                        String(singleDate.getMonth() + 1).padStart(2, '0') + '-' +
                        String(singleDate.getDate()).padStart(2, '0') + ' 23:59:59'
      }
    }

    const res = await getOrderPage(params)
    tableData.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    console.error(error)
  }
}

const handleExport = async () => {
  try {
    const params = new URLSearchParams()
    if (status.value) params.append('status', status.value)
    if (keyword.value) {
      params.append('customerKeyword', keyword.value)
      params.append('plateKeyword', keyword.value)
    }
    if (technicianFilter.value) {
      params.append('technicianId', technicianFilter.value)
    }
    if (timeFilterType.value && dateRange.value) {
      if (dateRange.value.length === 2) {
        const [startDate, endDate] = dateRange.value
        params.append('timeFilterType', timeFilterType.value)
        params.append('startDate', startDate.getFullYear() + '-' +
                      String(startDate.getMonth() + 1).padStart(2, '0') + '-' +
                      String(startDate.getDate()).padStart(2, '0') + ' 00:00:00')
        params.append('endDate', endDate.getFullYear() + '-' +
                        String(endDate.getMonth() + 1).padStart(2, '0') + '-' +
                        String(endDate.getDate()).padStart(2, '0') + ' 23:59:59')
      } else if (dateRange.value.length === 1) {
        const singleDate = dateRange.value[0]
        params.append('timeFilterType', timeFilterType.value)
        params.append('startDate', singleDate.getFullYear() + '-' +
                      String(singleDate.getMonth() + 1).padStart(2, '0') + '-' +
                      String(singleDate.getDate()).padStart(2, '0') + ' 00:00:00')
        params.append('endDate', singleDate.getFullYear() + '-' +
                        String(singleDate.getMonth() + 1).padStart(2, '0') + '-' +
                        String(singleDate.getDate()).padStart(2, '0') + ' 23:59:59')
      }
    }

    const response = await fetch(`/api/orders/export?${params.toString()}`, {
      method: 'GET',
      headers: {
        'Authorization': `Bearer ${userStore.token}`,
        'Accept': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
      },
      credentials: 'include'
    })

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`)
    }

    const blob = await response.blob()
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `维修订单记录_${new Date().toISOString().slice(0,10)}.xlsx`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success('Excel导出成功')
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败: ' + error.message)
  }
}

const loadCustomers = async () => {
  try {
    const res = await getCustomerPage({ current: 1, size: 1000, storeId: userStore.storeId })
    customers.value = res.data.records
  } catch (error) {
    console.error(error)
  }
}

const loadVehicles = async () => {
  try {
    const res = await getVehiclePage({ current: 1, size: 1000 })
    vehicles.value = res.data.records
  } catch (error) {
    console.error(error)
  }
}

const loadParts = async () => {
  try {
    const res = await getPartPage({ current: 1, size: 1000, storeId: userStore.storeId })
    parts.value = res.data.records
  } catch (error) {
    console.error(error)
  }
}
// loadTechnicians
const loadTechnicians = async () => {
  try {
    console.log('加载技师列表，storeId:', userStore.storeId)

    const res = await request({
      url: '/accounts/page',
      method: 'get',
      params: { current: 1, size: 1000, storeId: userStore.storeId }
    })

    if (!res || !res.data || !Array.isArray(res.data.records)) {
      console.error('API响应格式不正确:', res)
      technicianFilterOptions.value = [{ label: '全部', value: '' }]
      technicianSelectOptions.value = []
      return
    }

    const allAccounts = res.data.records

    const technicians = allAccounts
      .filter(account => account && (account.role === 'TECH' || account.role === 'OWNER'))
      .map(account => ({
        id: account.id,
        name: account.name || account.username || account.realName || account.nickname || account.role,
        role: account.role
      }))

    // 生成技师选项（不含"全部"）
    const techOptions = technicians.map(tech => {
      const displayName = tech.name && tech.name.trim() ? tech.name : (tech.username || tech.role);
      return {
        label: `${displayName}`,
        value: tech.id
      }
    })

    // 设置两个不同的数据源
    technicianFilterOptions.value = [
      { label: '全部', value: '' },
      ...techOptions
    ]
    technicianSelectOptions.value = techOptions

    console.log('筛选器选项（含全部）:', technicianFilterOptions.value)
    console.log('选择器选项（不含全部）:', technicianSelectOptions.value)

  } catch (error) {
    console.error('加载技师失败:', error)
    technicianFilterOptions.value = [{ label: '全部', value: '' }]
    technicianSelectOptions.value = []
  }
}

// loadTechnicians

const handleAdd = () => {
  formData.value = {
    technicianId: null,
    customerId: null,
    vehicleId: null,
    remark: '',
    services: [],
    parts: []
  }
  addServiceItem()
  addPartItem()
  createDialogVisible.value = true
}

const addServiceItem = () => {
  if (formData.value.services.length >= 10) {
    ElMessage.warning('最多只能添加10个服务')
    return
  }
  const newService = {
    serviceName: '',
    price: 0,
    technicianId: null
  }
  formData.value.services.push(newService)
}

const addPartItem = () => {
  if (formData.value.parts.length >= 10) {
    ElMessage.warning('最多只能添加10个配件')
    return
  }
  formData.value.parts.push({
    partId: null,
    quantity: 1
  })
}

const removeServiceItem = (index) => {
  formData.value.services.splice(index, 1)
}

const updateServiceItem = (index, field, value) => {
  const service = formData.value.services[index]
  if (service) {
    if (field === 'price') {
      service[field] = Number(value)
    } else {
      service[field] = value
    }
  }
}

const removePartItem = (index) => {
  formData.value.parts.splice(index, 1)
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        await createOrder(formData.value)
        ElMessage.success('创建成功')

        // 移除本地事件触发，完全依赖后端WebSocket通知
        createDialogVisible.value = false
        loadData()
      } catch (error) {
        console.error(error)
      } finally {
        submitting.value = false
      }
    }
  })
}

const handleDetail = async (row) => {
  try {
    const res = await getOrderById(row.id)
    orderDetail.value = res.data

    // Debug: log the services data to see the structure
    console.log('Services data:', orderDetail.value.services)

    // Reset edit state when opening dialog
    isEditingRemark.value = false
    originalRemark.value = ''
    editedRemark.value = ''
    detailDialogVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

// Edit remark functionality
const startEditRemark = () => {
  if (!canEditRemark.value) return

  originalRemark.value = orderDetail.value.remark || ''
  editedRemark.value = originalRemark.value
  isEditingRemark.value = true

  // Focus on textarea after a short delay
  setTimeout(() => {
    if (remarkTextarea.value) {
      remarkTextarea.value.focus()
    }
  }, 100)
}

const cancelEditRemark = () => {
  isEditingRemark.value = false
  originalRemark.value = ''
  editedRemark.value = ''

  // Reset to original value
  if (orderDetail.value.remark !== undefined) {
    orderDetail.value.remark = originalRemark.value
  }
}

const saveRemark = async () => {
  if (!canEditRemark.value || !editedRemark.value.trim()) {
    ElMessage.warning('备注内容不能为空')
    return
  }

  savingRemark.value = true
  try {
    await updateOrderRemark(orderDetail.value.id, editedRemark.value.trim())
    ElMessage.success('备注保存成功')

    // Update the displayed remark
    orderDetail.value.remark = editedRemark.value.trim()
    originalRemark.value = editedRemark.value.trim()

    isEditingRemark.value = false
    editedRemark.value = ''
  } catch (error) {
    console.error('保存备注失败:', error)
    ElMessage.error('保存备注失败: ' + (error.response?.data?.message || error.message))
  } finally {
    savingRemark.value = false
  }
}

const handleUpdateStatus = async (row, newStatus) => {
  try {
    const statusName = getStatusName(newStatus)
    await ElMessageBox.confirm(`确定要将订单状态改为${statusName}吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    let updateData = { status: newStatus }

    await updateOrderStatus(row.id, updateData)
    ElMessage.success('操作成功')
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
  }
}

loadData()
loadCustomers()
loadVehicles()
loadParts()
// loadTechnicians()
</script>

<style scoped>
.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

:deep(.el-table td) {
  font-size: 20px;
}

:deep(.el-tag) {
  font-size: 18px;
  padding: 0 8px;
  height: 32px;
  line-height: 30px;
}

.search-bar {
  margin-bottom: 20px;
}

/* 统一搜索客户和订单状态的字体大小 */
.search-bar :deep(.el-input__wrapper ),
.search-bar :deep(.el-select__wrapper ){
  font-size: 18px !important;
  height: 40px;
}
/* 搜索图标 */
.search-bar :deep(.el-input-group__append) {
  font-size: 18px;
}
/* 下拉选项 */
.search-bar :deep(.el-select__placeholder ),
.search-bar :deep(.el-select__selected-item ) {
  font-size: 18px;
}

/* 日期选择器栏框变大 - 针对 daterange 类型 */
.search-bar :deep(.el-date-editor) {
  height: 40px;
}

.search-bar :deep(.el-date-editor .el-input__wrapper) {
  height: 40px;
  padding: 0 12px;
}

.search-bar :deep(.el-date-editor .el-range-input) {
  font-size: 18px;
}

.search-bar :deep(.el-date-editor .el-range-input::placeholder) {
  font-size: 18px;
}

.search-bar :deep(.el-date-editor .el-range-separator) {
  font-size: 18px;
  padding: 0 4px;
}
/* 日期选择器栏框 */

/* 日历弹窗格式 */
:deep(.el-picker-panel) {
  font-size: 18px;
}

:deep(.el-picker-panel .el-date-table td) {
  font-size: 18px;
}

:deep(.el-picker-panel .el-date-table td span) {
  font-size: 18px;
}

:deep(.el-picker-panel .el-date-table .el-date-table-cell__text) {
  font-size: 18px;
}

/* 年月选择器字体 */
:deep(.el-picker-panel .el-date-picker__header-label) {
  font-size: 18px;
}

:deep(.el-picker-panel .el-date-picker__header .el-button) {
  font-size: 18px;
}

/* 星期几的字体 */
:deep(.el-picker-panel .el-date-table th) {
  font-size: 16px;
}

/* 快捷选项按钮字体 */
:deep(.el-picker-panel .el-picker-panel__shortcut) {
  font-size: 16px;
}
/* 日历弹窗格式 */

.header-content :deep(.el-button) {
  font-size: 18px;
}
</style>