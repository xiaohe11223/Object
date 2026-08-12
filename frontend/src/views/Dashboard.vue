<template>
  <el-card>
    <template #header>
      <span style="font-size: 24px; font-weight: bold;">欢迎使用汽车管理平台</span>
    </template>

    <!-- OWNER 和 RECEPTION 角色首页 -->
    <template v-if="['OWNER', 'RECEPTION'].includes(userStore.role)">
      <!-- 统计卡片 -->
      <el-row :gutter="20" style="margin-bottom: 30px;">
        <el-col :span="8">
          <el-card class="stat-card">
            <div class="stat-title">今日营收</div>
            <div class="stat-value">¥{{ formatMoney(stats.todayRevenue) }}</div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card class="stat-card">
            <div class="stat-title">待处理订单</div>
            <div class="stat-value">{{ stats.pendingOrders }}</div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card class="stat-card">
            <div class="stat-title">进行中订单</div>
            <div class="stat-value">{{ stats.inProgressOrders }}</div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 图表区域 -->
      <el-row :gutter="20" style="margin-bottom: 30px;">
        <el-col :span="14">
          <el-card class="chart-card">
            <template #header>
              <div class="chart-header">
                <span style="font-size: 20px; font-weight: bold;">营收趋势</span>
                <el-radio-group v-model="revenueDays" @change="changeRevenuePeriod" size="large">
                  <el-radio-button value="7">近7天</el-radio-button>
                  <el-radio-button value="30">近30天</el-radio-button>
                </el-radio-group>
              </div>
            </template>
            <div ref="revenueChartRef" class="chart"></div>
          </el-card>
        </el-col>
        <el-col :span="10">
          <el-card class="chart-card">
            <template #header>
              <span style="font-size: 20px; font-weight: bold;">配件消耗排行 Top5</span>
            </template>
            <div ref="partsChartRef" class="chart"></div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 配件库存预警 -->
      <el-card v-if="stats.lowStockParts && stats.lowStockParts.length > 0">
        <template #header>
          <span style="font-size: 20px; font-weight: bold;">配件库存预警</span>
        </template>
        <el-table :data="stats.lowStockParts" stripe style="font-size: 16px;">
          <el-table-column prop="name" label="配件名称" width="240" />
          <el-table-column prop="specification" label="规格" width="220" />
          <el-table-column prop="stock" label="当前库存" width="140" align="center">
            <template #default="{ row }">
              <el-tag :type="row.stock === 0 ? 'danger' : 'warning'" size="large">{{ row.stock }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="minStock" label="最低库存" width="140" align="center" />
          <el-table-column prop="suggestedPurchaseAmount" label="建议采购量" width="170" align="center">
            <template #default="{ row }">
              <el-tag type="primary" size="large">{{ row.suggestedPurchaseAmount }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
      <el-card v-else>
        <template #header>
          <span style="font-size: 20px; font-weight: bold;">配件库存预警</span>
        </template>
        <el-empty description="暂无库存预警" />
      </el-card>
    </template>

    <!-- TECH 技师角色首页 -->
    <template v-else-if="userStore && userStore.role === 'TECH'">
      <el-row :gutter="20" style="margin-bottom: 30px;">
        <el-col :span="12">
          <el-card class="stat-card">
            <div class="stat-title">进行中订单</div>
            <div class="stat-value">{{ stats.inProgressOrders }}</div>
          </el-card>
        </el-col>
        <el-col :span="12">
          <el-card class="stat-card">
            <div class="stat-title">已完成订单</div>
            <div class="stat-value">{{ stats.todayCompletedOrders || 0 }}</div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 配件库存预警 -->
      <el-card v-if="stats.lowStockParts && stats.lowStockParts.length > 0">
        <template #header>
          <span style="font-size: 20px; font-weight: bold;">配件库存预警</span>
        </template>
        <el-table :data="stats.lowStockParts" stripe>
          <el-table-column prop="name" label="配件名称" width="200" />
          <el-table-column prop="specification" label="规格" width="180" />
          <el-table-column prop="stock" label="当前库存" width="120" align="center">
            <template #default="{ row }">
              <el-tag :type="row.stock === 0 ? 'danger' : 'warning'">{{ row.stock }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="minStock" label="最低库存" width="120" align="center" />
        </el-table>
      </el-card>
      <el-card v-else>
        <template #header>
          <span style="font-size: 20px; font-weight: bold;">配件库存预警</span>
        </template>
        <el-empty description="暂无库存预警" />
      </el-card>
    </template>

    <!-- FINANCE 角色首页 -->
    <template v-else-if="userStore && userStore.role === 'FINANCE'">
  <!-- 统计卡片区域 -->
  <el-row :gutter="20" style="margin-bottom: 30px;">
    <el-col :span="12">
      <el-card class="stat-card" shadow="hover">
        <div class="stat-title">今日营收</div>
        <div class="stat-value">¥{{ formatMoney(stats.todayRevenue) }}</div>
      </el-card>
    </el-col>
    <el-col :span="12">
      <el-card class="stat-card" shadow="hover">
        <div class="stat-title">月度利润</div>
        <div class="stat-value">¥{{ formatMoney(stats.monthlyProfit) }}</div>
      </el-card>
    </el-col>
  </el-row>

  <!-- 营收趋势图表 - 占满整行 -->
  <el-card class="chart-card" shadow="hover">
    <template #header>
      <div class="chart-header">
        <span style="font-size: 18px; font-weight: 600;">营收趋势</span>
        <el-radio-group v-model="revenueDays" @change="changeRevenuePeriod" size="default">
          <el-radio-button value="7">近7天</el-radio-button>
          <el-radio-button value="30">近30天</el-radio-button>
        </el-radio-group>
      </div>
    </template>
    <div ref="revenueChartRef" class="chart"></div>
  </el-card>
</template>
  </el-card>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import * as echarts from 'echarts'

const userStore = useUserStore()

const stats = ref({
  role: '',
  todayRevenue: 0,
  monthlyProfit: 0,
  pendingOrders: 0,
  inProgressOrders: 0,
  todayCompletedOrders: 0,
  todayNewCustomers: 0,
  recentActivities: [],
  lowStockParts: []
})

// 图表相关
const revenueChartRef = ref(null)
const partsChartRef = ref(null)
let revenueChart = null
let partsChart = null
const revenueDays = ref('7')

const handleNotification = (event) => {
  const notification = event.detail?.notification
  if (notification?.type === 'ORDER_CREATED') {
    loadStats()
  }
}

const loadStats = async () => {
  try {
    const response = await request.get('/dashboard/stats')
    if (response.code === 200) {
      stats.value = response.data
    }
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

const formatMoney = (value) => {
  if (!value) return '0.00'
  return Number(value).toFixed(2)
}


// 初始化营收趋势图表
const initRevenueChart = () => {
  if (!revenueChartRef.value) return

  revenueChart = echarts.init(revenueChartRef.value)
  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}<br/>营收: ¥{c}'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: [],
      axisLabel: {
        fontSize: 16,
        fontWeight: 'bold'
      },
      axisLine: {
        lineStyle: {
          color: '#0f3460',
          width: 2
        }
      },
      axisTick: {
        show: true,
        length: 8
      }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        fontSize: 16,
        fontWeight: 'bold'
      },
      axisLine: {
        lineStyle: {
          color: '#0f3460',
          width: 2
        }
      },
      axisTick: {
        show: true,
        length: 8
      }
    },
    series: [{
      name: '营收',
      type: 'line',
      smooth: true,
      data: [],
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(15, 52, 96, 0.8)' },
          { offset: 1, color: 'rgba(231, 111, 81, 0.1)' }
        ])
      },
      lineStyle: {
        color: '#e94560',
        width: 3
      },
      itemStyle: {
        color: '#e94560'
      }
    }]
  }
  revenueChart.setOption(option)
  loadRevenueData()
}

