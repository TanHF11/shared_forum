package com.sharedforum.controller;

import com.sharedforum.common.Result;
import com.sharedforum.service.AnnouncementService;
import com.sharedforum.vo.AnnouncementVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 公告公开接口。
 */
@Tag(name = "公告", description = "公告浏览")
@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @Operation(summary = "公告列表")
    @GetMapping
    public Result<List<AnnouncementVO>> list() {
        return Result.success(announcementService.publicList());
    }
}
