package com.flowsuite.flowsuite.dto;

import java.time.LocalDateTime;

public record InvitationCreatedResponse(Long invitationId, String email, String role,
                                        LocalDateTime expiresAt, String inviteLink) {
}