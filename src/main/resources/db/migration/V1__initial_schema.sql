
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

CREATE TABLE households (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    created_by BIGINT NOT NULL,
    invite_code VARCHAR(32) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_households_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT chk_households_status CHECK (status IN ('ACTIVE','ARCHIVED'))
);

CREATE TABLE household_members (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    joined_at DATETIME(6),
    UNIQUE (household_id, user_id),
    CONSTRAINT fk_members_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT fk_members_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT chk_members_role CHECK (role IN ('OWNER','ADMIN','MEMBER')),
    CONSTRAINT chk_members_status CHECK (status IN ('INVITED','ACTIVE','LEFT','REMOVED'))
);

CREATE TABLE wallets (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT NOT NULL UNIQUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_wallets_household FOREIGN KEY (household_id) REFERENCES households(id)
);

CREATE TABLE contribution_plans (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_plans_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT fk_plans_member FOREIGN KEY (member_id) REFERENCES household_members(id),
    CONSTRAINT chk_plans_amount CHECK (amount >= 0),
    CONSTRAINT chk_plans_dates CHECK (effective_to IS NULL OR effective_to >= effective_from)
);

CREATE TABLE contribution_obligations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    period_month DATE NOT NULL,
    target_amount DECIMAL(12,2) NOT NULL,
    credited_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    UNIQUE (member_id, period_month),
    CONSTRAINT fk_obligations_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT fk_obligations_member FOREIGN KEY (member_id) REFERENCES household_members(id),
    CONSTRAINT chk_obligations_target CHECK (target_amount >= 0),
    CONSTRAINT chk_obligations_credited CHECK (credited_amount >= 0),
    CONSTRAINT chk_obligations_paid CHECK (paid_amount >= 0),
    CONSTRAINT chk_obligations_status CHECK (status IN ('OPEN','PARTIAL','PAID','WAIVED')),
    CONSTRAINT chk_obligations_total CHECK (credited_amount + paid_amount <= target_amount)
);

CREATE TABLE expense_categories (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT,
    name VARCHAR(80) NOT NULL,
    category_type VARCHAR(20) NOT NULL DEFAULT 'GENERAL',
    CONSTRAINT fk_categories_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT chk_categories_type CHECK (category_type IN ('GENERAL','RECURRING','UTILITY','GROCERY','RENTAL'))
);

CREATE TABLE expenses (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT NOT NULL,
    category_id BIGINT,
    title VARCHAR(180) NOT NULL,
    description TEXT,
    total_amount DECIMAL(12,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    paid_by_member_id BIGINT NOT NULL,
    funding_source VARCHAR(20) NOT NULL,
    personal_treatment VARCHAR(30),
    expense_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL,
    CONSTRAINT fk_expenses_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT fk_expenses_category FOREIGN KEY (category_id) REFERENCES expense_categories(id),
    CONSTRAINT fk_expenses_payer FOREIGN KEY (paid_by_member_id) REFERENCES household_members(id),
    CONSTRAINT fk_expenses_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT chk_expenses_amount CHECK (total_amount > 0),
    CONSTRAINT chk_expenses_funding CHECK (funding_source IN ('POOL','PERSONAL')),
    CONSTRAINT chk_expenses_treatment CHECK (personal_treatment IN ('REIMBURSEMENT','CONTRIBUTION_CREDIT') OR personal_treatment IS NULL),
    CONSTRAINT chk_expenses_status CHECK (status IN ('CONFIRMED','DISPUTED','CANCELLED')),
    CONSTRAINT chk_expenses_treatment_rule CHECK (
        (funding_source = 'POOL' AND personal_treatment IS NULL)
        OR
        (funding_source = 'PERSONAL' AND personal_treatment IS NOT NULL)
    )
);

CREATE TABLE expense_splits (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    expense_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    share_amount DECIMAL(12,2) NOT NULL,
    contribution_credit_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    UNIQUE (expense_id, member_id),
    CONSTRAINT fk_splits_expense FOREIGN KEY (expense_id) REFERENCES expenses(id),
    CONSTRAINT fk_splits_member FOREIGN KEY (member_id) REFERENCES household_members(id),
    CONSTRAINT chk_splits_share CHECK (share_amount >= 0),
    CONSTRAINT chk_splits_credit CHECK (contribution_credit_amount >= 0),
    CONSTRAINT chk_splits_credit_limit CHECK (contribution_credit_amount <= share_amount)
);

CREATE TABLE wallet_transactions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    member_id BIGINT,
    transaction_type VARCHAR(30) NOT NULL,
    direction VARCHAR(10) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    reference_type VARCHAR(40) NOT NULL,
    reference_id BIGINT NOT NULL,
    idempotency_key VARCHAR(100) UNIQUE,
    description VARCHAR(255),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_transactions_wallet FOREIGN KEY (wallet_id) REFERENCES wallets(id),
    CONSTRAINT fk_transactions_member FOREIGN KEY (member_id) REFERENCES household_members(id),
    CONSTRAINT chk_transactions_type CHECK (transaction_type IN ('CONTRIBUTION','POOL_EXPENSE','REFUND','REVERSAL','ADJUSTMENT')),
    CONSTRAINT chk_transactions_direction CHECK (direction IN ('CREDIT','DEBIT')),
    CONSTRAINT chk_transactions_amount CHECK (amount > 0)
);

