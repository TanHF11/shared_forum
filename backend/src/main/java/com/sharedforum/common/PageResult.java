package com.sharedforum.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 分页响应结构，字段与《接口文档》1.4 节保持一致。
 *
 * <p>Service 层可直接使用 MyBatis-Plus 的 {@link IPage} 构造：
 * {@code PageResult.of(page)}。</p>
 *
 * @param <T> 列表元素类型
 */
@Schema(description = "分页响应")
public record PageResult<T>(
        @Schema(description = "当前页数据") List<T> records,
        @Schema(description = "总记录数", example = "128") long total,
        @Schema(description = "当前页码，从 1 开始", example = "1") long page,
        @Schema(description = "每页条数", example = "10") long size,
        @Schema(description = "总页数", example = "13") long pages
) {

    public static <T> PageResult<T> of(IPage<T> page) {
        return new PageResult<>(
                page.getRecords(),
                page.getTotal(),
                page.getCurrent(),
                page.getSize(),
                page.getPages()
        );
    }
}
