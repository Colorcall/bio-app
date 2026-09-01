-- ===========================================
-- Production Security Cleanup Script
-- ===========================================
-- Purpose: Remove test/demo users and update admin password for production deployment
-- Date: 2025-12-18
-- Target: ruoyi-vue-pro database
-- 
-- IMPORTANT: 
-- 1. Backup the database before running this script
-- 2. This script should only be run ONCE during production setup
-- 3. After running, verify admin can login with new password
-- 4. MySQL root password should be changed manually before running this script:
--    ALTER USER 'root'@'localhost' IDENTIFIED BY '145780';
--    ALTER USER 'root'@'%' IDENTIFIED BY '145780';
--    FLUSH PRIVILEGES;
-- ===========================================

-- Start transaction for safety
START TRANSACTION;

-- ===========================================
-- Step 1: Update admin password
-- ===========================================
-- Set admin password to a strong production value.
-- BCrypt Hash below corresponds to: Wetland12
-- BCrypt Hash: $2b$10$z7ByjYszoBfghOe38u7Oj.xSyuPcowSMNY9dI0S2LY2wUUAO06jTS

UPDATE `system_users` 
SET `password` = '$2b$10$z7ByjYszoBfghOe38u7Oj.xSyuPcowSMNY9dI0S2LY2wUUAO06jTS',
    `update_time` = NOW(),
    `updater` = 'security_script'
WHERE `id` = 1 AND `username` = 'admin';

SELECT 'Admin password updated' AS status;

-- ===========================================
-- Step 2: Remove test/demo users
-- ===========================================
-- First, remove role assignments for these users

DELETE FROM `system_user_role` WHERE `user_id` IN (
    100,  -- yudao
    103,  -- yuanma
    104,  -- test
    107,  -- admin107
    108,  -- admin108
    109,  -- admin109
    110,  -- admin110
    111,  -- test (tenant 121)
    112,  -- newobject
    113,  -- aoteman
    114,  -- hrmgr
    115,  -- aotemane
    117,  -- admin123
    118,  -- goudan
    131,  -- hh
    139   -- wwbwwb
);

SELECT CONCAT('Removed ', ROW_COUNT(), ' user-role assignments') AS status;

-- Now soft-delete the test users (set deleted = 1)
UPDATE `system_users` 
SET `deleted` = b'1',
    `update_time` = NOW(),
    `updater` = 'security_script'
WHERE `id` IN (
    100,  -- yudao
    103,  -- yuanma
    104,  -- test
    107,  -- admin107
    108,  -- admin108
    109,  -- admin109
    110,  -- admin110
    111,  -- test (tenant 121)
    112,  -- newobject
    113,  -- aoteman
    114,  -- hrmgr
    115,  -- aotemane
    117,  -- admin123
    118,  -- goudan
    131,  -- hh
    139   -- wwbwwb
);

SELECT CONCAT('Soft-deleted ', ROW_COUNT(), ' test users') AS status;

-- ===========================================
-- Step 3: Update default password configuration
-- ===========================================
-- Change the default init password from '123456' to a more secure value

UPDATE `infra_config`
SET `value` = 'ChangeMe@2025',
    `update_time` = NOW(),
    `updater` = 'security_script'
WHERE `config_key` = 'system.user.init-password';

SELECT 'Default init password updated' AS status;

-- ===========================================
-- Step 4: Clean up OAuth2 access tokens and refresh tokens
-- ===========================================
-- Remove any existing tokens to force re-authentication

DELETE FROM `system_oauth2_access_token` WHERE 1=1;
DELETE FROM `system_oauth2_refresh_token` WHERE 1=1;

SELECT 'OAuth2 tokens cleared' AS status;

-- ===========================================
-- Step 5: Verify changes
-- ===========================================

SELECT 
    'Verification' AS section,
    (SELECT COUNT(*) FROM `system_users` WHERE `deleted` = b'0' AND `username` = 'admin') AS admin_exists,
    (SELECT COUNT(*) FROM `system_users` WHERE `deleted` = b'0' AND `id` IN (100,103,104,107,108,109,110,111,112,113,114,115,117,118,131,139)) AS test_users_remaining;

-- Commit the transaction
COMMIT;

-- ===========================================
-- Post-execution checklist:
-- ===========================================
-- [ ] Verify admin can login with the configured production password
-- [ ] Verify test users cannot login
-- [ ] Verify no orphaned role assignments remain
-- [ ] Update any application configurations if needed
-- ===========================================

SELECT '=== Security cleanup completed successfully ===' AS result;
