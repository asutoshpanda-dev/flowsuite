package com.flowsuite.flowsuite.dto;

import java.time.LocalDateTime;

public record MemberResponse(Long membershipId, Long userId, String email, String fullName,
                             String role, LocalDateTime joinedAt) {
}