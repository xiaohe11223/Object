package com.repair.utils.excel;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Excel导出工具类
 */
public class ExcelExportUtil {

    private static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";

    /**
     * 导出Excel文件
     * 真正生成Excel文件，并把它写回浏览器
     *
     */
    //从当前请求中拿到 HttpServletResponse 对象，设置响应头，浏览器就会弹出一个下载框
    public static <T> void export(String fileName, String sheetName, List<T> dataList, Class<T> clazz) {
        HttpServletResponse response = getResponse();
        if (response == null) {
            throw new RuntimeException("无法获取HttpServletResponse");
        }

        try {
            // 设置响应头
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());

            // 处理中文文件名
            String encodedFileName = URLEncoder.encode(fileName + "_" + getCurrentTime() + ".xlsx", StandardCharsets.UTF_8);
            response.setHeader("Content-disposition", "attachment;filename=" + encodedFileName);

            // 创建EasyExcel写入器
            try (ExcelWriter excelWriter = EasyExcel.write(response.getOutputStream(), clazz).build()) {
                WriteSheet writeSheet = EasyExcel.writerSheet(sheetName).build();

                // 写入数据
                if (dataList != null && !dataList.isEmpty()) {
                    excelWriter.write(dataList, writeSheet);
                }
            }

        } catch (IOException e) {
            throw new RuntimeException("Excel导出失败", e);
        }
    }

    /**
     * 获取当前时间字符串
     */
    private static String getCurrentTime() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    }

    /**
     * 获取HttpServletResponse
     */
    private static HttpServletResponse getResponse() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getResponse() : null;
    }
}