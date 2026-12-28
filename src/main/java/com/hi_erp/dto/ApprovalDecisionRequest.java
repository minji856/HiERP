package com.hi_erp.dto;

import jakarta.validation.constraints.Size;

public record ApprovalDecisionRequest(@Size(max = 200) String comment) {}