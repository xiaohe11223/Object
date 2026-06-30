<template>
  <el-card>
    <template #header>
      <div class="header-content">
        <span style="font-size: 22px; font-weight: bold;">车辆管理</span>
        <el-button type="primary" size="large" @click="handleAdd">
          <el-icon><Plus /></el-icon>
          新增车辆
        </el-button>
      </div>
    </template>

    <div class="search-bar">
      <el-input v-model="keyword" placeholder="搜索车牌号、品牌或型号" clearable @clear="loadData" style="width: 300px">
        <template #append>
          <el-button icon="Search" @click="loadData" />
        </template>
      </el-input>
    </div>

    <el-table :data="tableData" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="plateNumber" label="车牌号" />
      <el-table-column prop="brand" label="品牌" />
      <el-table-column prop="model" label="型号" />
      <el-table-column prop="color" label="颜色" />
      <el-table-column prop="customerId" label="客户ID" width="100" />
      <el-table-column prop="remark" label="备注" />
      <el-table-column prop="operations" label="操作" width="440">
        <template #default="{ row }">
          <el-button type="primary" size="large" style="font-size: 20px; margin-right: 8px;" @click="handleEdit(row)">编辑</el-button>
          <el-button type="success" size="large" style="font-size: 20px; margin-right: 8px;" @click="handleViewOrders(row)">订单</el-button>
          <el-button type="danger" size="large" style="font-size: 20px;" @click="handleDelete(row)">删除</el-button>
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

  <el-dialog v-model="dialogVisible" :title="dialogTitle" class="uniform-dialog" width="500px">
    <el-form :model="formData" :rules="rules" ref="formRef" label-width="80px">
      <el-form-item label="车牌号" prop="plateNumber">
        <el-input v-model="formData.plateNumber" />
      </el-form-item>
      <el-form-item label="品牌" prop="brand">
        <el-input v-model="formData.brand" />
      </el-form-item>
      <el-form-item label="型号" prop="model">
        <el-input v-model="formData.model" />
      </el-form-item>
      <el-form-item label="颜色" prop="color">
        <el-input v-model="formData.color" />
      </el-form-item>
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
      <el-form-item label="备注" prop="remark">
        <el-input v-model="formData.remark" type="textarea" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useRouter } from 'vue-router'
import { getVehiclePage, createVehicle, updateVehicle, deleteVehicle } from '@/api/vehicle'
import { getCustomerPage } from '@/api/customer'

const userStore = useUserStore()
const router = useRouter()

const keyword = ref('')
const tableData = ref([])
const customers = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const dialogVisible = ref(false)
const dialogTitle = ref('')
const formData = ref({})
const submitting = ref(false)
const formRef = ref()
const isEdit = ref(false)

const rules = {
  plateNumber: [{ required: true, message: '请输入车牌号', trigger: 'blur' }],
  customerId: [{ required: true, message: '请选择客户', trigger: 'change' }]
}

const loadData = async () => {
  try {
    const res = await getVehiclePage({
      current: currentPage.value,
      size: pageSize.value,
      keyword: keyword.value
    })
    tableData.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    console.error(error)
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

const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增车辆'
  formData.value = {}
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  dialogTitle.value = '编辑车辆'
  formData.value = { ...row }
  dialogVisible.value = true
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该车辆吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteVehicle(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
  }
}

const handleViewOrders = (row) => {
  // 显示通知
  ElMessage.info(`正在查看车牌：${row.plateNumber} 的订单`)

  // 跳转到订单页面，并携带车辆ID和车牌号参数
  router.push({
    path: '/orders',
    query: {
      vehicleId: row.id,
      plateNumber: row.plateNumber
    }
  })
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        if (isEdit.value) {
          await updateVehicle(formData.value)
          ElMessage.success('更新成功')
        } else {
          await createVehicle(formData.value)
          ElMessage.success('创建成功')
        }
        dialogVisible.value = false
        loadData()
      } catch (error) {
        console.error(error)
      } finally {
        submitting.value = false
      }
    }
  })
}

loadData()
loadCustomers()
</script>

<style scoped>
.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

/* 调整表格主体（数据行）字体 */
:deep(.el-table__body td) {
  font-size: 20px;
}

/* 搜索框 */
.search-bar :deep(.el-input__wrapper) {
  font-size: 18px;   /* 调整输入框内文字大小 */
  height: 40px;      /* 可选：增加输入框高度，让整体更协调 */
}
.search-bar :deep(.el-input__inner) {
  font-size: 18px;   /* 直接控制输入文字大小 */

  /* 新增：让内层输入框完全透明，不产生任何边框/背景 */
  border: none !important;
  background: transparent !important;
  box-shadow: none !important;
  outline: none !important;
  height: 40px;                 /* 与 wrapper 高度一致 */
  line-height: 40px;
  width: 100%;
  padding: 0;
}
.search-bar :deep(.el-input-group__append) {
  font-size: 18px;   /* 如果希望按钮内的图标也变大 */
}
/* 搜索框 */

/* 修改新增车辆按钮的字体 */
.header-content :deep(.el-button) {
  font-size: 18px;   /* 原默认约14px，可按需调整 */
}

/* 让表格所有单元格数据行内容水平居中，表头不影响 */
:deep(.el-table .cell) {
  text-align: center;
}

.search-bar {
  margin-bottom: 20px;
}
</style>