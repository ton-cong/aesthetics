package com.example.aesthetics.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    @GetMapping({"/", "/products"})
    String home() { return "index"; }

    @GetMapping("/products/{id}")
    String productDetail() { return "product-detail"; }

    @GetMapping("/admin/login")
    String adminLogin() { return "admin-login"; }

    @GetMapping({"/admin", "/admin/dashboard"})
    String adminDashboard() { return "admin-dashboard"; }
}
