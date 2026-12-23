-- ============================================================================
-- DanhTech Store — Database Schema Script (SQL Server)
-- Sinh vien: Vo Cong Danh | MSSV: 24110010 | Bai tap Tuan 11 (LTWs11)
-- ============================================================================

IF DB_ID(N'DanhTech_LTWs11_24110010') IS NULL
BEGIN
    CREATE DATABASE [DanhTech_LTWs11_24110010];
END
GO

USE [DanhTech_LTWs11_24110010];
GO

-- 1. Bang vai tro (dt_roles)
IF OBJECT_ID(N'dbo.dt_roles', N'U') IS NULL
CREATE TABLE dbo.dt_roles (
    role_id   BIGINT IDENTITY(1,1) PRIMARY KEY,
    role_code VARCHAR(30) NOT NULL UNIQUE
);

-- 2. Bang tai khoan nguoi dung (dt_accounts)
IF OBJECT_ID(N'dbo.dt_accounts', N'U') IS NULL
CREATE TABLE dbo.dt_accounts (
    account_id    BIGINT IDENTITY(1,1) PRIMARY KEY,
    login_name    VARCHAR(50)   NOT NULL UNIQUE,
    email_addr    VARCHAR(150)  NOT NULL UNIQUE,
    password_hash VARCHAR(255)  NOT NULL,
    display_name  NVARCHAR(500) NULL,
    avatar_url    VARCHAR(500)  NULL,
    is_active     BIT           NOT NULL DEFAULT 1,
    registered_at DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    role_id       BIGINT        NOT NULL,
    CONSTRAINT fk_dt_accounts_role FOREIGN KEY (role_id) REFERENCES dbo.dt_roles(role_id)
);

-- 3. Bang quan ly Nimbus JWT Access/Refresh Token (dt_jwt_tokens)
IF OBJECT_ID(N'dbo.dt_jwt_tokens', N'U') IS NULL
CREATE TABLE dbo.dt_jwt_tokens (
    token_id   BIGINT IDENTITY(1,1) PRIMARY KEY,
    jwt_id     VARCHAR(100)  NOT NULL UNIQUE,
    raw_token  VARCHAR(1500) NOT NULL,
    token_kind VARCHAR(20)   NOT NULL,
    is_revoked BIT           NOT NULL DEFAULT 0,
    is_expired BIT           NOT NULL DEFAULT 0,
    expires_at DATETIME2     NOT NULL,
    issued_at  DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    account_id BIGINT        NOT NULL,
    CONSTRAINT fk_dt_jwt_account FOREIGN KEY (account_id) REFERENCES dbo.dt_accounts(account_id) ON DELETE CASCADE
);

-- 4. Bang nhom san pham (dt_product_groups)
IF OBJECT_ID(N'dbo.dt_product_groups', N'U') IS NULL
CREATE TABLE dbo.dt_product_groups (
    group_id   BIGINT IDENTITY(1,1) PRIMARY KEY,
    group_name NVARCHAR(150) NOT NULL,
    group_slug VARCHAR(160)  NOT NULL UNIQUE,
    summary    NVARCHAR(600) NULL,
    badge_icon NVARCHAR(40)  NULL,
    created_at DATETIME2     NOT NULL DEFAULT SYSDATETIME()
);

-- 5. Bang danh muc san pham (dt_catalog_items)
IF OBJECT_ID(N'dbo.dt_catalog_items', N'U') IS NULL
CREATE TABLE dbo.dt_catalog_items (
    item_id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    item_name        NVARCHAR(500)  NOT NULL,
    sku_code         VARCHAR(64)    NULL,
    item_desc        NVARCHAR(2000) NULL,
    unit_price       DECIMAL(18,2)  NOT NULL CHECK (unit_price >= 0),
    qty_in_stock     INT            NULL DEFAULT 10 CHECK (qty_in_stock >= 0),
    cover_image      VARCHAR(500)   NULL,
    group_id         BIGINT         NULL,
    owner_account_id BIGINT         NOT NULL,
    published_at     DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT fk_dt_items_group FOREIGN KEY (group_id) REFERENCES dbo.dt_product_groups(group_id),
    CONSTRAINT fk_dt_items_owner FOREIGN KEY (owner_account_id) REFERENCES dbo.dt_accounts(account_id)
);

