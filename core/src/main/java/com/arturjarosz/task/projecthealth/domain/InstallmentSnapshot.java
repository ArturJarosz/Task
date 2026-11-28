package com.arturjarosz.task.projecthealth.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * An installment of a project; its stage is empty for a deposit.
 */
public record InstallmentSnapshot(long id, StageSnapshot stage, boolean paid, LocalDate dueDate, BigDecimal amount) {
}
