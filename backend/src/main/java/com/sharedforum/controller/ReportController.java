package com.sharedforum.controller;

import com.sharedforum.common.Result;
import com.sharedforum.dto.ReportCreateRequest;
import com.sharedforum.service.ReportService;
import com.sharedforum.vo.ReportVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 举报接口。
 */
@Tag(name = "举报", description = "提交举报")
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(summary = "举报帖子或回帖")
    @PostMapping
    public Result<ReportVO> create(@RequestBody @Valid ReportCreateRequest request) {
        return Result.success(reportService.create(request));
    }
}
