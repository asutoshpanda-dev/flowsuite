package com.flowsuite.flowsuite.dto;

public record SubscriptionResponse(
        String planName,
        String status,
        long memberCount,
        int maxMembers,
        int maxProjects
) {
}