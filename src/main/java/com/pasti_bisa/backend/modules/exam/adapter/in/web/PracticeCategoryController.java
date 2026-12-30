package com.pasti_bisa.backend.modules.exam.adapter.in.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.pasti_bisa.backend.modules.exam.application.PracticeCategoryService;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.PracticeCategoriesResponse;

@RestController
@RequestMapping("/api/v1/practice/categories")
@PreAuthorize("hasRole('CUSTOMER')")
public class PracticeCategoryController {
    private final PracticeCategoryService service;

    public PracticeCategoryController(PracticeCategoryService service) {
        this.service = service;
    }

    @GetMapping
    public PracticeCategoriesResponse categories(Authentication auth) {
        return service.categories(auth.getName());
    }
}
