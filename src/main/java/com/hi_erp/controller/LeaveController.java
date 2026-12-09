package com.hi_erp.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/leaves")
public class LeaveController {

    @GetMapping("/apply")
    public String apply() {
        return "leaves/apply";
    }

    @GetMapping("/approvals")
    public String approvals() {
        return "leaves/approvals";
    }
}
