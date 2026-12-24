DROP TABLE IF EXISTS bill;
DROP TABLE IF EXISTS budget_cat;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS ledger;
DROP TABLE IF EXISTS tag;
DROP TABLE IF EXISTS account;
DROP TABLE IF EXISTS goal;
DROP TABLE IF EXISTS sched;
DROP TABLE IF EXISTS setting;
DROP TABLE IF EXISTS ledger_category;
DROP TABLE IF EXISTS app_user;
DROP TABLE IF EXISTS category_seed;
DROP TABLE IF EXISTS user_setting;

CREATE TABLE ledger (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT DEFAULT 1 COMMENT '所属用户',
    name       VARCHAR(40) NOT NULL COMMENT '账本名',
    budget     DECIMAL(12,2) DEFAULT 3000 COMMENT '这本账的月预算',
    icon       VARCHAR(32) DEFAULT 'bk_main' COMMENT '图标名，对应 /icons/books/<icon>.png',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账本';

-- 账本用哪些一级分类：没记录 = 全部分类都能用
CREATE TABLE ledger_category (
    ledger_id BIGINT      NOT NULL,
    cat_key   VARCHAR(40) NOT NULL,
    PRIMARY KEY (ledger_id, cat_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账本可用分类';

CREATE TABLE budget_cat (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT DEFAULT 1 COMMENT '所属用户',
    ledger_id BIGINT DEFAULT 1 COMMENT '所属账本',
    cat_key   VARCHAR(40) NOT NULL COMMENT '一级分类',
    amount    DECIMAL(12,2) DEFAULT 0 COMMENT '月预算，0 表示没单独设',
    UNIQUE KEY uk_budget_cat (ledger_id, cat_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类预算';

CREATE TABLE bill (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT DEFAULT 1 COMMENT '所属用户',
    ledger_id  BIGINT        DEFAULT 1 COMMENT '所属账本',
    bill_date  DATE          NOT NULL COMMENT '发生日期',
    bill_time  VARCHAR(5)    NOT NULL COMMENT '发生时间 HH:mm',
    cat_key    VARCHAR(40)   NOT NULL COMMENT '一级分类 key',
    cat_name   VARCHAR(40)   NOT NULL COMMENT '一级分类名',
    sub_key    VARCHAR(40)            COMMENT '二级分类 key',
    sub_name   VARCHAR(40)            COMMENT '二级分类名',
    note       VARCHAR(120)           COMMENT '备注',
    amount     DECIMAL(12,2) NOT NULL COMMENT '正数收入、负数支出',
    account    VARCHAR(40)            COMMENT '账户',
    in_budget  TINYINT       DEFAULT 1 COMMENT '1 计入预算，0 不计入',
    tag        VARCHAR(200)           COMMENT '标签，多个用逗号分隔',
    reimb      TINYINT       DEFAULT 0 COMMENT '1 可报销',
    count_flow TINYINT       DEFAULT 1 COMMENT '1 计入收支',
    picture    LONGTEXT               COMMENT '备注图片 dataURL',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    KEY idx_bill_date (bill_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账单';

CREATE TABLE category (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT DEFAULT 1 COMMENT '所属用户',
    cat_key  VARCHAR(40) NOT NULL COMMENT '一级分类 key',
    cat_name VARCHAR(40) NOT NULL COMMENT '一级分类名',
    sub_key  VARCHAR(40) NOT NULL COMMENT '二级分类 key',
    sub_name VARCHAR(40) NOT NULL COMMENT '二级分类名',
    kind     VARCHAR(8)  NOT NULL COMMENT 'pay 支出 / inc 收入',
    sort_no  INT DEFAULT 0,
    KEY idx_cat_kind (kind, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类';

CREATE TABLE tag (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT DEFAULT 1 COMMENT '所属用户',
    name       VARCHAR(20) NOT NULL COMMENT '标签名',
    color      VARCHAR(16) DEFAULT '#7B6CF6' COMMENT '标签色',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签';

CREATE TABLE account (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT DEFAULT 1 COMMENT '所属用户',
    name         VARCHAR(40) NOT NULL COMMENT '账户名',
    type         VARCHAR(16) DEFAULT 'wechat' COMMENT 'wechat/alipay/bank/cash/other',
    category     VARCHAR(16) DEFAULT 'fund' COMMENT 'fund资金/credit信用/prepaid充值/invest理财/lend借贷',
    icon         VARCHAR(24) DEFAULT 'savings' COMMENT '图标 key',
    card_type    VARCHAR(12) COMMENT '储蓄卡/信用卡/饭卡…',
    liability    TINYINT DEFAULT 0 COMMENT '1 负债账户',
    starred      TINYINT DEFAULT 0 COMMENT '1 特别关注',
    open_balance DECIMAL(12,2) DEFAULT 0 COMMENT '初始余额',
    sort_no      INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账户';

CREATE TABLE goal (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT DEFAULT 1 COMMENT '所属用户',
    name       VARCHAR(40) NOT NULL COMMENT '目标名',
    target     DECIMAL(12,2) NOT NULL COMMENT '目标金额',
    saved      DECIMAL(12,2) DEFAULT 0 COMMENT '已存',
    deadline   DATE COMMENT '截止日',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='攒钱计划';

CREATE TABLE sched (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT DEFAULT 1 COMMENT '所属用户',
    name         VARCHAR(40) COMMENT '规则名',
    cat_key      VARCHAR(40) NOT NULL,
    cat_name     VARCHAR(40) NOT NULL,
    sub_key      VARCHAR(40),
    sub_name     VARCHAR(40),
    amount       DECIMAL(12,2) NOT NULL,
    expense      TINYINT DEFAULT 1 COMMENT '1 支出 0 收入',
    account      VARCHAR(40),
    day_of_month INT DEFAULT 1 COMMENT '每月几号',
    enabled      TINYINT DEFAULT 1,
    ledger_id    BIGINT DEFAULT 1,
    last_run     VARCHAR(7) COMMENT '最后自动生成的月份 yyyy-MM'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定时记账';

CREATE TABLE setting (
    k VARCHAR(40) PRIMARY KEY,
    v VARCHAR(120)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设置';



CREATE TABLE app_user (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(32)  NOT NULL COMMENT '登录名',
    password   VARCHAR(200) NOT NULL COMMENT 'PBKDF2 摘要',
    nickname   VARCHAR(32) COMMENT '昵称',
    is_demo    TINYINT DEFAULT 0 COMMENT '1 临时演示账号',
    halo_user  VARCHAR(32) COMMENT '绑定的博客账号名',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP,
    UNIQUE KEY uk_app_user_name (username),
    KEY idx_user_halo (halo_user)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

CREATE TABLE category_seed (
    cat_key  VARCHAR(40) NOT NULL,
    cat_name VARCHAR(40) NOT NULL,
    sub_key  VARCHAR(40) NOT NULL,
    sub_name VARCHAR(40) NOT NULL,
    kind     VARCHAR(8)  NOT NULL,
    sort_no  INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类模板';

CREATE TABLE user_setting (
    user_id BIGINT      NOT NULL,
    k       VARCHAR(40) NOT NULL,
    v       VARCHAR(120),
    PRIMARY KEY (user_id, k)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户设置';