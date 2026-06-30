package com.repair.common;

import lombok.Data;
import java.util.List;

/**
 * 分页结果类
 * 自定义类
 */
@Data
public class PageResult<T> {
    private Long total;
    private List<T> records;

    public static <T> PageResult<T> of(Long total, List<T> records) {
        PageResult<T> result = new PageResult<>();
        result.setTotal(total);
        result.setRecords(records);
        return result;
    }
}
