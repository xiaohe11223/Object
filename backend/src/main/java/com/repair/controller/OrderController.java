package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.dto.CreateOrderRequest;
import com.repair.service.OrderService;
import com.repair.utils.excel.ExcelExportUtil;
import com.repair.vo.OrderDetail;
import com.repair.vo.excel.OrderExportVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    //分页查询订单
    @GetMapping("/page")
    public Result<PageResult<OrderDetail>> getPage(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer technicianId,
            @RequestParam(required = false) String customerKeyword,
            @RequestParam(required = false) String plateKeyword,
            @RequestParam(required = false) String timeFilterType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        Page<OrderDetail> page = orderService.getPage(current, size, storeId, status, technicianId, customerKeyword, plateKeyword, timeFilterType, startDate, endDate);
        return Result.success(PageResult.of(page.getTotal(), page.getRecords()));
    }

    //查看订单详情
    @GetMapping("/{id}")
    public Result<OrderDetail> getById(@RequestAttribute(required = false) Integer storeId, @PathVariable Integer id) {
        OrderDetail detail = orderService.getDetail(id, storeId);
        return Result.success(detail);
    }

    //创建订单
    @PostMapping
    public Result<Integer> create(@Valid @RequestBody CreateOrderRequest request, @RequestAttribute(required = false) Integer storeId) {
        if (storeId == null) {
            return Result.error("超级管理员不能直接创建订单");
        }
        Integer orderId = orderService.createOrder(request, storeId);
        return Result.success("创建订单成功", orderId);
    }

    //更新订单状态
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@RequestAttribute(required = false) Integer storeId, @PathVariable Integer id, @RequestBody UpdateStatusRequest request) {
        orderService.updateStatus(id, request.getStatus(), request.getTechnicianId(), storeId);
        return Result.success();
    }

    //删除订单
    @DeleteMapping("/{id}")
    public Result<Void> delete(@RequestAttribute(required = false) Integer storeId, @PathVariable Integer id) {
        orderService.deleteOrder(id, storeId);
        return Result.success();
    }

    //修改订单备注
    @PutMapping("/{id}/remark")
    public Result<Void> updateRemark(@RequestAttribute(required = false) Integer storeId, @PathVariable Integer id, @RequestBody UpdateRemarkRequest request) {
        orderService.updateRemark(id, request.getRemark(), storeId);
        return Result.success();
    }

    /**
     * 负责调度，导出订单记录到Excel
     */
    @GetMapping("/export")
    public void exportOrders(
            //不是前端传的，是后端从登录信息里拿到的当前店铺 ID
            @RequestAttribute(required = false) Integer storeId,
            HttpServletResponse response,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer technicianId,
            @RequestParam(required = false) String customerKeyword,
            @RequestParam(required = false) String plateKeyword,
            @RequestParam(required = false) String timeFilterType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) throws IOException {
        // 获取订单数据
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<OrderDetail> page =
                orderService.getPage(1, Integer.MAX_VALUE, storeId, status, technicianId, customerKeyword, plateKeyword, timeFilterType, startDate, endDate);

        //page.getRecords() 拿到真正订单列表
        List<OrderDetail> orders = page.getRecords();

        // 转换为导出专用对象VO
        List<OrderExportVO> exportData = orders.stream().map(order -> {
            OrderExportVO vo = new OrderExportVO();
            vo.setOrderNumber(String.valueOf(order.getId()));
            vo.setCustomerName(order.getCustomerName());
            vo.setPlateNumber(order.getPlateNumber());
            vo.setTechnicianName(order.getTechnicianName());
            vo.setTotalAmount(order.getTotalAmount() != null ? order.getTotalAmount().toString() : "0");
            vo.setStatus(order.getStatus());
            
            // 设置时间字段
            if (order.getCreatedAt() != null) {
                vo.setCreatedAt(order.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            }
            if (order.getCompletedAt() != null) {
                vo.setCompletedAt(order.getCompletedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            }
            
            vo.setRemark(order.getRemark());
            return vo;
        }).collect(Collectors.toList());

        // 动态生成文件名
        String fileName = "维修订单记录";
        if (StringUtils.isNotBlank(status)) {
            fileName += "_" + status;
        }
        if (StringUtils.isNotBlank(customerKeyword) || StringUtils.isNotBlank(plateKeyword)) {
            fileName += "_搜索";
        }
        if (StringUtils.isNotBlank(timeFilterType)) {
            fileName += "_" + timeFilterType;
            if (StringUtils.isNotBlank(startDate) && StringUtils.isNotBlank(endDate)) {
                fileName += "_" + startDate + "_" + endDate;
            }
        }
        fileName += "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        // 调用导出工具写出 Excel
        ExcelExportUtil.export(fileName, "订单记录", exportData, OrderExportVO.class);
    }

    //DTO，用于接收前端请求体中的状态/技师ID
    public static class UpdateStatusRequest {
        private String status;
        private Integer technicianId;

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public Integer getTechnicianId() {
            return technicianId;
        }

        public void setTechnicianId(Integer technicianId) {
            this.technicianId = technicianId;
        }
    }

    //DTO，用于接收前端请求体中的备注
    public static class UpdateRemarkRequest {
        private String remark;

        public String getRemark() {
            return remark;
        }

        public void setRemark(String remark) {
            this.remark = remark;
        }
    }
}
