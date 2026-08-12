<template>
  <router-view />
</template>

<script setup>
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  margin: 0;
  padding: 0;
  min-height: 100vh;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%);
  font-family: 'Segoe UI', 'Microsoft YaHei', sans-serif;
}

/* 全局弹窗统一风格（适用于所有加了 uniform-dialog 类的 el-dialog） */
/* 订单详情，新建订单， */
.uniform-dialog {
  font-size: 18px;          /* 基础字号 */
}

.uniform-dialog .el-dialog__body {
  padding: 20px 24px;
}

/* 表单 */
.uniform-dialog .el-form-item__label {
  font-size: 16px;
  font-weight: 500;
}
.uniform-dialog .el-form-item__content {
  font-size: 16px;
}
.uniform-dialog .el-input__inner,
.uniform-dialog .el-textarea__inner,
.uniform-dialog .el-select .el-input__inner {
  font-size: 16px;
}
.uniform-dialog .el-input-number .el-input__inner {
  font-size: 16px;
}
.uniform-dialog .el-select-dropdown__item {
  font-size: 16px;
}

/* 描述列表（详情弹窗用） */
.uniform-dialog .el-descriptions__label,
.uniform-dialog .el-descriptions__content {
  font-size: 18px !important;
}
.uniform-dialog .el-descriptions {
  font-size: 16px;
}

/* 弹窗内的表格（el-table 和自定义表格） */
.uniform-dialog .el-table td,
.uniform-dialog .el-table th {
  font-size: 18px;
}
.uniform-dialog table.custom-services-table,
.uniform-dialog table.custom-parts-table {
  font-size: 16px;
}
.uniform-dialog table.custom-services-table th,
.uniform-dialog table.custom-parts-table td,
.uniform-dialog table.custom-parts-table th,
.uniform-dialog table.custom-parts-table td {
  font-size: 16px;
  padding: 8px;
}

/* 弹窗内所有按钮 */
.uniform-dialog .el-button {
  font-size: 16px;
}
.uniform-dialog .el-button--primary,
.uniform-dialog .el-button--danger,
.uniform-dialog .el-button--success,
.uniform-dialog .el-button--warning {
  font-size: 16px;
}
.uniform-dialog .el-button--small {
  font-size: 16px;
}

/* 弹窗内的分割线文字 */
.uniform-dialog .el-divider .el-divider__text {
  font-size: 18px;   /* 根据需要调整，如 18px 或 20px */
}
/*  */

/* 数据为空 */
.el-table__empty-text {
  font-size: 20px;   /* 调整为需要的字号 */
}
</style>