-- 6. Bang gio hang theo tai khoan (dt_basket_lines)
IF OBJECT_ID(N'dbo.dt_basket_lines', N'U') IS NULL
CREATE TABLE dbo.dt_basket_lines (
    line_id    BIGINT IDENTITY(1,1) PRIMARY KEY,
    account_id BIGINT    NOT NULL,
    item_id    BIGINT    NOT NULL,
    qty        INT       NOT NULL DEFAULT 1 CHECK (qty > 0),
    added_at   DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT uk_dt_basket_account_item UNIQUE (account_id, item_id),
    CONSTRAINT fk_dt_basket_account FOREIGN KEY (account_id) REFERENCES dbo.dt_accounts(account_id) ON DELETE CASCADE,
    CONSTRAINT fk_dt_basket_item    FOREIGN KEY (item_id)    REFERENCES dbo.dt_catalog_items(item_id) ON DELETE CASCADE
);

-- 7. Bang phien ho tro khach hang WebSocket (dt_support_tickets)
IF OBJECT_ID(N'dbo.dt_support_tickets', N'U') IS NULL
CREATE TABLE dbo.dt_support_tickets (
    ticket_id             BIGINT IDENTITY(1,1) PRIMARY KEY,
    ticket_code           VARCHAR(40)   NOT NULL UNIQUE,
    customer_account_id   BIGINT        NULL,
    customer_display_name NVARCHAR(120) NOT NULL,
    subject_line          NVARCHAR(200) NOT NULL,
    linked_item_id        BIGINT        NULL,
    ticket_status         VARCHAR(30)   NOT NULL DEFAULT 'WAITING',
    handler_account_id    BIGINT        NULL,
    handler_display_name  NVARCHAR(120) NULL,
    last_preview          NVARCHAR(500) NULL,
    staff_unread_cnt      INT           NOT NULL DEFAULT 0,
    customer_unread_cnt   INT           NULL DEFAULT 0,
    opened_at             DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    last_activity_at      DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT fk_dt_tickets_customer FOREIGN KEY (customer_account_id) REFERENCES dbo.dt_accounts(account_id),
    CONSTRAINT fk_dt_tickets_handler  FOREIGN KEY (handler_account_id)  REFERENCES dbo.dt_accounts(account_id),
    CONSTRAINT fk_dt_tickets_item     FOREIGN KEY (linked_item_id)      REFERENCES dbo.dt_catalog_items(item_id)
);

-- 8. Bang tin nhan & anh dinh kem trong phien ho tro (dt_ticket_messages)
IF OBJECT_ID(N'dbo.dt_ticket_messages', N'U') IS NULL
CREATE TABLE dbo.dt_ticket_messages (
    msg_id              BIGINT IDENTITY(1,1) PRIMARY KEY,
    ticket_id           BIGINT         NOT NULL,
    author_login        VARCHAR(80)    NULL,
    author_display_name NVARCHAR(120)  NOT NULL,
    author_kind         VARCHAR(20)    NOT NULL,
    body_text           NVARCHAR(2000) NOT NULL,
    media_path          VARCHAR(500)   NULL,
    media_filename      NVARCHAR(255)  NULL,
    media_mime          VARCHAR(80)    NULL,
    msg_kind            VARCHAR(20)    NOT NULL,
    sent_at             DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT fk_dt_messages_ticket FOREIGN KEY (ticket_id) REFERENCES dbo.dt_support_tickets(ticket_id) ON DELETE CASCADE
);
GO
