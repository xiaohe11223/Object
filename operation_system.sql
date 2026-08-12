/*
 Navicat Premium Dump SQL

 Source Server         : local
 Source Server Type    : MySQL
 Source Server Version : 80042 (8.0.42)
 Source Host           : localhost:3306
 Source Schema         : operation_system

 Target Server Type    : MySQL
 Target Server Version : 80042 (8.0.42)
 File Encoding         : 65001

 Date: 05/05/2026 21:09:26
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for accounts
-- ----------------------------
DROP TABLE IF EXISTS `accounts`;
CREATE TABLE `accounts`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `store_id` int NOT NULL,
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `role` enum('OWNER','TECH','RECEPTION','FINANCE') CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'TECH',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `username`(`username` ASC) USING BTREE,
  INDEX `idx_accounts_store`(`store_id` ASC) USING BTREE,
  CONSTRAINT `fk_accounts_store` FOREIGN KEY (`store_id`) REFERENCES `stores` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of accounts
-- ----------------------------
INSERT INTO `accounts` VALUES (1, 1, 'admin', '1234', 'OWNER', 'boss', NULL, 1);
INSERT INTO `accounts` VALUES (2, 1, 'TECH', '1234', 'TECH', '张三', '12345678910', 1);
INSERT INTO `accounts` VALUES (3, 1, 'RECEPTION', '1234', 'RECEPTION', '李四', '12345678910', 1);
INSERT INTO `accounts` VALUES (4, 1, 'FINANCE', '1234', 'FINANCE', '王五', '12345678910', 1);
INSERT INTO `accounts` VALUES (5, 1, 'TECH1', '1234', 'TECH', '赵六', '12345678910', 1);

-- ----------------------------
-- Table structure for customers
-- ----------------------------
DROP TABLE IF EXISTS `customers`;
CREATE TABLE `customers`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `store_id` int NOT NULL,
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_customer_store`(`store_id` ASC) USING BTREE,
  INDEX `idx_customer_phone`(`phone` ASC) USING BTREE,
  CONSTRAINT `fk_customer_store` FOREIGN KEY (`store_id`) REFERENCES `stores` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of customers
-- ----------------------------
INSERT INTO `customers` VALUES (1, 1, 'user', '18838738477', NULL);
INSERT INTO `customers` VALUES (2, 1, 'user1', '12345678910', '');
INSERT INTO `customers` VALUES (3, 1, 'user2', '10987654321', '');
INSERT INTO `customers` VALUES (4, 1, 'user3', '12345678910', '');

-- ----------------------------
-- Table structure for finance_records
-- ----------------------------
DROP TABLE IF EXISTS `finance_records`;
CREATE TABLE `finance_records`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `store_id` int NOT NULL,
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `business_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '具体业务类型（如 MAINTENANCE_FEE / PART_SALE / PART_PURCHASE）',
  `amount` decimal(10, 2) NOT NULL,
  `order_id` int NULL DEFAULT NULL,
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `operator_id` int NULL DEFAULT NULL COMMENT '操作人ID',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_finance_store`(`store_id` ASC) USING BTREE,
  INDEX `idx_finance_order`(`order_id` ASC) USING BTREE,
  CONSTRAINT `fk_finance_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_finance_store` FOREIGN KEY (`store_id`) REFERENCES `stores` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 44 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of finance_records
-- ----------------------------
INSERT INTO `finance_records` VALUES (1, 1, 'INCOME', NULL, 104999.00, 1, '订单收入', '2026-03-25 15:00:46', NULL);
INSERT INTO `finance_records` VALUES (2, 1, 'EXPENSE', NULL, 2400.00, NULL, '新增配件：轮胎，数量：4', '2026-03-25 15:00:46', NULL);
INSERT INTO `finance_records` VALUES (3, 1, 'INCOME', NULL, 1200.00, 2, '订单收入', '2026-03-25 15:00:46', NULL);
INSERT INTO `finance_records` VALUES (4, 1, 'EXPENSE', NULL, 5000.00, NULL, '新增配件：机油，数量：10', '2026-03-25 15:00:46', NULL);
INSERT INTO `finance_records` VALUES (5, 1, 'EXPENSE', NULL, 500.00, NULL, '新增配件：火花塞，数量：10', '2026-03-25 15:00:46', NULL);
INSERT INTO `finance_records` VALUES (6, 1, 'EXPENSE', NULL, 2000.00, NULL, '新增配件：火花塞，数量：10', '2026-03-25 15:00:46', NULL);
INSERT INTO `finance_records` VALUES (7, 1, 'INCOME', NULL, 3500.00, 8, '订单收入', '2026-04-07 21:47:23', NULL);
INSERT INTO `finance_records` VALUES (8, 1, 'INCOME', NULL, 1100.00, 9, '订单收入', '2026-04-07 21:47:39', NULL);
INSERT INTO `finance_records` VALUES (9, 1, 'EXPENSE', NULL, 1000.00, NULL, '新增配件：车衣，数量：2', '2026-04-09 16:53:50', NULL);
INSERT INTO `finance_records` VALUES (10, 1, 'EXPENSE', NULL, 3000.00, NULL, '配件入库：轮胎，数量：5，备注：', '2026-04-09 17:16:27', NULL);
INSERT INTO `finance_records` VALUES (11, 1, 'INCOME', NULL, 6000.00, 12, '订单收入', '2026-04-10 17:03:59', NULL);
INSERT INTO `finance_records` VALUES (12, 1, 'INCOME', NULL, 1200.00, 11, '订单收入', '2026-04-10 17:04:02', NULL);
INSERT INTO `finance_records` VALUES (13, 1, 'INCOME', NULL, 1500.00, 14, '订单收入', '2026-04-12 22:12:07', NULL);
INSERT INTO `finance_records` VALUES (14, 1, 'INCOME', NULL, 5500.00, 13, '订单收入', '2026-04-12 22:12:27', NULL);
INSERT INTO `finance_records` VALUES (15, 1, 'EXPENSE', NULL, 5000.00, NULL, '配件入库：车衣，数量：10，备注：', '2026-04-12 22:12:55', NULL);
INSERT INTO `finance_records` VALUES (16, 1, 'EXPENSE', NULL, 10200.00, NULL, '配件入库：轮胎，数量：17，备注：', '2026-04-12 22:13:16', NULL);
INSERT INTO `finance_records` VALUES (17, 1, 'EXPENSE', NULL, 266664.00, NULL, '配件入库：V8发动机，数量：3，备注：', '2026-04-12 22:13:29', NULL);
INSERT INTO `finance_records` VALUES (18, 1, 'EXPENSE', NULL, 600.00, NULL, '新增配件：刹车片，数量：3', '2026-04-13 18:17:27', NULL);
INSERT INTO `finance_records` VALUES (19, 1, 'INCOME', NULL, 2500.00, 15, '订单收入', '2026-04-13 19:09:28', NULL);
INSERT INTO `finance_records` VALUES (20, 1, 'INCOME', NULL, 100999.00, 16, '订单收入', '2026-04-13 22:53:07', NULL);
INSERT INTO `finance_records` VALUES (21, 1, 'INCOME', NULL, 200.00, 26, '订单收入', '2026-04-14 13:57:36', NULL);
INSERT INTO `finance_records` VALUES (22, 1, 'EXPENSE', NULL, 2000.00, NULL, '配件入库：刹车片，数量：10，备注：', '2026-04-14 13:58:20', NULL);
INSERT INTO `finance_records` VALUES (23, 1, 'INCOME', NULL, 200.00, 25, '订单收入', '2026-04-14 13:59:33', NULL);
INSERT INTO `finance_records` VALUES (24, 1, 'INCOME', NULL, 200.00, 24, '订单收入', '2026-04-14 13:59:49', NULL);
INSERT INTO `finance_records` VALUES (25, 1, 'INCOME', NULL, 1100.00, 29, '订单收入', '2026-04-14 14:10:16', NULL);
INSERT INTO `finance_records` VALUES (26, 1, 'INCOME', NULL, 1100.00, 28, '订单收入', '2026-04-14 14:21:10', NULL);
INSERT INTO `finance_records` VALUES (27, 1, 'INCOME', NULL, 200.00, 30, '订单收入', '2026-04-14 15:02:56', NULL);
INSERT INTO `finance_records` VALUES (28, 1, 'EXPENSE', NULL, 2500.00, NULL, '新增配件：内饰，数量：5', '2026-04-20 17:30:30', NULL);
INSERT INTO `finance_records` VALUES (29, 1, 'EXPENSE', NULL, 1.00, NULL, '新增配件：1，数量：1', '2026-04-20 17:31:06', NULL);
INSERT INTO `finance_records` VALUES (30, 1, 'INCOME', NULL, 1100.00, 37, '订单收入', '2026-04-21 15:59:17', NULL);
INSERT INTO `finance_records` VALUES (31, 1, 'INCOME', NULL, 200.00, 45, '订单收入', '2026-04-21 16:00:37', NULL);
INSERT INTO `finance_records` VALUES (32, 1, 'INCOME', NULL, 200.00, 46, '订单收入', '2026-04-21 16:14:53', NULL);
INSERT INTO `finance_records` VALUES (33, 1, 'INCOME', NULL, 200.00, 47, '订单收入', '2026-04-21 16:16:27', NULL);
INSERT INTO `finance_records` VALUES (34, 1, 'INCOME', NULL, 200.00, 47, '订单收入', '2026-04-21 16:19:18', NULL);
INSERT INTO `finance_records` VALUES (35, 1, 'EXPENSE', NULL, 500.00, NULL, '配件入库：火花塞，数量：10，备注：', '2026-04-21 16:21:22', NULL);
INSERT INTO `finance_records` VALUES (36, 1, 'INCOME', NULL, 200.00, 50, '订单收入', '2026-04-21 16:39:07', NULL);
INSERT INTO `finance_records` VALUES (37, 1, 'INCOME', NULL, 1100.00, 51, '订单收入', '2026-04-21 22:11:45', NULL);
INSERT INTO `finance_records` VALUES (38, 1, 'INCOME', NULL, 1002.00, 55, '订单收入', '2026-04-24 00:38:43', NULL);
INSERT INTO `finance_records` VALUES (39, 1, 'INCOME', NULL, 1001.00, 54, '订单收入', '2026-04-24 00:43:23', NULL);
INSERT INTO `finance_records` VALUES (40, 1, 'INCOME', NULL, 801.00, 56, '订单收入', '2026-04-29 10:25:14', NULL);
INSERT INTO `finance_records` VALUES (41, 1, 'INCOME', NULL, 1001.00, 57, '订单收入', '2026-04-29 15:22:27', NULL);
INSERT INTO `finance_records` VALUES (42, 1, 'INCOME', NULL, 1100.00, 58, '订单收入', '2026-05-05 18:04:59', NULL);
INSERT INTO `finance_records` VALUES (43, 1, 'INCOME', NULL, 1100.00, 59, '订单收入', '2026-05-05 21:02:33', NULL);

-- ----------------------------
-- Table structure for inventory_logs
-- ----------------------------
DROP TABLE IF EXISTS `inventory_logs`;
CREATE TABLE `inventory_logs`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `part_id` int NOT NULL,
  `change_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `quantity` int NOT NULL,
  `before_stock` int NOT NULL,
  `after_stock` int NOT NULL,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `related_no` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '关联单号（订单号/采购单号）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_inventory_part`(`part_id` ASC) USING BTREE,
  CONSTRAINT `fk_inventory_part` FOREIGN KEY (`part_id`) REFERENCES `parts` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 87 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of inventory_logs
-- ----------------------------
INSERT INTO `inventory_logs` VALUES (1, 1, 'ORDER_OUT', -1, 1, 0, '订单出库: 1', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (2, 2, 'ORDER_OUT', -1, 4, 3, '订单出库: 2', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (3, 2, 'ORDER_OUT', -1, 3, 2, '订单出库: 3', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (4, 2, 'ORDER_ROLLBACK', 1, 2, 3, '订单取消退库: 3', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (5, 1, 'UPDATE', 1, 0, 1, '手动调整库存', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (6, 2, 'ORDER_OUT', -3, 3, 0, '订单出库: 8', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (7, 5, 'ORDER_OUT', -1, 10, 9, '订单出库: 9', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (8, 2, 'IN', 5, 0, 5, '', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (9, 2, 'ORDER_OUT', -1, 5, 4, '订单出库: 11', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (10, 6, 'ORDER_OUT', -1, 2, 1, '订单出库: 12', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (11, 6, 'ORDER_OUT', -1, 1, 0, '订单出库: 13', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (12, 2, 'ORDER_OUT', -1, 4, 3, '订单出库: 14', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (13, 6, 'IN', 10, 0, 10, '', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (14, 2, 'IN', 17, 3, 20, '', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (15, 1, 'IN', 3, 1, 4, '', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (16, 7, 'ORDER_OUT', -3, 3, 0, '订单出库: 15', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (17, 1, 'ORDER_OUT', -1, 4, 3, '订单出库: 16', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (18, 4, 'ORDER_OUT', -1, 10, 9, '订单出库: 17', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (19, 5, 'ORDER_OUT', -1, 9, 8, '订单出库: 18', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (20, 5, 'ORDER_ROLLBACK', 1, 8, 9, '订单取消退库: 18', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (21, 4, 'ORDER_ROLLBACK', 1, 9, 10, '订单取消退库: 17', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (22, 5, 'ORDER_OUT', -1, 9, 8, '订单出库: 19', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (23, 4, 'ORDER_OUT', -1, 10, 9, '订单出库: 20', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (24, 5, 'ORDER_OUT', -1, 8, 7, '订单出库: 21', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (25, 5, 'ORDER_OUT', -1, 7, 6, '订单出库: 22', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (26, 4, 'ORDER_OUT', -1, 9, 8, '订单出库: 23', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (27, 5, 'ORDER_ROLLBACK', 1, 6, 7, '订单取消退库: 19', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (28, 4, 'ORDER_OUT', -1, 8, 7, '订单出库: 24', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (29, 4, 'ORDER_OUT', -1, 7, 6, '订单出库: 25', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (30, 4, 'ORDER_OUT', -1, 6, 5, '订单出库: 26', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (31, 7, 'IN', 10, 0, 10, '', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (32, 5, 'ORDER_OUT', -1, 7, 6, '订单出库: 27', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (33, 5, 'ORDER_OUT', -1, 6, 5, '订单出库: 28', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (34, 5, 'ORDER_OUT', -1, 5, 4, '订单出库: 29', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (35, 4, 'ORDER_OUT', -1, 5, 4, '订单出库: 30', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (36, 2, 'ORDER_OUT', -1, 20, 19, '订单出库: 31', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (37, 2, 'ORDER_OUT', -1, 19, 18, '订单出库: 32', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (38, 2, 'ORDER_OUT', -1, 18, 17, '订单出库: 33', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (39, 2, 'ORDER_OUT', -1, 17, 16, '订单出库: 34', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (40, 2, 'ORDER_OUT', -1, 16, 15, '订单出库: 35', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (41, 2, 'ORDER_OUT', -1, 15, 14, '订单出库: 36', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (42, 2, 'ORDER_ROLLBACK', 1, 14, 15, '订单取消退库: 31', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (43, 2, 'ORDER_ROLLBACK', 1, 15, 16, '订单取消退库: 32', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (44, 2, 'ORDER_ROLLBACK', 1, 16, 17, '订单取消退库: 33', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (45, 2, 'ORDER_ROLLBACK', 1, 17, 18, '订单取消退库: 34', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (46, 2, 'ORDER_ROLLBACK', 1, 18, 19, '订单取消退库: 35', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (47, 2, 'ORDER_ROLLBACK', 1, 19, 20, '订单取消退库: 36', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (48, 2, 'ORDER_ROLLBACK', 1, 20, 21, '订单取消退库: 35', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (49, 2, 'ORDER_OUT', -1, 21, 20, '订单出库: 37', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (50, 2, 'ORDER_OUT', -1, 20, 19, '订单出库: 38', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (51, 2, 'ORDER_OUT', -1, 19, 18, '订单出库: 39', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (52, 2, 'ORDER_OUT', -1, 18, 17, '订单出库: 40', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (53, 2, 'ORDER_OUT', -1, 17, 16, '订单出库: 42', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (54, 2, 'ORDER_OUT', -1, 16, 15, '订单出库: 43', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (55, 2, 'ORDER_OUT', -1, 15, 14, '订单出库: 44', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (56, 2, 'ORDER_ROLLBACK', 1, 14, 15, '订单取消退库: 44', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (57, 2, 'ORDER_ROLLBACK', 1, 15, 16, '订单取消退库: 43', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (58, 2, 'ORDER_ROLLBACK', 1, 16, 17, '订单取消退库: 42', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (59, 2, 'ORDER_ROLLBACK', 1, 17, 18, '订单取消退库: 40', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (60, 2, 'ORDER_ROLLBACK', 1, 18, 19, '订单取消退库: 39', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (61, 2, 'ORDER_ROLLBACK', 1, 19, 20, '订单取消退库: 38', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (62, 4, 'ORDER_OUT', -1, 4, 3, '订单出库: 45', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (63, 4, 'ORDER_OUT', -1, 3, 2, '订单出库: 46', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (64, 4, 'ORDER_OUT', -1, 2, 1, '订单出库: 47', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (65, 4, 'ORDER_OUT', -1, 1, 0, '订单出库: 48', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (66, 4, 'ORDER_ROLLBACK', 1, 0, 1, '订单取消退库: 48', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (67, 4, 'ORDER_OUT', -1, 1, 0, '订单出库: 49', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (68, 4, 'IN', 10, 0, 10, '', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (69, 4, 'ORDER_OUT', -1, 10, 9, '订单出库: 50', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (70, 2, 'ORDER_OUT', -1, 20, 19, '订单出库: 51', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (71, 2, 'ORDER_OUT', -1, 19, 18, '订单出库: 52', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (72, 2, 'ORDER_OUT', -1, 18, 17, '订单出库: 53', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (73, 2, 'ORDER_OUT', -1, 17, 16, '订单出库: 54', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (74, 2, 'ORDER_OUT', -1, 16, 15, '订单出库: 55', NULL, '2026-04-28 21:36:49');
INSERT INTO `inventory_logs` VALUES (75, 3, 'ORDER_OUT', -1, 10, 9, '订单出库: 56', NULL, '2026-04-29 10:25:06');
INSERT INTO `inventory_logs` VALUES (76, 2, 'ORDER_OUT', -1, 15, 14, '订单出库: 57', NULL, '2026-04-29 15:21:55');
INSERT INTO `inventory_logs` VALUES (77, 2, 'ORDER_ROLLBACK', 1, 14, 15, '订单取消退库: 53', NULL, '2026-05-05 17:54:13');
INSERT INTO `inventory_logs` VALUES (78, 2, 'ORDER_ROLLBACK', 1, 15, 16, '订单取消退库: 52', NULL, '2026-05-05 17:54:14');
INSERT INTO `inventory_logs` VALUES (79, 4, 'ORDER_ROLLBACK', 1, 9, 10, '订单取消退库: 49', NULL, '2026-05-05 17:54:16');
INSERT INTO `inventory_logs` VALUES (80, 4, 'ORDER_ROLLBACK', 1, 10, 11, '订单取消退库: 23', NULL, '2026-05-05 17:54:32');
INSERT INTO `inventory_logs` VALUES (81, 5, 'ORDER_ROLLBACK', 1, 4, 5, '订单取消退库: 27', NULL, '2026-05-05 17:54:46');
INSERT INTO `inventory_logs` VALUES (82, 5, 'ORDER_ROLLBACK', 1, 5, 6, '订单取消退库: 22', NULL, '2026-05-05 17:54:48');
INSERT INTO `inventory_logs` VALUES (83, 5, 'ORDER_ROLLBACK', 1, 6, 7, '订单取消退库: 21', NULL, '2026-05-05 17:54:49');
INSERT INTO `inventory_logs` VALUES (84, 4, 'ORDER_ROLLBACK', 1, 11, 12, '订单取消退库: 20', NULL, '2026-05-05 17:54:51');
INSERT INTO `inventory_logs` VALUES (85, 2, 'ORDER_OUT', -1, 16, 15, '订单出库: 58', NULL, '2026-05-05 17:55:55');
INSERT INTO `inventory_logs` VALUES (86, 2, 'ORDER_OUT', -1, 15, 14, '订单出库: 59', NULL, '2026-05-05 17:58:29');

-- ----------------------------
-- Table structure for order_parts
-- ----------------------------
DROP TABLE IF EXISTS `order_parts`;
CREATE TABLE `order_parts`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `order_id` int NOT NULL,
  `part_id` int NOT NULL,
  `quantity` int NOT NULL,
  `price` decimal(10, 2) NOT NULL,
  `total_price` decimal(10, 2) NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_order_parts_order`(`order_id` ASC) USING BTREE,
  INDEX `idx_order_parts_part`(`part_id` ASC) USING BTREE,
  CONSTRAINT `fk_orderparts_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_orderparts_part` FOREIGN KEY (`part_id`) REFERENCES `parts` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 54 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of order_parts
-- ----------------------------
INSERT INTO `order_parts` VALUES (1, 1, 1, 1, 99999.00, 99999.00);
INSERT INTO `order_parts` VALUES (2, 2, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (3, 3, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (4, 8, 2, 3, 1000.00, 3000.00);
INSERT INTO `order_parts` VALUES (5, 9, 5, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (6, 11, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (7, 12, 6, 1, 5000.00, 5000.00);
INSERT INTO `order_parts` VALUES (8, 13, 6, 1, 5000.00, 5000.00);
INSERT INTO `order_parts` VALUES (9, 14, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (10, 15, 7, 3, 500.00, 1500.00);
INSERT INTO `order_parts` VALUES (11, 16, 1, 1, 99999.00, 99999.00);
INSERT INTO `order_parts` VALUES (12, 17, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (13, 18, 5, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (14, 19, 5, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (15, 20, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (16, 21, 5, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (17, 22, 5, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (18, 23, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (19, 24, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (20, 25, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (21, 26, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (22, 27, 5, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (23, 28, 5, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (24, 29, 5, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (25, 30, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (26, 31, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (27, 32, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (28, 33, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (29, 34, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (30, 35, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (31, 36, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (32, 37, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (33, 38, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (34, 39, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (35, 40, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (36, 42, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (37, 43, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (38, 44, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (39, 45, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (40, 46, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (41, 47, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (42, 48, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (43, 49, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (44, 50, 4, 1, 100.00, 100.00);
INSERT INTO `order_parts` VALUES (45, 51, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (46, 52, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (47, 53, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (48, 54, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (49, 55, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (50, 56, 3, 1, 800.00, 800.00);
INSERT INTO `order_parts` VALUES (51, 57, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (52, 58, 2, 1, 1000.00, 1000.00);
INSERT INTO `order_parts` VALUES (53, 59, 2, 1, 1000.00, 1000.00);

-- ----------------------------
-- Table structure for order_services
-- ----------------------------
DROP TABLE IF EXISTS `order_services`;
CREATE TABLE `order_services`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `order_id` int NOT NULL,
  `service_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `price` decimal(10, 2) NOT NULL,
  `technician_id` int NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_service_order`(`order_id` ASC) USING BTREE,
  INDEX `idx_service_employee`(`technician_id` ASC) USING BTREE,
  CONSTRAINT `fk_service_account` FOREIGN KEY (`technician_id`) REFERENCES `accounts` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_service_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 58 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of order_services
-- ----------------------------
INSERT INTO `order_services` VALUES (1, 1, '更换发动机', 5000.00, NULL);
INSERT INTO `order_services` VALUES (2, 2, '更换轮胎', 200.00, NULL);
INSERT INTO `order_services` VALUES (3, 3, '更换轮胎', 200.00, NULL);
INSERT INTO `order_services` VALUES (7, 8, '更换轮胎', 500.00, NULL);
INSERT INTO `order_services` VALUES (8, 9, '更换火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (10, 11, '更换轮胎', 200.00, NULL);
INSERT INTO `order_services` VALUES (11, 12, '保养', 1000.00, NULL);
INSERT INTO `order_services` VALUES (12, 13, '更换车衣', 500.00, NULL);
INSERT INTO `order_services` VALUES (13, 14, '更换轮胎', 500.00, NULL);
INSERT INTO `order_services` VALUES (14, 15, '更换刹车片', 1000.00, NULL);
INSERT INTO `order_services` VALUES (15, 16, '发动机', 1000.00, NULL);
INSERT INTO `order_services` VALUES (16, 17, '更换火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (17, 18, '更换火花塞', 200.00, NULL);
INSERT INTO `order_services` VALUES (18, 19, '更换火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (19, 20, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (20, 21, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (21, 22, 'hhs', 100.00, NULL);
INSERT INTO `order_services` VALUES (22, 23, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (23, 24, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (24, 25, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (25, 26, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (26, 27, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (27, 28, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (28, 29, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (29, 30, '火花塞', 100.00, NULL);
INSERT INTO `order_services` VALUES (30, 31, '更换轮胎', 100.00, NULL);
INSERT INTO `order_services` VALUES (31, 32, '更换轮胎', 100.00, NULL);
INSERT INTO `order_services` VALUES (32, 33, '更换轮胎', 100.00, NULL);
INSERT INTO `order_services` VALUES (33, 34, '更换轮胎', 100.00, NULL);
INSERT INTO `order_services` VALUES (34, 35, '更换轮胎', 100.00, NULL);
INSERT INTO `order_services` VALUES (35, 36, '更换轮胎', 100.00, NULL);
INSERT INTO `order_services` VALUES (36, 37, '更换轮胎', 100.00, NULL);
INSERT INTO `order_services` VALUES (37, 38, '更换轮胎', 100.00, NULL);
INSERT INTO `order_services` VALUES (38, 39, '更换轮胎', 100.00, NULL);
INSERT INTO `order_services` VALUES (39, 40, '1', 10.00, NULL);
INSERT INTO `order_services` VALUES (40, 42, '1', 10.00, NULL);
INSERT INTO `order_services` VALUES (41, 43, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (42, 44, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (43, 45, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (44, 46, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (45, 47, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (46, 48, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (47, 49, '1', 110.00, NULL);
INSERT INTO `order_services` VALUES (48, 50, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (49, 51, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (50, 52, '1', 1.00, NULL);
INSERT INTO `order_services` VALUES (51, 53, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (52, 54, '1', 1.00, NULL);
INSERT INTO `order_services` VALUES (53, 55, '1', 2.00, NULL);
INSERT INTO `order_services` VALUES (54, 56, '1', 1.00, NULL);
INSERT INTO `order_services` VALUES (55, 57, '1', 1.00, NULL);
INSERT INTO `order_services` VALUES (56, 58, '1', 100.00, NULL);
INSERT INTO `order_services` VALUES (57, 59, '1', 100.00, NULL);

-- ----------------------------
-- Table structure for orders
-- ----------------------------
DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `store_id` int NOT NULL,
  `customer_id` int NOT NULL,
  `vehicle_id` int NOT NULL,
  `technician_id` int NULL DEFAULT NULL,
  `total_amount` decimal(10, 2) NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `completed_at` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_order_store`(`store_id` ASC) USING BTREE,
  INDEX `idx_order_customer`(`customer_id` ASC) USING BTREE,
  INDEX `idx_order_vehicle`(`vehicle_id` ASC) USING BTREE,
  INDEX `idx_order_technician`(`technician_id` ASC) USING BTREE,
  CONSTRAINT `fk_order_customer` FOREIGN KEY (`customer_id`) REFERENCES `customers` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_order_store` FOREIGN KEY (`store_id`) REFERENCES `stores` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_order_vehicle` FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_orders_account` FOREIGN KEY (`technician_id`) REFERENCES `accounts` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 60 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of orders
-- ----------------------------
INSERT INTO `orders` VALUES (1, 1, 2, 1, 2, 104999.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (2, 1, 2, 1, 2, 1200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (3, 1, 2, 1, NULL, 1200.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (8, 1, 1, 1, 2, 3500.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (9, 1, 3, 3, 2, 1100.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (11, 1, 1, 1, NULL, 1200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (12, 1, 3, 3, NULL, 6000.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (13, 1, 1, 1, NULL, 5500.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (14, 1, 2, 2, 2, 1500.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (15, 1, 4, 4, NULL, 2500.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (16, 1, 1, 1, 2, 100999.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (17, 1, 4, 4, NULL, 200.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (18, 1, 4, 4, 2, 1200.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (19, 1, 4, 4, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (20, 1, 4, 4, NULL, 200.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (21, 1, 4, 4, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (22, 1, 4, 4, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (23, 1, 4, 4, 2, 200.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (24, 1, 4, 4, 2, 200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (25, 1, 4, 4, 2, 200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (26, 1, 4, 4, NULL, 200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (27, 1, 4, 4, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (28, 1, 4, 4, 5, 1100.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (29, 1, 4, 4, 2, 1100.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (30, 1, 4, 4, 2, 200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (31, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (32, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (33, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (34, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (35, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (36, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (37, 1, 1, 1, 2, 1100.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (38, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (39, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (40, 1, 1, 1, NULL, 1010.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (42, 1, 1, 1, NULL, 1010.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (43, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (44, 1, 1, 1, NULL, 1100.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (45, 1, 1, 1, 2, 200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (46, 1, 1, 1, 2, 200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (47, 1, 1, 1, 2, 200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (48, 1, 1, 1, NULL, 200.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (49, 1, 1, 1, NULL, 210.00, 'CANCELLED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (50, 1, 1, 1, NULL, 200.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (51, 1, 1, 1, NULL, 1100.00, 'COMPLETED', '', '2026-04-23 23:21:37', NULL);
INSERT INTO `orders` VALUES (52, 1, 2, 2, NULL, 1001.00, 'CANCELLED', '', '2026-04-23 23:47:09', NULL);
INSERT INTO `orders` VALUES (53, 1, 2, 2, 1, 1100.00, 'CANCELLED', '', '2026-04-24 00:10:29', NULL);
INSERT INTO `orders` VALUES (54, 1, 1, 1, NULL, 1001.00, 'COMPLETED', '', '2026-04-24 00:12:21', '2026-04-24 00:43:24');
INSERT INTO `orders` VALUES (55, 1, 2, 2, NULL, 1002.00, 'COMPLETED', '', '2026-04-24 00:13:10', NULL);
INSERT INTO `orders` VALUES (56, 1, 1, 1, 1, 801.00, 'COMPLETED', '', '2026-04-29 10:25:06', '2026-04-29 10:25:14');
INSERT INTO `orders` VALUES (57, 1, 1, 1, 1, 1001.00, 'COMPLETED', '', '2026-04-29 15:21:55', '2026-04-29 15:22:27');
INSERT INTO `orders` VALUES (58, 1, 1, 1, 1, 1100.00, 'COMPLETED', '', '2026-05-05 17:55:55', '2026-05-05 18:05:00');
INSERT INTO `orders` VALUES (59, 1, 1, 1, 1, 1100.00, 'COMPLETED', '', '2026-05-05 17:58:29', '2026-05-05 21:02:33');

-- ----------------------------
-- Table structure for parts
-- ----------------------------
DROP TABLE IF EXISTS `parts`;
CREATE TABLE `parts`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `store_id` int NOT NULL,
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `specification` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `price` decimal(10, 2) NOT NULL,
  `cost_price` decimal(10, 2) NOT NULL,
  `stock` int NOT NULL,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `min_stock` int NOT NULL DEFAULT 0 COMMENT '最低库存预警阈值',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_parts_store`(`store_id` ASC) USING BTREE,
  CONSTRAINT `fk_parts_store` FOREIGN KEY (`store_id`) REFERENCES `stores` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 10 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of parts
-- ----------------------------
INSERT INTO `parts` VALUES (1, 1, 'V8发动机', '德国制造', 99999.00, 88888.00, 3, NULL, 1);
INSERT INTO `parts` VALUES (2, 1, '轮胎', NULL, 1000.00, 600.00, 14, NULL, 5);
INSERT INTO `parts` VALUES (3, 1, '机油', '500ml', 800.00, 500.00, 9, NULL, 5);
INSERT INTO `parts` VALUES (4, 1, '火花塞', '普通', 100.00, 50.00, 12, NULL, 5);
INSERT INTO `parts` VALUES (5, 1, '火花塞Pro max Ultra', '铱合金', 1000.00, 200.00, 7, NULL, 5);
INSERT INTO `parts` VALUES (6, 1, '车衣', NULL, 5000.00, 500.00, 10, NULL, 3);
INSERT INTO `parts` VALUES (7, 1, '刹车片', NULL, 500.00, 200.00, 10, NULL, 5);
INSERT INTO `parts` VALUES (8, 1, '内饰', '一条龙', 2000.00, 500.00, 5, NULL, 3);

-- ----------------------------
-- Table structure for stores
-- ----------------------------
DROP TABLE IF EXISTS `stores`;
CREATE TABLE `stores`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `store_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_store_phone`(`phone` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of stores
-- ----------------------------
INSERT INTO `stores` VALUES (1, 'Store1', '华北水利水电大学龙子湖校区', '18838738477');
INSERT INTO `stores` VALUES (2, 'Store2', '华北水利水电大学江淮校区', '18838738477');
INSERT INTO `stores` VALUES (3, 'Store3', '华北水利水电大学花园校区', '18838738477');

-- ----------------------------
-- Table structure for vehicles
-- ----------------------------
DROP TABLE IF EXISTS `vehicles`;
CREATE TABLE `vehicles`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `customer_id` int NOT NULL,
  `plate_number` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `brand` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `model` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `plate_number`(`plate_number` ASC) USING BTREE,
  INDEX `idx_vehicle_customer`(`customer_id` ASC) USING BTREE,
  CONSTRAINT `fk_vehicle_customer` FOREIGN KEY (`customer_id`) REFERENCES `customers` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of vehicles
-- ----------------------------
INSERT INTO `vehicles` VALUES (1, 1, '京A00000', '凯迪拉克', 'CT5-V', '耀黑', NULL);
INSERT INTO `vehicles` VALUES (2, 2, '京A11111', '红旗', 'h5', '黑色', NULL);
INSERT INTO `vehicles` VALUES (3, 3, '京A22222', '迈巴赫', 'S680', '黑白', NULL);
INSERT INTO `vehicles` VALUES (4, 4, '京A33333', '奥迪', 'A8', '黑', NULL);

-- ----------------------------
-- Table structure for chat_messages
-- ----------------------------
DROP TABLE IF EXISTS `chat_messages`;
CREATE TABLE `chat_messages`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'user/assistant/system',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_chat_user`(`user_id` ASC, `created_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

SET FOREIGN_KEY_CHECKS = 1;