// 初始化配件消耗排行图表
const initPartsChart = () => {
  if (!partsChartRef.value) return

  partsChart = echarts.init(partsChartRef.value)
  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}<br/>消耗量: {c}'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'value',
      axisLabel: {
        fontSize: 16,
        fontWeight: 'bold'
      },
      axisLine: {
        lineStyle: {
          color: '#0f3460',
          width: 2
        }
      }
    },
    yAxis: {
      type: 'category',
      data: [],
      axisLabel: {
        fontSize: 16,
        fontWeight: 'bold'
      },
      axisLine: {
        lineStyle: {
          color: '#0f3460',
          width: 2
        }
      }
    },
    series: [{
      name: '消耗量',
      type: 'bar',
      data: [],
      barWidth: '40%',
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
          { offset: 0, color: '#0f3460' },
          { offset: 1, color: '#e94560' }
        ]),
        borderRadius: [0, 8, 8, 0]
      }
    }]
  }
  partsChart.setOption(option)
}

// 加载配件消耗排行数据
const loadPartsConsumptionData = async () => {
  try {
    const response = await request.get('/dashboard/parts-consumption')
    if (response.code === 200 && response.data) {
      const data = response.data

      // 处理数据格式，y轴数据是配件名称，x轴数据是消耗量
      // 后端返回的数据结构：{name: "配件名称", count: 数量}
      // 反转顺序：最上面是消耗最少的（第5名），最下面是消耗最多的（第1名）
      const yAxisData = data.map(item => String(item.name || '未知配件')).reverse()
      const seriesData = data.map(item => Number(item.count || 0)).reverse()

      partsChart?.setOption({
        yAxis: {
          data: yAxisData
        },
        series: [{
          data: seriesData
        }]
      })
    }
  } catch (error) {
    console.error('加载配件消耗排行数据失败:', error)
    // 使用模拟数据作为备选
    const mockData = [
      { name: '机油滤清器', consumption: 25 },
      { name: '空气滤清器', consumption: 18 },
      { name: '刹车片', consumption: 15 },
      { name: '火花塞', consumption: 12 },
      { name: '轮胎', consumption: 8 }
    ]

    const yAxisData = mockData.map(item => item.name)
    const seriesData = mockData.map(item => item.consumption)

    partsChart?.setOption({
      yAxis: {
        data: yAxisData
      },
      series: [{
        data: seriesData
      }]
    })
  }
}

