<template>
  <el-card>
    <template #header>
      <div class="header-content">
        <span style="font-size: 22px; font-weight: bold;">库存记录</span>
        <div class="button-container">
          <el-button v-if="userStore && userStore.role && ['OWNER', 'FINANCE'].includes(userStore.role)" type="success" size="large" @click="handleExport">
            <el-icon><Download /></el-icon>
            导出Excel
          </el-button>
        </div>
      </div>
    </template>

    <!-- 筛选区域 -->
    <div class="search-bar">
      <!-- 配件名称筛选 -->
      <el-select v-model="partId" placeholder="配件名称" clearable filterable style="width: 180px">
        <el-option
          v-for="item in partOptions"
          :key="item.id"
          :label="item.name"
          :value="item.id"
        />
      </el-select>

      <!-- 变动类型筛选 -->
      <el-select v-model="changeType" placeholder="变动类型" clearable style="width: 140px; margin-left: 10px">
        <!-- <el-option label="初始化" value="INIT" /> -->
        <el-option label="入库" value="IN" />
        <!-- <el-option label="出库" value="OUT" /> -->
        <el-option label="订单出库" value="ORDER_OUT" />
        <el-option label="订单退库" value="ORDER_ROLLBACK" />
        <el-option label="手动调整" value="UPDATE" />
      </el-select>

      <!-- 日期范围筛选 -->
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

      <el-button size="large" @click="handleSearch" style="margin-left:200px; font-size: 16px;" >查询</el-button>
      <el-button size="large" @click="handleReset" style="font-size: 16px;"> 重置</el-button>
    </div>

    <el-table :data="tableData" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="partName" label="配件名称" width="220" />
      <el-table-column prop="changeType" label="变动类型" width="120">
        <template #default="{ row }">
          <el-tag :type="getChangeTypeColor(row.changeType)">
            {{ getChangeTypeName(row.changeType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="quantity" label="数量" width="100" />
      <el-table-column prop="beforeStock" label="变动前库存" width="120" />
      <el-table-column prop="afterStock" label="变动后库存" width="120" />
      <el-table-column prop="relatedNo" label="关联订单号" width="150" />
      <el-table-column prop="createdAt" label="变动时间" width="160">
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" width="250">
        <template #default="{ row }">
          <el-input
            class="remark-input"
            v-model="row.remark"
            @blur="handleUpdateRemark(row)"
            placeholder="点击编辑备注"
            size="small"
          />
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
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getInventoryLogPage } from '@/api/inventory'
import { getPartPage } from '@/api/part'  // 需要导入配件API
import request from '@/utils/request'

const userStore = useUserStore()

// 表格数据
const tableData = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 筛选条件
const partId = ref(null)
const changeType = ref('')
const dateRange = ref([])

// 配件选项
const partOptions = ref([])

// 日期快捷选项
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

const getChangeTypeName = (type) => {
  const map = {
    'INIT': '初始化',
    'IN': '入库',
    'OUT': '出库',
    'ORDER_OUT': '订单出库',
    'ORDER_ROLLBACK': '订单退库',
    'UPDATE': '手动调整'
  }
  return map[type] || type
}

const getChangeTypeColor = (type) => {
  const map = {
    'INIT': 'info',
    'IN': 'success',
    'OUT': 'danger',
    'ORDER_OUT': 'warning',
    'ORDER_ROLLBACK': 'warning',
    'UPDATE': 'primary'
  }
  return map[type] || 'info'
}

const formatDateTime = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

const handleDateRangeChange = () => {
  currentPage.value = 1
  loadData()
}

const handleSearch = () => {
  console.log('>>> handleSearch 被点击了')
  currentPage.value = 1
  loadData()
}

const handleReset = () => {
  partId.value = null
  changeType.value = ''
  dateRange.value = []
  currentPage.value = 1
  loadData()
}

// 加载配件列表（用于下拉框）
const loadParts = async () => {
  try {
    const res = await getPartPage({ current: 1, size: 1000, storeId: userStore.storeId })
    partOptions.value = res.data.records || []
  } catch (error) {
    console.error('加载配件列表失败:', error)
  }
}

const loadData = async () => {
  console.log('>>> loadData 开始执行')//1
  try {
    const params = {
      current: currentPage.value,
      size: pageSize.value,
      partId: partId.value || null,
      changeType: changeType.value || null
    }

    console.log('>>> 构造的 params:', params)//2

    // 添加日期范围参数
    if (dateRange.value && dateRange.value.length === 2) {
      const [startDate, endDate] = dateRange.value
      params.startTime = startDate.getFullYear() + '-' +
                        String(startDate.getMonth() + 1).padStart(2, '0') + '-' +
                        String(startDate.getDate()).padStart(2, '0') + ' 00:00:00'
      params.endTime = endDate.getFullYear() + '-' +
                      String(endDate.getMonth() + 1).padStart(2, '0') + '-' +
                      String(endDate.getDate()).padStart(2, '0') + ' 23:59:59'
      console.log('>>> 日期参数已添加', params.startTime, params.endTime)//3
    }

    console.log('>>> 准备调用 getInventoryLogPage，参数：', params)//4

    const res = await getInventoryLogPage(params)

    if (res.data.records && res.data.records.length > 0) {
  console.log('第一条数据的字段名：', Object.keys(res.data.records[0]));
  console.log('第一条数据：', res.data.records[0]);
}
    console.log('>>> API 调用成功，返回：', res)//5
    //赋值 - 确保备注默认为空字符串
    tableData.value = res.data.records.map(record => ({
      ...record,
      remark: record.remark || ''
    }))
    total.value = res.data.total
    console.log('>>> 表格数据已更新', tableData.value.length)//6
  } catch (error) {
    console.error('>>> loadData 捕获错误：', error)
  }
}

const handleExport = async () => {
  try {
    const params = new URLSearchParams()
    if (partId.value) params.append('partId', partId.value)
    if (changeType.value) params.append('changeType', changeType.value)
    if (dateRange.value && dateRange.value.length === 2) {
      const [startDate, endDate] = dateRange.value
      params.append('startTime', startDate.getFullYear() + '-' +
                    String(startDate.getMonth() + 1).padStart(2, '0') + '-' +
                    String(startDate.getDate()).padStart(2, '0') + ' 00:00:00')
      params.append('endTime', endDate.getFullYear() + '-' +
                    String(endDate.getMonth() + 1).padStart(2, '0') + '-' +
                    String(endDate.getDate()).padStart(2, '0') + ' 23:59:59')
    }

    const response = await fetch(`/api/inventory-logs/export?${params.toString()}`, {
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
    link.download = `库存记录_${new Date().toISOString().slice(0,10)}.xlsx`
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

const handleUpdateRemark = async (row) => {
  try {
    const params = new URLSearchParams()
    params.append('remark', row.remark || '')
    
    const response = await fetch(`/api/inventory-logs/${row.id}/remark?${params.toString()}`, {
      method: 'PUT',
      headers: {
        'Authorization': `Bearer ${userStore.token}`,
        'Content-Type': 'application/x-www-form-urlencoded'
      },
      credentials: 'include'
    })

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`)
    }

    ElMessage.success('备注更新成功')
  } catch (error) {
    console.error('更新备注失败:', error)
    ElMessage.error('更新备注失败: ' + error.message)
  }
}

// 初始化
loadParts()
loadData()
</script>

<style scoped>
.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-bar {
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
}

:deep(.el-table__body td) {
  font-size: 20px;
}

:deep(.el-tag) {
  font-size: 18px;
  padding: 0 8px;
  height: 32px;
  line-height: 30px;
}

:deep(.el-table .cell) {
  text-align: center;
}

/* 备注输入框字体大小 */
:deep(.remark-input .el-input__wrapper) {
  font-size: 18px !important;
}

:deep(.remark-input .el-input__inner) {
  font-size: 18px !important;
}

:deep(.remark-input input) {
  font-size: 18px !important;
}

.header-content :deep(.el-button) {
  font-size: 18px;
}

/* 筛选框统一样式 */
.search-bar :deep(.el-input__wrapper),
.search-bar :deep(.el-select__wrapper) {
  font-size: 18px;
  height: 40px;
}

.search-bar :deep(.el-input__inner) {
  font-size: 18px;
}
/* 时间筛选框 */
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

.search-bar :deep(.el-date-editor .el-range-separator) {
  font-size: 18px;
}
/* 时间筛选框 */
</style>