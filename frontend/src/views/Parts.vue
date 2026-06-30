<template>
  <el-card>
    <template #header>
      <div class="header-content">
        <span style="font-size: 22px; font-weight: bold;">配件管理</span>
        <div class="button-container">
          <el-button v-if="userStore && userStore.role === 'OWNER'" type="primary" size="large" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新增配件
          </el-button>
          <el-button type="success" size="large" @click="handleExport" :loading="exporting">
            <el-icon><Download /></el-icon>
            导出Excel
          </el-button>
        </div>
      </div>
    </template>

    <div class="search-bar">
      <el-input v-model="keyword" placeholder="搜索配件名称或规格" clearable @clear="loadData" style="width: 300px">
        <template #append>
          <el-button icon="Search" @click="loadData" />
        </template>
      </el-input>
    </div>

    <el-table :data="tableData" border stripe style="font-size: 18px;">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="配件名称" width="200" />
      <el-table-column prop="specification" label="规格" min-width="180" />
      <el-table-column prop="price" label="销售价" width="130">
        <template #default="{ row }">
          ¥{{ row.price }}
        </template>
      </el-table-column>
      <el-table-column prop="costPrice" label="成本价" width="130">
        <template #default="{ row }">
          ¥{{ row.costPrice }}
        </template>
      </el-table-column>
      <el-table-column prop="stock" label="库存" width="130">
        <template #default="{ row }">
          <el-tag :type="row.stock > 10 ? 'success' : 'warning'">
            {{ row.stock }}
          </el-tag>
        </template>
      </el-table-column>
      <!-- 根据用户角色显示操作列 -->
      <el-table-column
        v-if="userStore.role === 'OWNER'"
        prop="operations"
        label="操作"
        width="300"
      >
        <template #default="{ row }">
          <el-button type="primary" size="large" style="font-size: 20px; margin-right: 8px;" @click="handleEdit(row)">编辑</el-button>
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

  <el-dialog v-model="dialogVisible" :title="dialogTitle" class="uniform-dialog" width="600px">
    <el-form :model="formData" :rules="rules" ref="formRef" label-width="100px">
      <el-form-item label="配件名称" prop="name">
        <el-input v-model="formData.name" />
      </el-form-item>
      <el-form-item label="规格" prop="specification">
        <el-input v-model="formData.specification" />
      </el-form-item>
      <el-form-item label="销售价格" prop="price">
        <el-input-number v-model="formData.price" :min="0" :precision="2" />
      </el-form-item>
      <el-form-item label="成本价格" prop="costPrice">
        <el-input-number v-model="formData.costPrice" :min="0" :precision="2" />
      </el-form-item>
      <el-form-item v-if="!isEdit" label="初始库存" prop="stock">
        <el-input-number v-model="formData.stock" :min="0" />
      </el-form-item>
      <el-form-item v-if="isEdit" label="当前库存">
        <el-tag :type="formData.stock > 10 ? 'success' : 'warning'">
          {{ formData.stock }}
        </el-tag>
      </el-form-item>
      <el-form-item label="最低库存" prop="minStock">
        <el-input-number v-model="formData.minStock" :min="0" />
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input v-model="formData.remark" type="textarea" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button v-if="isEdit" type="success" @click="handleInbound" :loading="submitting">入库</el-button>
      <el-button v-if="isEdit" type="warning" @click="handleOutbound" :loading="submitting">出库</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="stockDialogVisible" :title="stockDialogTitle" width="400px">
    <el-form :model="stockFormData" :rules="stockRules" ref="stockFormRef" label-width="100px">
      <el-form-item label="数量" prop="quantity">
        <el-input-number v-model="stockFormData.quantity" :min="1" />
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input v-model="stockFormData.remark" type="textarea" :rows="2" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="stockDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleStockSubmit" :loading="submitting">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getPartPage, createPart, updatePart, deletePart, inboundPart, outboundPart, exportParts } from '@/api/part'

const userStore = useUserStore()
const keyword = ref('')
const tableData = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const dialogVisible = ref(false)
const dialogTitle = ref('')
const formData = ref({})
const submitting = ref(false)
const exporting = ref(false)
const formRef = ref()
const isEdit = ref(false)

const stockDialogVisible = ref(false)
const stockDialogTitle = ref('')
const stockFormData = ref({ quantity: 1, remark: '' })
const stockFormRef = ref()
const stockOperationType = ref('')

