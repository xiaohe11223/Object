import request from '@/utils/request'

export function getFinancePage(params) {
  return request({
    url: '/finance/records/page',
    method: 'get',
    params
  })
}

export function addIncome(data) {
  return request({
    url: '/finance/income',
    method: 'post',
    data
  })
}

export function addExpense(data) {
  return request({
    url: '/finance/expense',
    method: 'post',
    data
  })
}

export function getFinanceSummary(params) {
  return request({
    url: '/finance/summary',
    method: 'get',
    params
  })
}

export function getTodayRevenue(params) {
  return request({
    url: '/finance/today-revenue',
    method: 'get',
    params
  })
}

export function getMonthRevenue(params) {
  return request({
    url: '/finance/month-revenue',
    method: 'get',
    params
  })
}

export function getIncomeChartData(params) {
  return request({
    url: '/finance/income-chart',
    method: 'get',
    params
  })
}

export function getExpenseChartData(params) {
  return request({
    url: '/finance/expense-chart',
    method: 'get',
    params
  })
}
