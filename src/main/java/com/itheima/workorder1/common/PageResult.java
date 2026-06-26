package com.itheima.workorder1.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 分页响应封装
 *
 * @param <T> 数据类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    /** 当前页码（0-based） */
    private Integer page;
    /** 每页大小 */
    private Integer size;
    /** 总记录数 */
    private Long total;
    /** 总页数 */
    private Integer totalPages;
    /** 数据列表 */
    private List<T> records;

    /**
     * 从 Spring Data Page 对象构建
     */
    public static <T> PageResult<T> of(Page<T> page) {
        return new PageResult<>(
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.getContent()
        );
    }
}
