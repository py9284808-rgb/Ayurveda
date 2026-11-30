-- ============================================================================
-- AyurvedaCare Database Schema (SQLite 3)
-- Conforms to IEEE-SRS-AYUR-2026-V1.0 Section 6
-- Multi-Tenant Logical Partitioning & Strategic Indexing Blueprint
-- ============================================================================

PRAGMA foreign_keys = ON;

-- ----------------------------------------------------------------------------
-- 1. USERS COLLECTION / TABLE (FR-01 to FR-05)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL CHECK(role IN ('CUSTOMER', 'BUSINESS_OWNER', 'PLATFORM_ADMIN')),
    business_id INTEGER,
    phone VARCHAR(30),
    shipping_address TEXT,
    is_active BOOLEAN NOT NULL DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (business_id) REFERENCES businesses(id) ON DELETE SET NULL
);

-- ----------------------------------------------------------------------------
-- 2. BUSINESSES (TENANTS) TABLE (FR-06 to FR-08, FR-36, FR-37)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS businesses (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    owner_id INTEGER NOT NULL,
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    logo_url TEXT,
    tagline VARCHAR(255),
    contact_email VARCHAR(255),
    contact_phone VARCHAR(30),
    shipping_policy TEXT,
    return_policy TEXT,
    disclaimer_policy TEXT,
    store_status VARCHAR(50) NOT NULL DEFAULT 'PUBLISHED' CHECK(store_status IN ('DRAFT', 'PUBLISHED', 'SUSPENDED')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ----------------------------------------------------------------------------
-- 3. PRODUCTS CATALOG TABLE (FR-09 to FR-12)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS products (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    business_id INTEGER NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    category VARCHAR(100) NOT NULL,
    price DECIMAL(10,2) NOT NULL CHECK(price >= 0),
    stock_quantity INTEGER NOT NULL CHECK(stock_quantity >= 0),
    sku VARCHAR(100),
    images_json TEXT, -- JSON Array of asset URLs (FR-11)
    classical_form VARCHAR(50) CHECK(classical_form IN ('Churna', 'Vati', 'Asava', 'Taila', 'Other', NULL)),
    dosha_suitability VARCHAR(50), -- 'Vata', 'Pitta', 'Kapha', 'Tridoshic'
    botanical_ingredients TEXT,
    is_published BOOLEAN NOT NULL DEFAULT 1,
    is_archived BOOLEAN NOT NULL DEFAULT 0, -- Soft-deletion flag (Section 6.3)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (business_id) REFERENCES businesses(id) ON DELETE CASCADE
);

-- ----------------------------------------------------------------------------
-- 4. ORDERS TABLE (FR-17 to FR-21)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS orders (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    order_number VARCHAR(50) NOT NULL UNIQUE,
    customer_id INTEGER NOT NULL,
    business_id INTEGER NOT NULL,
    shipping_name VARCHAR(150) NOT NULL,
    shipping_address TEXT NOT NULL,
    shipping_phone VARCHAR(30) NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL CHECK(total_amount >= 0),
    payment_status VARCHAR(50) NOT NULL DEFAULT 'PAID',
    order_status VARCHAR(50) NOT NULL DEFAULT 'PENDING' CHECK(order_status IN ('PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES users(id),
    FOREIGN KEY (business_id) REFERENCES businesses(id)
);

-- ----------------------------------------------------------------------------
-- 5. ORDER ITEMS (POINT-IN-TIME FROZEN SNAPSHOT) (FR-18)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS order_items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id INTEGER NOT NULL,
    product_id INTEGER NOT NULL,
    frozen_product_name VARCHAR(255) NOT NULL,
    frozen_unit_price DECIMAL(10,2) NOT NULL,
    quantity INTEGER NOT NULL CHECK(quantity > 0),
    subtotal DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id)
);

-- ----------------------------------------------------------------------------
-- 6. AI USAGE LOGS TABLE (APPEND-ONLY TELEMETRY) (FR-30, FR-31)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ai_usage_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    business_id INTEGER,
    user_id INTEGER,
    feature_type VARCHAR(50) NOT NULL, -- 'PRODUCT_DESCRIPTION' or 'CUSTOMER_SUPPORT'
    prompt_excerpt TEXT,
    tokens_used INTEGER NOT NULL,
    latency_ms INTEGER NOT NULL,
    status VARCHAR(50) NOT NULL, -- 'SUCCESS', 'REFUSED', 'RATE_LIMITED', 'FAILED'
    metadata TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (business_id) REFERENCES businesses(id),
    FOREIGN KEY (user_id) REFERENCES users(id)
);

-- ----------------------------------------------------------------------------
-- 7. ACTIVITY LOGS TABLE (APPEND-ONLY NON-REPUDIATION AUDIT) (FR-40)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS activity_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    actor_id INTEGER NOT NULL,
    business_id INTEGER,
    action VARCHAR(100) NOT NULL, -- 'TENANT_SUSPENDED', 'STOCK_OVERRIDE', 'PRODUCT_MODERATED', etc.
    target_type VARCHAR(50) NOT NULL,
    target_id VARCHAR(50) NOT NULL,
    ip_address VARCHAR(45),
    details TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (actor_id) REFERENCES users(id)
);

-- ============================================================================
-- STRATEGIC COMPOUND INDEXES (SRS Section 6.2)
-- ============================================================================
-- Tenant-Scoped Product Retrieval: accelerates catalog & storefront queries
CREATE INDEX IF NOT EXISTS idx_products_tenant_lookup 
ON products(business_id, is_published, is_archived);

-- Categorical Exploration & Pricing filter
CREATE INDEX IF NOT EXISTS idx_products_category_price 
ON products(business_id, category, price);

-- Tenant Order Chronology: drives merchant order dashboards
CREATE INDEX IF NOT EXISTS idx_orders_tenant_status 
ON orders(business_id, order_status, created_at DESC);

-- Customer Historical Queries
CREATE INDEX IF NOT EXISTS idx_orders_customer_history 
ON orders(customer_id, created_at DESC);

-- AI Usage Logs by Tenant
CREATE INDEX IF NOT EXISTS idx_ai_usage_business_date 
ON ai_usage_logs(business_id, created_at);

-- Activity Logs by Actor
CREATE INDEX IF NOT EXISTS idx_activity_logs_actor_date 
ON activity_logs(actor_id, created_at);
