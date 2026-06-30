<template>
  <el-card>
    <template #header>
      <div class="header-content">
        <span style="font-size: 22px; font-weight: bold;">员工管理</span>
        <!-- 超级管理员不显示新增按钮 -->
        <el-button v-if="!isSuperUser" type="primary" size="large" @click="handleAdd">
          <el-icon><Plus /></el-icon>
          新增员工
        </el-button>
      </div>
    </template>

    <div class="search-bar">
      <el-input v-model="keyword" placeholder="搜索用户名、姓名或电话" clearable @clear="loadData" style="width: 300px">
        <template #append>
          <el-button icon="Search" @click="loadData" />
        </template>
      </el-input>
    </div>

    <el-table :data="tableData" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="storeId" label="门店ID" width="100" v-if="isSuperUser" />
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="name" label="姓名" />
      <el-table-column prop="phone" label="电话" />
      <el-table-column prop="role" label="角色">
        <template #default="{ row }">
          {{ getRoleName(row.role) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="operations" label="操作" width="420" >
        <template #default="{ row }">
          <!-- 超级管理员只显示重置密码按钮 -->
          <template v-if="isSuperUser">
            <el-button type="warning" size="large" style="font-size: 20px;" @click="handleResetPassword(row)">重置密码</el-button>
          </template>

          <!-- 普通用户的操作按钮 -->
          <template v-else>
            <!-- OWNER角色显示编辑和订单按钮 -->
            <template v-if="row.role === 'OWNER'">
              <el-button type="primary" size="large" style="font-size: 20px;" @click="handleEdit(row)">编辑</el-button>
              <el-button type="success" size="large" style="font-size: 20px;" @click="handleTechOrders(row)">订单</el-button>
            </template>

            <!-- TECH角色显示订单、编辑、删除按钮 -->
            <template v-else-if="row.role === 'TECH'">
              <el-button type="primary" size="large" style="font-size: 20px;" @click="handleEdit(row)">编辑</el-button>
              <el-button type="danger" size="large" style="font-size: 20px;" @click="handleDelete(row)">删除</el-button>
              <el-button type="success" size="large" style="font-size: 20px;" @click="handleTechOrders(row)">订单</el-button>
              <!-- 店长可以重置员工密码 -->
              <el-button v-if="canResetPassword(row)" type="warning" size="large" style="font-size: 20px;" @click="handleResetPassword(row)">重置密码</el-button>
            </template>

            <!-- RECEPTION和FINANCE角色显示编辑、删除按钮 -->
            <template v-else>
              <el-button type="primary" size="large" style="font-size: 20px;" @click="handleEdit(row)">编辑</el-button>
              <el-button type="danger" size="large" style="font-size: 20px;" @click="handleDelete(row)">删除</el-button>
              <!-- 店长可以重置员工密码 -->
              <el-button v-if="canResetPassword(row)" type="warning" size="large" style="font-size: 20px;" @click="handleResetPassword(row)">重置密码</el-button>
            </template>
          </template>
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
      <el-form-item label="用户名" prop="username">
        <el-input v-model="formData.username" :disabled="isEdit" />
      </el-form-item>
      <el-form-item label="密码" prop="password" v-if="!isEdit">
        <el-input v-model="formData.password" type="password" />
      </el-form-item>
      <el-form-item label="姓名" prop="name">
        <el-input v-model="formData.name" />
      </el-form-item>
      <el-form-item label="电话" prop="phone">
        <el-input v-model="formData.phone" />
      </el-form-item>

      <el-form-item label="角色" prop="role">
        <el-select v-model="formData.role" placeholder="请选择角色" :disabled="isEdit && formData.id == userStore.userId">
          <el-option label="店长" value="OWNER" />
          <el-option label="技师" value="TECH" />
          <el-option label="前台" value="RECEPTION" />
          <el-option label="财务" value="FINANCE" />
        </el-select>
      </el-form-item>

      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="formData.status">
          <el-radio :label="1">启用</el-radio>
          <el-radio :label="0">禁用</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useRouter } from 'vue-router'
import { getAccountPage, createAccount, updateAccount, deleteAccount, resetAccountPassword } from '@/api/account'

const userStore = useUserStore()
const router = useRouter()
const keyword = ref('')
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
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

const getRoleName = (role) => {
  const map = {
    'OWNER': '店长',
    'TECH': '技师',
    'RECEPTION': '前台',
    'FINANCE': '财务'
  }
  return map[role] || role
}

// 判断是否是超级管理员
const isSuperUser = computed(() => {
  return userStore.userId === 999999
})

// 判断是否可以重置某员工的密码
const canResetPassword = (row) => {
  // 超级管理员不能重置非店长的密码
  if (isSuperUser.value) {
    return false
  }
  // 只有店长可以重置密码
  if (userStore.role !== 'OWNER') {
    return false
  }
  // 不能重置自己的密码
  if (row.id === userStore.userId) {
    return false
  }
  // 不能重置其他店长的密码
  if (row.role === 'OWNER') {
    return false
  }
  return true
}

const loadData = async () => {
  try {
    const params = {
      current: currentPage.value,
      size: pageSize.value,
      keyword: keyword.value
    }
    // 非超级管理员才传递storeId
    if (!isSuperUser.value) {
      params.storeId = userStore.storeId
    }
    const res = await getAccountPage(params)
    tableData.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    console.error(error)
  }
}

const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增员工'
  formData.value = { storeId: userStore.storeId, status: 1 }
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  dialogTitle.value = '编辑员工'
  formData.value = { ...row }
  dialogVisible.value = true
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该员工吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteAccount(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
  }
}

const handleTechOrders = (row) => {
  // 无论是 TECH 还是 OWNER 角色，都传递技师ID和姓名
  router.push({
    path: '/orders',
    query: {
      technicianId: row.id,
      technicianName: row.name
    }
  })
}

const handleResetPassword = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要将 ${row.name} 的密码重置为 1234 吗？`,
      '重置密码确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    await resetAccountPassword(row.id)
    ElMessage.success('密码重置成功，新密码为1234')
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return

  // ✅如果正在编辑自己，且角色被修改了，拦截
  if (isEdit.value && formData.value.id === userStore.userId) {
    // 获取原始数据中的角色（从 tableData 中找）
    const originalRow = tableData.value.find(r => r.id === formData.value.id)
    if (originalRow && originalRow.role !== formData.value.role) {
      ElMessage.error('不能修改自己的角色')
      return  // 拦截提交
    }
  }
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        if (isEdit.value) {
          await updateAccount(formData.value)
          ElMessage.success('更新成功')
        } else {
          await createAccount(formData.value)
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

:deep(.el-tag) {
  font-size: 18px;   /* 与表格字体一致，也可以更大 */
  /* 可选：同时调整 tag 的内边距，使整体协调 */
  padding: 0 8px;
  height: 32px;
  line-height: 30px;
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

/* 修改新增员工按钮的字体 */
.header-content :deep(.el-button) {
  font-size: 18px;   /* 原默认约14px，可按需调整 */
}

/* 让表格所有单元格数据行内容水平居中，表头不影响 */
:deep(.el-table .cell) {
  text-align: center;
}
/* 操作栏单元格强制左对齐 */
:deep(.el-table .cell:has(.el-button)) {
  text-align: left;
}

.search-bar {
  margin-bottom: 20px;
}
</style>
