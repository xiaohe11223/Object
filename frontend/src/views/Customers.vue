<template>
  <el-card>
    <template #header>
      <div class="header-content">
        <span style="font-size: 22px; font-weight: bold;">客户管理</span>
        <el-button type="primary" size="large" @click="handleAdd">
          <el-icon><Plus /></el-icon>
          新增客户
        </el-button>
      </div>
    </template>

    <div class="search-bar">
      <el-input v-model="keyword" placeholder="搜索客户姓名或电话" clearable @clear="loadData" style="width: 300px" >
        <template #append>
          <el-button icon="Search" @click="loadData" />
        </template>
      </el-input>
    </div>

    <el-table :data="tableData" border stripe style="font-size: 18px;">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="客户姓名" width="180" />
      <el-table-column prop="phone" label="联系电话" width="220" />
      <el-table-column prop="remark" label="备注" min-width="250" />
      <el-table-column prop="operations" label="操作" width="400">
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
    <el-form :model="formData" :rules="rules" ref="formRef" label-width="90px">
      <el-form-item label="客户姓名" prop="name">
        <el-input v-model="formData.name" />
      </el-form-item>
      <el-form-item label="联系电话" prop="phone">
        <el-input v-model="formData.phone" />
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
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useRouter, useRoute } from 'vue-router'
import { getCustomerPage, createCustomer, updateCustomer, deleteCustomer } from '@/api/customer'

const userStore = useUserStore()
const router = useRouter()
const route = useRoute()
const keyword = ref('')
const customerFilter = ref('')  // 用于存储客户筛选条件
const tableData = ref([])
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
  name: [{ required: true, message: '请输入客户姓名', trigger: 'blur' }]
}

const loadData = async () => {
  try {
    const res = await getCustomerPage({
      current: currentPage.value,
      size: pageSize.value,
      storeId: userStore.storeId,
      keyword: keyword.value
    })
    tableData.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    console.error(error)
  }
}

const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增客户'
  formData.value = { storeId: userStore.storeId }
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  dialogTitle.value = '编辑客户'
  formData.value = { ...row }
  dialogVisible.value = true
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该客户吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteCustomer(row.id)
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
  ElMessage.info(`正在查看客户：${row.name} 的订单`)

  // 跳转到订单页面，并携带客户ID和客户姓名参数
  router.push({
    path: '/orders',
    query: {
      customerId: row.id,
      customerName: row.name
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
          await updateCustomer(formData.value)
          ElMessage.success('更新成功')
        } else {
          await createCustomer(formData.value)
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
}
.search-bar :deep(.el-input-group__append) {
  font-size: 18px;   /* 如果希望按钮内的图标也变大 */
}
/* 搜索框 */

/* 修改新增客户按钮的字体 */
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