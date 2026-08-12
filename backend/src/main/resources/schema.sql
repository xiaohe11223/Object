CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL COMMENT '接收通知的用户ID',
    store_id INT COMMENT '门店ID',
    type VARCHAR(50) NOT NULL COMMENT '通知类型：ORDER_CREATED-新订单',
    title VARCHAR(200) NOT NULL COMMENT '通知标题',
    message VARCHAR(500) COMMENT '通知内容',
    is_read TINYINT DEFAULT 0 COMMENT '0-未读 1-已读',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user_read (user_id, is_read),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知消息表';
