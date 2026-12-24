-- 建表脚本，全部 IF NOT EXISTS：本机文件库重启时只补缺，不动已有数据

-- 账本表：一个用户可以有多个账本，账单按账本隔离；budget 是这本账的月预算
CREATE TABLE IF NOT EXISTS ledger (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(40) NOT NULL,
    budget     DECIMAL(12,2) DEFAULT 3000,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 分类预算：账本 + 一级分类 -> 每月预算，0 表示没单独设
CREATE TABLE IF NOT EXISTS budget_cat (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    ledger_id BIGINT DEFAULT 1,
    cat_key   VARCHAR(40) NOT NULL,
    amount    DECIMAL(12,2) DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_budget_cat ON budget_cat(ledger_id, cat_key);

-- 账单表：amount 正数为收入、负数为支出
CREATE TABLE IF NOT EXISTS bill (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    ledger_id  BIGINT DEFAULT 1,
    bill_date  DATE          NOT NULL,
    bill_time  VARCHAR(5)    NOT NULL,
    cat_key    VARCHAR(40)   NOT NULL,
    cat_name   VARCHAR(40)   NOT NULL,
    sub_key    VARCHAR(40),
    sub_name   VARCHAR(40),
    note       VARCHAR(120),
    amount     DECIMAL(12,2) NOT NULL,
    account    VARCHAR(40),
    in_budget  TINYINT DEFAULT 1,
    tag        VARCHAR(200),
    reimb      TINYINT DEFAULT 0,
    count_flow TINYINT DEFAULT 1,
    picture    CLOB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 分类表：一级分类 + 二级分类，kind 区分支出/收入
CREATE TABLE IF NOT EXISTS category (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    cat_key  VARCHAR(40) NOT NULL,
    cat_name VARCHAR(40) NOT NULL,
    sub_key  VARCHAR(40) NOT NULL,
    sub_name VARCHAR(40) NOT NULL,
    kind     VARCHAR(8)  NOT NULL,
    sort_no  INT DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bill_date ON bill(bill_date);
CREATE INDEX IF NOT EXISTS idx_bill_ledger ON bill(ledger_id);

-- 标签：账单上只存名字，标签表管颜色和顺序
CREATE TABLE IF NOT EXISTS tag (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(20) NOT NULL,
    color      VARCHAR(16) DEFAULT '#7B6CF6',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 账户：open_balance 是初始余额，实时余额 = 初始 + 该账户全部流水
CREATE TABLE IF NOT EXISTS account (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(40) NOT NULL,
    type         VARCHAR(16) DEFAULT 'wechat',
    category     VARCHAR(16) DEFAULT 'fund',
    icon         VARCHAR(24) DEFAULT 'savings',
    card_type    VARCHAR(12),
    liability    TINYINT DEFAULT 0,
    starred      TINYINT DEFAULT 0,
    open_balance DECIMAL(12,2) DEFAULT 0,
    sort_no      INT DEFAULT 0
);

-- 攒钱计划：目标金额 + 已存 + 截止日
CREATE TABLE IF NOT EXISTS goal (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(40) NOT NULL,
    target     DECIMAL(12,2) NOT NULL,
    saved      DECIMAL(12,2) DEFAULT 0,
    deadline   DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 定时记账：每月固定日子自动生成一笔，last_run 记到月份防止同月重复
CREATE TABLE IF NOT EXISTS sched (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(40),
    cat_key     VARCHAR(40) NOT NULL,
    cat_name    VARCHAR(40) NOT NULL,
    sub_key     VARCHAR(40),
    sub_name    VARCHAR(40),
    amount      DECIMAL(12,2) NOT NULL,
    expense     TINYINT DEFAULT 1,
    account     VARCHAR(40),
    day_of_month INT DEFAULT 1,
    enabled     TINYINT DEFAULT 1,
    ledger_id   BIGINT DEFAULT 1,
    last_run    VARCHAR(7)
);

-- 设置：键值对，目前只有月预算
CREATE TABLE IF NOT EXISTS setting (
    k VARCHAR(40) PRIMARY KEY,
    v VARCHAR(120)
);

-- 账本图标：前端取 /icons/books/<icon>.png，bk_main 是默认的「总账本」
ALTER TABLE ledger ADD COLUMN IF NOT EXISTS icon VARCHAR(32) DEFAULT 'bk_main';

-- 账本用哪些一级分类：没记录 = 全部分类都能用
CREATE TABLE IF NOT EXISTS ledger_category (
    ledger_id BIGINT      NOT NULL,
    cat_key   VARCHAR(40) NOT NULL,
    PRIMARY KEY (ledger_id, cat_key)
);




-- ================= 多用户 =================

-- 用户表：password 存 PBKDF2 摘要，不存明文
CREATE TABLE IF NOT EXISTS app_user (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(32)  NOT NULL,
    password   VARCHAR(200) NOT NULL,
    nickname   VARCHAR(32),
    is_demo    TINYINT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_app_user_name ON app_user(username);

-- 分类模板：新用户注册时从这里复制一份，各改各的互不影响
CREATE TABLE IF NOT EXISTS category_seed (
    cat_key  VARCHAR(40) NOT NULL,
    cat_name VARCHAR(40) NOT NULL,
    sub_key  VARCHAR(40) NOT NULL,
    sub_name VARCHAR(40) NOT NULL,
    kind     VARCHAR(8)  NOT NULL,
    sort_no  INT DEFAULT 0
);

-- 用户设置：原来是全局单行的 setting，改成按用户分隔
CREATE TABLE IF NOT EXISTS user_setting (
    user_id BIGINT      NOT NULL,
    k       VARCHAR(40) NOT NULL,
    v       VARCHAR(120),
    PRIMARY KEY (user_id, k)
);

-- 业务表补 user_id：老库里已有的数据默认归到 1 号用户
ALTER TABLE ledger     ADD COLUMN IF NOT EXISTS user_id BIGINT DEFAULT 1;
ALTER TABLE bill       ADD COLUMN IF NOT EXISTS user_id BIGINT DEFAULT 1;
ALTER TABLE budget_cat ADD COLUMN IF NOT EXISTS user_id BIGINT DEFAULT 1;
ALTER TABLE category   ADD COLUMN IF NOT EXISTS user_id BIGINT DEFAULT 1;
ALTER TABLE tag        ADD COLUMN IF NOT EXISTS user_id BIGINT DEFAULT 1;
ALTER TABLE account    ADD COLUMN IF NOT EXISTS user_id BIGINT DEFAULT 1;
ALTER TABLE goal       ADD COLUMN IF NOT EXISTS user_id BIGINT DEFAULT 1;
ALTER TABLE sched      ADD COLUMN IF NOT EXISTS user_id BIGINT DEFAULT 1;

CREATE INDEX IF NOT EXISTS idx_bill_user ON bill(user_id, ledger_id);
CREATE INDEX IF NOT EXISTS idx_ledger_user ON ledger(user_id);
CREATE INDEX IF NOT EXISTS idx_cat_user ON category(user_id);
-- 绑定的博客账号：填了之后，用这个博客用户名 + 博客密码也能登进这个账号
ALTER TABLE app_user ADD COLUMN IF NOT EXISTS halo_user VARCHAR(32);
CREATE INDEX IF NOT EXISTS idx_user_halo ON app_user(halo_user);

-- 新手引导：0 = 还没设过账本/预算，1 = 已经走过（老账号补列时按 1 算，不要被打扰）
ALTER TABLE app_user ADD COLUMN IF NOT EXISTS onboarded TINYINT DEFAULT 1;

-- AI 功能总开关：1 = 可用，0 = 用户自己关了。演示账号不看这列，后端直接判死
ALTER TABLE app_user ADD COLUMN IF NOT EXISTS ai_enabled TINYINT DEFAULT 1;
-- 多标签按逗号拼在 tag 里，老库只有 40 字符，扩到 200
ALTER TABLE bill       ALTER COLUMN tag VARCHAR(200);
