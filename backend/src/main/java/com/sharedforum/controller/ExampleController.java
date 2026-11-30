package com.sharedforum.controller;

import com.sharedforum.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 示例 Controller，用于验证项目骨架是否连通。
 * 不包含任何业务表相关逻辑。
 */
@Tag(name = "示例", description = "骨架连通性验证")
@RestController
@RequestMapping("/api/example")
public class ExampleController {

    @Operation(summary = "连通性测试", description = "返回 Result.success(\"ok\")")
    @GetMapping("/ping")
    public Result<String> ping() {
        return Result.success("ok");
    }
}