const rules = {
  name: [{ required: true, message: '请输入配件名称', trigger: 'blur' }],
  price: [{ required: true, message: '请输入销售价格', trigger: 'blur' }],
  costPrice: [{ required: true, message: '请输入成本价格', trigger: 'blur' }],
  stock: [{ required: true, message: '请输入库存数量', trigger: 'blur' }],
  minStock: [{ required: true, message: '请输入最低库存', trigger: 'blur' }]
}

const stockRules = {
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }]
}

const loadData = async () => {
  try {
    const res = await getPartPage({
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
  dialogTitle.value = '新增配件'
  formData.value = {
    storeId: userStore.storeId,
    price: 0,
    costPrice: 0,
    stock: 0,
    minStock: 0
  }
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  dialogTitle.value = '编辑配件'
  formData.value = {
    ...row,
    // 确保minStock字段存在，避免undefined问题
    minStock: row.minStock || 0
  }
  dialogVisible.value = true
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该配件吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deletePart(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        if (isEdit.value) {
          // 编辑时不更新库存，只更新其他字段
          const { stock, ...updateData } = formData.value
          await updatePart(updateData)
          ElMessage.success('更新成功')
        } else {
          await createPart(formData.value)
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

const handleInbound = () => {
  stockOperationType.value = 'inbound'
  stockDialogTitle.value = '配件入库'
  stockFormData.value = { quantity: 1, remark: '' }
  stockDialogVisible.value = true
}

const handleOutbound = () => {
  stockOperationType.value = 'outbound'
  stockDialogTitle.value = '配件出库'
  stockFormData.value = { quantity: 1, remark: '' }
  stockDialogVisible.value = true
}

const handleStockSubmit = async () => {
  if (!stockFormRef.value) return
  await stockFormRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        const data = {
          partId: formData.value.id,
          quantity: stockFormData.value.quantity,
          remark: stockFormData.value.remark
        }

        if (stockOperationType.value === 'inbound') {
          await inboundPart(data)
          ElMessage.success('入库成功')
        } else if (stockOperationType.value === 'outbound') {
          await outboundPart(data)
          ElMessage.success('出库成功')
        }

        stockDialogVisible.value = false
        dialogVisible.value = false
        loadData()
      } finally {
        submitting.value = false
      }
    }
  })
}

const handleExport = async () => {
  exporting.value = true
  try {
    // 构建查询参数
    const params = new URLSearchParams()
    if (keyword.value) {
      params.append('keyword', keyword.value)
    }

    const response = await exportParts(params.toString())

    // 创建下载链接
    const url = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = url
    // 使用服务器返回的文件名格式
    const contentDisposition = response.headers['content-disposition']
    let fileName = '配件记录.xlsx'
    if (contentDisposition) {
      const filenameMatch = contentDisposition.match(/filename=(.+)/)
      if (filenameMatch) {
        fileName = decodeURIComponent(filenameMatch[1])
      }
    }
    link.setAttribute('download', fileName)
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success('导出成功')
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败：' + (error.response?.data?.message || '网络错误'))
  } finally {
    exporting.value = false
  }
}

loadData()
</script>

<style scoped>
/*头部区域容器*/
.header-content {
  display: flex;              /* 弹性布局，使内部元素横向排列 */
  justify-content: space-between; /* 两端对齐：标题靠左，按钮靠右 */
  align-items: center;       /* 垂直方向居中对齐 */
}

/* 调整表格主体（数据行）字体 */
:deep(.el-table td) {
  font-size: 20px; /* 设置表格内所有数据单元格文字大小为20px */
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
  font-size: 18px;         /* 调整输入框包裹层内文字大小（实际控制输入框文字） */
  height: 40px;            /* 增加输入框高度，让整体更协调 */
}
.search-bar :deep(.el-input__inner) {
  font-size: 18px;         /* 直接控制输入框内文字大小（冗余但确保生效） */
}
.search-bar :deep(.el-input-group__append) {
  font-size: 18px;         /* 输入框后置按钮（如搜索图标）的文字/图标大小 */
}
/* 搜索框 */

/* 修改新增配件、导出按钮的字体 */
.header-content :deep(.el-button) {
  font-size: 18px;         /* 将头部按钮的字体从默认约14px调大到18px */
}

/* 让表格所有单元格数据行内容水平居中，表头不影响 */
:deep(.el-table .cell) {
  text-align: center;
}

.search-bar {
  margin-bottom: 20px;
}
</style>
