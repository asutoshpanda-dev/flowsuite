package com.flowsuite.flowsuite.dto;

import java.time.LocalDate;

// Send null to clear the due date.
public record ChangeDueDateRequest(LocalDate dueDate) {
}
