<template>
  <el-card>
    <template #header>
      <div class="header-content">
        <span style="font-size: 22px; font-weight: bold;">财务管理</span>
        <div>
          <el-button type="danger" size="large" @click="handleAddExpense" v-if="userStore && userStore.role && ['OWNER', 'FINANCE'].includes(userStore.role)">
            <el-icon><Plus /></el-icon>
            新增支出
          </el-button>
          <el-button type="success" size="large" @click="handleAddIncome" style="margin-left: 10px" v-if="userStore && userStore.role === 'OWNER'">
            <el-icon><Plus /></el-icon>
            新增收款
          </el-button>
          <el-button type="primary" size="large" @click="handleExport" style="margin-left: 10px">
            <el-icon><Download /></el-icon>
            导出Excel
          </el-button>
        </div>
      </div>
    </template>

    <!-- 时间维度控制区 -->
    <div class="time-control-bar" style="margin-bottom: 20px; display: flex; align-items: center; gap: 10px;">
      <span style="font-weight: bold;">时间范围：</span>

      <!-- 快速切换按钮 -->
      <el-button-group>
        <el-button
          type="primary"
          size="large"
          :class="{ 'is-active': timeRangeType.value === '' }"
          @click="setTimeRange('')"
        >
          本日
        </el-button>
        <el-button
          type="primary"
          size="large"
          :class="{ 'is-active': timeRangeType.value === 'month' }"
          @click="setTimeRange('month')"
        >
          本月
        </el-button>
        <el-button
          type="primary"
          size="large"
          :class="{ 'is-active': timeRangeType.value === 'total' }"
          @click="setTimeRange('total')"
        >
          累计
        </el-button>
      </el-button-group>

      <!-- 自定义日期选择器 -->
      <el-date-picker
        v-model="customDateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        style="width: 300px; margin-left: 10px; height: 40px;"
        @change="handleCustomDateChange"
      />
    </div>

    <!-- 统计卡片（4个） -->
    <el-row :gutter="20" style="margin-bottom: 30px">
      <el-col :span="6">
        <el-card class="summary-card">
          <div class="summary-title" style="font-size: 20px; font-weight: bold;">总收入</div>
          <div class="summary-value income" style="font-size: 28px;">¥{{ currentTotalIncome || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="summary-card">
          <div class="summary-title" style="font-size: 20px; font-weight: bold;">总支出</div>
          <div class="summary-value expense" style="font-size: 28px;">¥{{ currentTotalExpense || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="summary-card">
          <div class="summary-title" style="font-size: 20px; font-weight: bold;">净利润</div>
          <div :class="['summary-value', currentProfit >= 0 ? 'profit' : 'loss']" style="font-size: 28px;">
            ¥{{ currentProfit || 0 }}
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="summary-card">
          <div class="summary-title" style="font-size: 20px; font-weight: bold;">利润率</div>
          <div :class="['summary-value', currentProfitRate >= 0 ? 'profit' : 'loss']" style="font-size: 28px;">
            {{ currentProfitRate !== null ? currentProfitRate.toFixed(1) + '%' : '0%' }}
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表展示 -->
    <el-row :gutter="20" style="margin-bottom: 30px">
      <el-col :span="12">
        <el-card>
          <div style="height: 300px; padding: 20px;">
            <h3 style="text-align: center; margin-bottom: 20px;">收入构成（饼图）</h3>
            <div ref="incomeChartRef" style="width: 100%; height: 220px;"></div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <div style="height: 300px; padding: 20px;">
            <h3 style="text-align: center; margin-bottom: 20px;">支出构成（饼图）</h3>
            <div ref="expenseChartRef" style="width: 100%; height: 220px;"></div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 筛选区域 -->
    <div class="search-bar">
      <!-- 收支类型筛选 -->
      <el-select v-model="mainType" placeholder="收支类型" clearable filterable style="width: 180px" @change="handleMainTypeChange">
        <el-option label="全部" value="" />
        <el-option label="收入" value="INCOME" />
        <el-option label="支出" value="EXPENSE" />
      </el-select>

      <!-- 业务类型筛选（联动） -->
      <el-select v-model="businessType" placeholder="业务类型" clearable filterable style="width: 180px; margin-left: 10px">
        <template v-if="mainType === 'INCOME' || !mainType">
          <el-option label="全部" value="" />
          <el-option label="维修工时费" value="MAINTENANCE_FEE" />
          <el-option label="配件销售收入" value="PART_SALE" />
        </template>
        <template v-if="mainType === 'EXPENSE' || !mainType">
          <el-option label="全部" value="" />
          <el-option label="配件采购" value="PART_PURCHASE" />
        </template>
      </el-select>

      <el-button size="large" @click="handleSearch" style="margin-left:200px; font-size: 18px;">查询</el-button>
      <el-button size="large" @click="handleReset" style="font-size: 18px;">重置</el-button>
    </div>

    <el-table :data="tableData" border stripe>
      <el-table-column prop="id" label="ID" width="80" align="center"/>
      <el-table-column prop="type" label="类型" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.type === 'INCOME' ? 'success' : 'danger'">
            {{ row.type === 'INCOME' ? '收入' : '支出' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="businessType" label="业务类型" width="180" align="center">
        <template #default="{ row }">
          {{ getBusinessTypeName(row.businessType) }}
        </template>
      </el-table-column>
      <el-table-column prop="amount" label="金额" width="150" align="center">
        <template #default="{ row }">
          <span :class="row.type === 'INCOME' ? 'income-text' : 'expense-text'">
            ¥{{ row.amount }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="时间" width="150" align="center">
        <template #default="{ row }">
          {{ formatDate(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column prop="description" label="描述" />
      <el-table-column prop="orderId" label="关联订单" width="100" align="center"/>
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

  <el-dialog v-model="incomeDialogVisible" title="新增收款" width="500px">
    <el-form :model="incomeForm" :rules="incomeRules" ref="incomeFormRef" label-width="80px">
      <el-form-item label="金额" prop="amount">
        <el-input-number v-model="incomeForm.amount" :min="0" :precision="2" />
      </el-form-item>
      <el-form-item label="业务类型" prop="businessType">
        <el-select v-model="incomeForm.businessType" placeholder="请选择业务类型">
          <el-option
            v-for="item in businessTypeOptions.INCOME"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="描述" prop="description">
        <el-input v-model="incomeForm.description" type="textarea" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="incomeDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSubmitIncome" :loading="submitting">确定</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="expenseDialogVisible" title="新增支出" width="500px">
    <el-form :model="expenseForm" :rules="expenseRules" ref="expenseFormRef" label-width="80px">
      <el-form-item label="金额" prop="amount">
        <el-input-number v-model="expenseForm.amount" :min="0" :precision="2" />
      </el-form-item>
      <el-form-item label="业务类型" prop="businessType">
        <el-select v-model="expenseForm.businessType" placeholder="请选择业务类型">
          <el-option
            v-for="item in businessTypeOptions.EXPENSE"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="描述" prop="description">
        <el-input v-model="expenseForm.description" type="textarea" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="expenseDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSubmitExpense" :loading="submitting">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { Search } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { getFinancePage, addIncome, addExpense, getFinanceSummary, getTodayRevenue, getMonthRevenue, getIncomeChartData, getExpenseChartData } from '@/api/finance'

const userStore = useUserStore()
const mainType = ref('')  // 收支类型（主类别）
const businessType = ref('')  // 业务类型
const type = ref('')  // 原有的筛选类型，用于向后兼容
const tableData = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const todayRevenue = ref(0)  // 今日营业额
const monthRevenue = ref(0)  // 本月营业额
const incomeChartRef = ref(null)  // 收入图表引用
const expenseChartRef = ref(null)  // 支出图表引用
const timeRangeType = ref('')  // 时间范围类型：''=本日, 'month'=本月, 'total'=累计
const customDateRange = ref([])  // 自定义日期范围

const incomeDialogVisible = ref(false)
const expenseDialogVisible = ref(false)
const submitting = ref(false)

const incomeForm = ref({
  amount: 0,
  businessType: 'MAINTENANCE_FEE',  // 默认维修工时费
  description: ''
})

const expenseForm = ref({
  amount: 0,
  businessType: 'PART_PURCHASE',    // 默认配件采购
  description: ''
})

// 业务类型选项
const businessTypeOptions = {
  INCOME: [
    { label: '维修工时费', value: 'MAINTENANCE_FEE' },
    { label: '配件销售收入', value: 'PART_SALE' }
  ],
  EXPENSE: [
    { label: '配件采购', value: 'PART_PURCHASE' }
  ]
}

const incomeRules = {
  amount: [{ required: true, message: '请输入金额', trigger: 'blur' }],
  businessType: [{ required: true, message: '请选择业务类型', trigger: 'change' }]
}

const expenseRules = {
  amount: [{ required: true, message: '请输入金额', trigger: 'blur' }],
  businessType: [{ required: true, message: '请选择业务类型', trigger: 'change' }]
}

const incomeFormRef = ref()
const expenseFormRef = ref()

const summary = ref({
  totalIncome: 0,
  totalExpense: 0,
  profit: 0
})

// 计算属性 - 根据当前时间范围获取统计数据
const currentStatistics = computed(() => {
  return summary.value
})

const currentTotalIncome = computed(() => currentStatistics.value.totalIncome || 0)
const currentTotalExpense = computed(() => currentStatistics.value.totalExpense || 0)
const currentProfit = computed(() => currentStatistics.value.profit || 0)
const currentProfitRate = computed(() => {
  const income = currentTotalIncome.value
  if (income === 0) return 0
  return (currentProfit.value / income) * 100
})

// 时间范围控制函数
const setTimeRange = (type) => {
  timeRangeType.value = type
  customDateRange.value = []

  loadData() // 刷新表格数据

  // 刷新统计数据和图表
  loadStatistics()
  loadChartData()
}

const handleCustomDateChange = () => {
  if (customDateRange.value && customDateRange.value.length === 2) {
    timeRangeType.value = ''
    loadData()
    // 刷新统计数据和图表
    loadStatistics()
    loadChartData()
  }
}

// 加载统计数据（支持时间范围）
const loadStatistics = async () => {
  try {
    const params = {
      storeId: userStore.storeId
    }

    // 添加时间范围参数
    if (timeRangeType.value === 'total') {
      // 累计数据，不传时间范围
    } else if (customDateRange.value && customDateRange.value.length === 2) {
      // 自定义日期范围
      const [startDate, endDate] = customDateRange.value
      params.startTime = startDate.getFullYear() + '-' +
                        String(startDate.getMonth() + 1).padStart(2, '0') + '-' +
                        String(startDate.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = endDate.getFullYear() + '-' +
                      String(endDate.getMonth() + 1).padStart(2, '0') + '-' +
                      String(endDate.getDate()).padStart(2, '0') + ' 23:59:59'
    } else if (timeRangeType.value === 'month') {
      // 本月
      const now = new Date()
      const firstDay = new Date(now.getFullYear(), now.getMonth(), 1)
      const lastDay = new Date(now.getFullYear(), now.getMonth() + 1, 0, 23, 59, 59)
      params.startTime = firstDay.getFullYear() + '-' +
                        String(firstDay.getMonth() + 1).padStart(2, '0') + '-' +
                        String(firstDay.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = lastDay.getFullYear() + '-' +
                      String(lastDay.getMonth() + 1).padStart(2, '0') + '-' +
                      String(lastDay.getDate()).padStart(2, '0') + ' 23:59:59'
    } else {
      // 本日
      const today = new Date()
      params.startTime = today.getFullYear() + '-' +
                        String(today.getMonth() + 1).padStart(2, '0') + '-' +
                        String(today.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = today.getFullYear() + '-' +
                      String(today.getMonth() + 1).padStart(2, '0') + '-' +
                      String(today.getDate()).padStart(2, '0') + ' 23:59:59'
    }

    const res = await getFinanceSummary(params)
    Object.assign(summary.value, res.data)
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

const loadData = async () => {
  try {
    // 构建基础参数
    const params = {
      current: currentPage.value,
      size: pageSize.value,
      storeId: userStore.storeId,
      type: mainType.value || type.value,  // 支持新旧两种筛选方式
      businessType: businessType.value,
      startTime: '',
      endTime: ''
    }

    // 使用顶部的时间范围
    if (timeRangeType.value === 'total') {
      // 累计数据，不传时间范围
    } else if (customDateRange.value && customDateRange.value.length === 2) {
      // 自定义日期范围
      const [startDate, endDate] = customDateRange.value
      params.startTime = startDate.getFullYear() + '-' +
                        String(startDate.getMonth() + 1).padStart(2, '0') + '-' +
                        String(startDate.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = endDate.getFullYear() + '-' +
                      String(endDate.getMonth() + 1).padStart(2, '0') + '-' +
                      String(endDate.getDate()).padStart(2, '0') + ' 23:59:59'
    } else if (timeRangeType.value === 'month') {
      // 本月
      const now = new Date()
      const firstDay = new Date(now.getFullYear(), now.getMonth(), 1)
      const lastDay = new Date(now.getFullYear(), now.getMonth() + 1, 0, 23, 59, 59)
      params.startTime = firstDay.getFullYear() + '-' +
                        String(firstDay.getMonth() + 1).padStart(2, '0') + '-' +
                        String(firstDay.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = lastDay.getFullYear() + '-' +
                      String(lastDay.getMonth() + 1).padStart(2, '0') + '-' +
                      String(lastDay.getDate()).padStart(2, '0') + ' 23:59:59'
    } else {
      // 本日
      const today = new Date()
      params.startTime = today.getFullYear() + '-' +
                        String(today.getMonth() + 1).padStart(2, '0') + '-' +
                        String(today.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = today.getFullYear() + '-' +
                      String(today.getMonth() + 1).padStart(2, '0') + '-' +
                      String(today.getDate()).padStart(2, '0') + ' 23:59:59'
    }

    const res = await getFinancePage(params)
    tableData.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    console.error(error)
  }
}

const loadSummary = async () => {
  try {
    const res = await getFinanceSummary({})
    summary.value = res.data
  } catch (error) {
    console.error(error)
  }
}

// 获取业务类型名称
const getBusinessTypeName = (businessType) => {
  const map = {
    'MAINTENANCE_FEE': '维修工时费',
    'PART_SALE': '配件销售收入',
    'PART_PURCHASE': '配件采购'
  }
  return map[businessType] || businessType || '-'
}

// 格式化日期（只显示年月日）
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const handleMainTypeChange = () => {
  // 当主类型改变时，清空业务类型
  businessType.value = ''
}

const handleSearch = () => {
  currentPage.value = 1
  loadData()
}

const handleReset = () => {
  mainType.value = ''
  businessType.value = ''
  type.value = ''
  customDateRange.value = []
  timeRangeType.value = 'month'
  currentPage.value = 1
  loadData()
  loadStatistics()
  loadChartData()
}

// 加载图表数据
const loadChartData = async () => {
  try {
    const params = {
      storeId: userStore.storeId
    }

    // 添加时间范围参数
    if (timeRangeType.value === 'total') {
      // 累计数据，不传时间范围
    } else if (customDateRange.value && customDateRange.value.length === 2) {
      // 自定义日期范围
      const [startDate, endDate] = customDateRange.value
      params.startTime = startDate.getFullYear() + '-' +
                        String(startDate.getMonth() + 1).padStart(2, '0') + '-' +
                        String(startDate.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = endDate.getFullYear() + '-' +
                      String(endDate.getMonth() + 1).padStart(2, '0') + '-' +
                      String(endDate.getDate()).padStart(2, '0') + ' 23:59:59'
    } else if (timeRangeType.value === 'month') {
      // 本月
      const now = new Date()
      const firstDay = new Date(now.getFullYear(), now.getMonth(), 1)
      const lastDay = new Date(now.getFullYear(), now.getMonth() + 1, 0, 23, 59, 59)
      params.startTime = firstDay.getFullYear() + '-' +
                        String(firstDay.getMonth() + 1).padStart(2, '0') + '-' +
                        String(firstDay.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = lastDay.getFullYear() + '-' +
                      String(lastDay.getMonth() + 1).padStart(2, '0') + '-' +
                      String(lastDay.getDate()).padStart(2, '0') + ' 23:59:59'
    } else {
      // 本日
      const today = new Date()
      params.startTime = today.getFullYear() + '-' +
                        String(today.getMonth() + 1).padStart(2, '0') + '-' +
                        String(today.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = today.getFullYear() + '-' +
                      String(today.getMonth() + 1).padStart(2, '0') + '-' +
                      String(today.getDate()).padStart(2, '0') + ' 23:59:59'
    }

    const [incomeResult, expenseResult] = await Promise.all([
      getIncomeChartData(params),
      getExpenseChartData(params)
    ])

    // 初始化图表
    initCharts(incomeResult.data || [], expenseResult.data || [])
  } catch (error) {
    console.error('加载图表数据失败:', error)
    // 使用默认数据
    initCharts([], [])
  }
}

// 初始化图表
const initCharts = (incomeData, expenseData) => {
  if (!incomeChartRef.value || !expenseChartRef.value) return

  // 使用ECharts初始化图表
  const incomeChart = echarts.init(incomeChartRef.value)
  const expenseChart = echarts.init(expenseChartRef.value)

  // 收入图表配置
  const incomeOption = {
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: ¥{c} ({d}%)'
    },
    legend: {
      orient: 'horizontal',
      bottom: 5,
      data: incomeData.map(item => item.name),
      textStyle: {
        fontSize: 16
      }
    },
    series: [
      {
        name: '收入构成',
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: '20',
            fontWeight: 'bold'
          }
        },
        labelLine: {
          show: false
        },
        data: incomeData.map(item => ({
          value: item.amount,
          name: item.name
        }))
      }
    ]
  }

  // 支出图表配置
  const expenseOption = {
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: ¥{c} ({d}%)'
    },
    legend: {
      orient: 'horizontal',
      bottom: 5,
      data: expenseData.map(item => item.name),
      textStyle: {
        fontSize: 16
      }
    },
    series: [
      {
        name: '支出构成',
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: '20',
            fontWeight: 'bold'
          }
        },
        labelLine: {
          show: false
        },
        data: expenseData.map(item => ({
          value: item.amount,
          name: item.name
        }))
      }
    ]
  }

  incomeChart.setOption(incomeOption)
  expenseChart.setOption(expenseOption)

  // 窗口大小变化时自适应
  window.addEventListener('resize', () => {
    incomeChart.resize()
    expenseChart.resize()
  })
}

// 加载今日和本月营业额
const loadRevenueData = async () => {
  try {
    const [todayResult, monthResult] = await Promise.all([
      getTodayRevenue({ storeId: userStore.storeId }),
      getMonthRevenue({ storeId: userStore.storeId })
    ])

    todayRevenue.value = todayResult.data || 0
    monthRevenue.value = monthResult.data || 0
  } catch (error) {
    console.error('加载营业额数据失败:', error)
    todayRevenue.value = 0
    monthRevenue.value = 0
  }
}


const handleExport = async () => {
  try {
    // 构建导出参数
    const params = new URLSearchParams()
    if (mainType.value) params.append('type', mainType.value)
    if (businessType.value) params.append('businessType', businessType.value)
    
    // 添加时间范围参数
    if (timeRangeType.value !== 'total') {
      if (customDateRange.value && customDateRange.value.length === 2) {
        const [startDate, endDate] = customDateRange.value
        params.append('startTime', startDate.getFullYear() + '-' +
                      String(startDate.getMonth() + 1).padStart(2, '0') + '-' +
                      String(startDate.getDate()).padStart(2, '0') + ' 00:00:00')
        params.append('endTime', endDate.getFullYear() + '-' +
                      String(endDate.getMonth() + 1).padStart(2, '0') + '-' +
                      String(endDate.getDate()).padStart(2, '0') + ' 23:59:59')
      } else if (timeRangeType.value === 'month') {
        const now = new Date()
        const firstDay = new Date(now.getFullYear(), now.getMonth(), 1)
        const lastDay = new Date(now.getFullYear(), now.getMonth() + 1, 0, 23, 59, 59)
        params.append('startTime', firstDay.getFullYear() + '-' +
                      String(firstDay.getMonth() + 1).padStart(2, '0') + '-' +
                      String(firstDay.getDate()).padStart(2, '0') + ' 00:00:00')
        params.append('endTime', lastDay.getFullYear() + '-' +
                      String(lastDay.getMonth() + 1).padStart(2, '0') + '-' +
                      String(lastDay.getDate()).padStart(2, '0') + ' 23:59:59')
      } else {
        const today = new Date()
        params.append('startTime', today.getFullYear() + '-' +
                      String(today.getMonth() + 1).padStart(2, '0') + '-' +
                      String(today.getDate()).padStart(2, '0') + ' 00:00:00')
        params.append('endTime', today.getFullYear() + '-' +
                      String(today.getMonth() + 1).padStart(2, '0') + '-' +
                      String(today.getDate()).padStart(2, '0') + ' 23:59:59')
      }
    }

    const response = await fetch(`/api/finance/export?${params.toString()}`, {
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

    // 创建下载链接
    const blob = await response.blob()
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `财务记录_${new Date().toISOString().slice(0,10)}.xlsx`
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

const handleAddIncome = () => {
  incomeForm.value = {
    amount: 0,
    businessType: 'MAINTENANCE_FEE',
    description: ''
  }
  incomeDialogVisible.value = true
}

const handleAddExpense = () => {
  expenseForm.value = {
    amount: 0,
    businessType: 'PART_PURCHASE',
    description: ''
  }
  expenseDialogVisible.value = true
}

const handleSubmitIncome = async () => {
  if (!incomeFormRef.value) return
  await incomeFormRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        await addIncome({
          amount: incomeForm.value.amount,
          businessType: incomeForm.value.businessType,
          description: incomeForm.value.description
        })
        ElMessage.success('添加成功')
        incomeDialogVisible.value = false
        loadData()
        loadStatistics()
        loadChartData()
      } catch (error) {
        console.error(error)
      } finally {
        submitting.value = false
      }
    }
  })
}

const handleSubmitExpense = async () => {
  if (!expenseFormRef.value) return
  await expenseFormRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        await addExpense({
          amount: expenseForm.value.amount,
          businessType: expenseForm.value.businessType,
          description: expenseForm.value.description
        })
        ElMessage.success('添加成功')
        expenseDialogVisible.value = false
        loadData()
        loadStatistics()
        loadChartData()
      } catch (error) {
        console.error(error)
      } finally {
        submitting.value = false
      }
    }
  })
}


loadData()
loadStatistics()
loadChartData()
</script>

<style scoped>
.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
/* 财务概览检索 */
.time-control-bar {/* 控制整个时间栏的基础字体 */
  font-size: 18px;
}

.time-control-bar :deep(.el-button) {/*日期快捷选择按钮字体 */
  font-size: 18px;
}

.time-control-bar :deep(.el-date-editor) {
  height: 40px;
}

.time-control-bar :deep(.el-range-input::placeholder) {
  font-size: 18px;/* 选项框内文本的字体 */
}

.time-control-bar :deep(.el-range-input) {
  font-size: 18px;
  height: 40px;
}
/* 财务概览检索 */

/* 财务概览主体 */
/* 统计卡片容器：让卡片内的所有内容水平居中 */
.summary-card {
  text-align: center;
}

/* 统计卡片的标题（如“总收入”、“总支出”） */
.summary-title {
  font-size: 14px;      /* 标题字号较小 */
  color: #666;          /* 灰色文字，弱化视觉 */
  margin-bottom: 10px;  /* 与下方数值保持间距 */
}

/* 统计卡片的数值（金额数字） */
.summary-value {
  font-size: 24px;      /* 数值突出显示，字号较大 */
  font-weight: bold;    /* 加粗 */
}

/* 收入金额（正数）专用颜色：绿色，表示盈利/进账 */
.income {
  color: #67c23a;
}

/* 支出金额（负数）专用颜色：红色，表示亏损/出账 */
.expense {
  color: #f56c6c;
}

/* 净利润为正时使用的颜色（通常与 income 相同，绿色） */
.profit {
  color: #67c23a;
}

/* 净利润为负时使用的颜色（红色） */
.loss {
  color: #f56c6c;
}

/* 表格中收入金额的文字颜色（用于订单详情的金额列） */
.income-text {
  color: #67c23a;
}

/* 表格中支出金额的文字颜色 */
.expense-text {
  color: #7c6cf5;
}
/*财务概览主体 */


/*财务明细部分 */
/* 财务明细检索 */
.search-bar :deep(.el-input__wrapper),
.search-bar :deep(.el-select__wrapper),
.search-bar :deep(.el-date-editor) {/*日期选择框*/
  height: 40px;/*选择框高度*/
}

.search-bar :deep(.el-select__placeholder),
.search-bar :deep(.el-select__selected-item),
.search-bar :deep(.el-range-input) {
  font-size: 18px;/* 选项框内文本的字体 */
}
.search-bar :deep(.el-date-editor .el-range-input::placeholder) {
  font-size: 18px;/*日期选择器字号*/
}

.search-bar :deep(.el-date-editor .el-range-separator) {
  font-size: 18px;/*日期分隔字“至”字号*/
}
/* 财务明细检索 */

/* 财务明细表格主体 */
:deep(.el-table__body td) {
  font-size: 20px;/*内容字体 */
}

:deep(.el-tag) {/*特殊类型字体 */
  font-size: 18px;   
  height: 32px;/*表格高度*/
}
/* 财务明细表格主体 */

/* 修改新增收款、导出按钮的字体 */
.header-content :deep(.el-button) {
  font-size: 18px;
}

</style>
