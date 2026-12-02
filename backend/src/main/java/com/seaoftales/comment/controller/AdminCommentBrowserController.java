package com.seaoftales.comment.controller;

import com.seaoftales.comment.dto.AdminCommentBrowserDtos;
import com.seaoftales.comment.service.AdminCommentBrowserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/comments")
public class AdminCommentBrowserController {
    private final AdminCommentBrowserService comments;

    public AdminCommentBrowserController(AdminCommentBrowserService comments) { this.comments = comments; }

    @GetMapping
    public AdminCommentBrowserDtos.PageResponse list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return comments.list(page, size);
    }
}