CREATE TABLE settlements (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT NOT NULL,
    from_member_id BIGINT NOT NULL,
    to_member_id BIGINT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    purpose VARCHAR(30) NOT NULL DEFAULT 'EXPENSE_REPAYMENT',
    status VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED',
    submitted_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    verified_at DATETIME(6),
    CONSTRAINT fk_settlements_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT fk_settlements_from FOREIGN KEY (from_member_id) REFERENCES household_members(id),
    CONSTRAINT fk_settlements_to FOREIGN KEY (to_member_id) REFERENCES household_members(id),
    CONSTRAINT chk_settlements_amount CHECK (amount > 0),
    CONSTRAINT chk_settlements_purpose CHECK (purpose IN ('EXPENSE_REPAYMENT','POOL_CONTRIBUTION','OTHER')),
    CONSTRAINT chk_settlements_status CHECK (status IN ('SUBMITTED','VERIFIED','REJECTED','DISPUTED','CANCELLED')),
    CONSTRAINT chk_settlements_members CHECK (from_member_id <> to_member_id)
);

CREATE TABLE settlement_allocations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    settlement_id BIGINT NOT NULL,
    expense_split_id BIGINT,
    allocated_amount DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_allocations_settlement FOREIGN KEY (settlement_id) REFERENCES settlements(id),
    CONSTRAINT fk_allocations_split FOREIGN KEY (expense_split_id) REFERENCES expense_splits(id),
    CONSTRAINT chk_allocations_amount CHECK (allocated_amount > 0)
);

CREATE TABLE payment_proofs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    settlement_id BIGINT NOT NULL,
    uploaded_by_user_id BIGINT NOT NULL,
    storage_key TEXT NOT NULL,
    original_filename VARCHAR(255),
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    transaction_reference VARCHAR(150),
    uploaded_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_proofs_settlement FOREIGN KEY (settlement_id) REFERENCES settlements(id),
    CONSTRAINT fk_proofs_user FOREIGN KEY (uploaded_by_user_id) REFERENCES users(id),
    CONSTRAINT chk_proofs_size CHECK (file_size_bytes > 0)
);

CREATE TABLE payment_verification_logs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payment_proof_id BIGINT NOT NULL,
    verified_by_user_id BIGINT NOT NULL,
    action VARCHAR(20) NOT NULL,
    remarks TEXT,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_verification_proof FOREIGN KEY (payment_proof_id) REFERENCES payment_proofs(id),
    CONSTRAINT fk_verification_user FOREIGN KEY (verified_by_user_id) REFERENCES users(id),
    CONSTRAINT chk_verification_action CHECK (action IN ('VERIFIED','REJECTED','DISPUTED'))
);