// 加载营收数据
const loadRevenueData = async () => {
  try {
    const response = await request.get(`/dashboard/revenue?days=${revenueDays.value}`)
    if (response.code === 200) {
      const data = response.data
      revenueChart.setOption({
        xAxis: {
          data: data.dates || []
        },
        series: [{
          data: data.values || []
        }]
      })
    }
  } catch (error) {
    console.error('加载营收数据失败:', error)
    // 使用模拟数据
    const mockData = revenueDays.value === '7' ? {
      dates: ['1天前', '2天前', '3天前', '4天前', '5天前', '6天前', '今天'],
      values: [3200, 4500, 3800, 5200, 4100, 3900, 4800]
    } : {
      dates: Array.from({length: 30}, (_, i) => `${30-i}天前`),
      values: Array.from({length: 30}, () => Math.floor(Math.random() * 5000) + 3000)
    }
    revenueChart.setOption({
      xAxis: {
        data: mockData.dates
      },
      series: [{
        data: mockData.values
      }]
    })
  }
}

// 切换营收周期
const changeRevenuePeriod = () => {
  loadRevenueData()
}



// 窗口大小变化时重绘图表
const handleResize = () => {
  revenueChart?.resize()
  partsChart?.resize()
}

onMounted(async () => {
  loadStats()
  if (['OWNER', 'FINANCE', 'RECEPTION'].includes(userStore.role)) {
    initRevenueChart()
    initPartsChart()

    // 异步加载配件消耗排行数据
    setTimeout(() => {
      loadPartsConsumptionData()
    }, 100)

    window.addEventListener('resize', handleResize)
  }

  
  // 监听全局订单通知事件（所有角色都需要）
  window.addEventListener('newOrderNotification', handleNotification)
})

onUnmounted(() => {
  revenueChart?.dispose()
  partsChart?.dispose()
  window.removeEventListener('resize', handleResize)

  // 清理全局订单通知事件监听器
  window.removeEventListener('newOrderNotification', handleNotification)
})
</script>

<style scoped>
.stat-card {
  text-align: center;
}

.stat-title {
  font-size: 18px;
  color: #666;
  margin-bottom: 14px;
  font-weight: var(--font-weight-medium);
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #409eff;
}

.chart-card {
  margin-bottom: 20px;
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chart {
  width: 100%;
  height: 400px;
}

/* RECEPTION角色专属样式 */
.quick-actions {
  margin-bottom: 20px;
}

.action-link {
  text-decoration: none;
  color: inherit;
  display: block;
}

.action-btn {
  width: 100%;
  height: 80px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.action-btn .el-icon {
  font-size: 24px;
}

.action-btn div {
  font-size: 14px;
  white-space: nowrap;
  font-weight: var(--font-weight-medium);
}

.recent-activity {
  margin-top: 20px;
}
/* 调整表格主体（数据行）字体 */
:deep(.el-table__body td) {
  font-size: 20px;
}
:deep(.el-tag) {
  font-size: 18px;   /* 与表格字体一致，也可以更大 */
  /* 可选：同时调整 tag 的内边距，使整体协调 */
  padding: 0 8px;
  height: 32px;
  line-height: 30px;
}

</style>