CREATE TABLE recurring_bills (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT NOT NULL,
    title VARCHAR(180) NOT NULL,
    category_id BIGINT,
    expected_amount DECIMAL(12,2),
    amount_type VARCHAR(20) NOT NULL DEFAULT 'FIXED',
    frequency VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    due_day SMALLINT NOT NULL,
    default_funding_source VARCHAR(20) NOT NULL DEFAULT 'POOL',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_recurring_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT fk_recurring_category FOREIGN KEY (category_id) REFERENCES expense_categories(id),
    CONSTRAINT chk_recurring_amount CHECK (expected_amount IS NULL OR expected_amount >= 0),
    CONSTRAINT chk_recurring_amount_type CHECK (amount_type IN ('FIXED','VARIABLE')),
    CONSTRAINT chk_recurring_frequency CHECK (frequency IN ('MONTHLY')),
    CONSTRAINT chk_recurring_due_day CHECK (due_day BETWEEN 1 AND 31),
    CONSTRAINT chk_recurring_funding CHECK (default_funding_source IN ('POOL','PERSONAL'))
);

CREATE TABLE monthly_bills (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    recurring_bill_id BIGINT NOT NULL,
    period_month DATE NOT NULL,
    amount DECIMAL(12,2),
    status VARCHAR(20) NOT NULL DEFAULT 'UPCOMING',
    expense_id BIGINT,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE (recurring_bill_id, period_month),
    CONSTRAINT fk_monthly_recurring FOREIGN KEY (recurring_bill_id) REFERENCES recurring_bills(id),
    CONSTRAINT fk_monthly_expense FOREIGN KEY (expense_id) REFERENCES expenses(id),
    CONSTRAINT chk_monthly_amount CHECK (amount IS NULL OR amount >= 0),
    CONSTRAINT chk_monthly_status CHECK (status IN ('UPCOMING','DUE','PAID','PARTIAL','OVERDUE','CANCELLED'))
);

CREATE TABLE bill_reminders (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    monthly_bill_id BIGINT NOT NULL,
    reminder_at DATETIME(6) NOT NULL,
    reminder_type VARCHAR(20) NOT NULL,
    sent_at DATETIME(6),
    UNIQUE (monthly_bill_id, reminder_type),
    CONSTRAINT fk_reminders_bill FOREIGN KEY (monthly_bill_id) REFERENCES monthly_bills(id),
    CONSTRAINT chk_reminders_type CHECK (reminder_type IN ('THREE_DAYS','ONE_DAY','DUE_DATE','OVERDUE'))
);

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT,
    user_id BIGINT NOT NULL,
    title VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    notification_type VARCHAR(40) NOT NULL,
    reference_type VARCHAR(40),
    reference_id BIGINT,
    read_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_notifications_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE financial_audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    action VARCHAR(80) NOT NULL,
    reference_type VARCHAR(40) NOT NULL,
    reference_id BIGINT NOT NULL,
    details JSON,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_audit_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users(id)
);

CREATE INDEX idx_household_members_household ON household_members(household_id, status);
CREATE INDEX idx_expenses_household_date ON expenses(household_id, expense_date DESC);
CREATE INDEX idx_expense_splits_member ON expense_splits(member_id);
CREATE INDEX idx_wallet_transactions_wallet_date ON wallet_transactions(wallet_id, created_at DESC);
CREATE INDEX idx_settlements_household_status ON settlements(household_id, status);
CREATE INDEX idx_monthly_bills_period ON monthly_bills(period_month, status);
CREATE INDEX idx_notifications_user_unread ON notifications(user_id, read_at);
CREATE INDEX idx_audit_household_date ON financial_audit_logs(household_id, created_at DESC);
