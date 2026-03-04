-- Shop 数据库建表脚本
-- 执行前请先创建数据库：CREATE DATABASE shop DEFAULT CHARACTER SET utf8mb4;

CREATE DATABASE IF NOT EXISTS shop DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE shop;

-- 用户表
-- stat: 0=未验证, 1=正常, 2=受限, 3=已删除
CREATE TABLE `user` (
    `id`       INT          NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(64)  NOT NULL UNIQUE,
    `password` VARCHAR(128) NOT NULL,
    `nickname` VARCHAR(64)  DEFAULT NULL,
    `email`    VARCHAR(128) NOT NULL UNIQUE,
    `phone`    BIGINT       DEFAULT NULL,
    `ctime`    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `utime`    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `stat`     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 游戏表
-- stat: 0=预发布, 1=已上线, 2=已下架
CREATE TABLE `game` (
    `id`        INT          NOT NULL AUTO_INCREMENT,
    `creater`   VARCHAR(64)  NOT NULL,
    `name`      VARCHAR(128) NOT NULL,
    `desc`      TEXT         DEFAULT NULL,
    `systemcfg` TEXT         DEFAULT NULL,
    `price`     DOUBLE       NOT NULL DEFAULT 0,
    `discount`  DOUBLE       NOT NULL DEFAULT 1,
    `ctime`     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `utime`     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `stat`      TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 分类表
CREATE TABLE `kind` (
    `id`   INT         NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(64) NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 游戏-分类关联表
CREATE TABLE `kindmapper` (
    `game` INT NOT NULL,
    `kind` INT NOT NULL,
    PRIMARY KEY (`game`, `kind`),
    FOREIGN KEY (`game`) REFERENCES `game`(`id`),
    FOREIGN KEY (`kind`) REFERENCES `kind`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 标签表
CREATE TABLE `tag` (
    `id`   INT         NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(64) NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 游戏-标签关联表
CREATE TABLE `tagmapper` (
    `game` INT NOT NULL,
    `tag`  INT NOT NULL,
    PRIMARY KEY (`game`, `tag`),
    FOREIGN KEY (`game`) REFERENCES `game`(`id`),
    FOREIGN KEY (`tag`)  REFERENCES `tag`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 游戏图片表
CREATE TABLE `img` (
    `game` INT          NOT NULL,
    `img`  VARCHAR(256) NOT NULL,
    FOREIGN KEY (`game`) REFERENCES `game`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 激活码表
-- stat: 0=未使用, 1=已使用
CREATE TABLE `code` (
    `id`   INT          NOT NULL AUTO_INCREMENT,
    `item` INT          DEFAULT NULL,
    `uid`  INT          DEFAULT NULL,
    `code` VARCHAR(128) NOT NULL UNIQUE,
    `stat` TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    FOREIGN KEY (`uid`) REFERENCES `user`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 订单表
-- stat: 0=待支付, 1=已支付, 2=已取消
CREATE TABLE `order` (
    `id`    INT       NOT NULL AUTO_INCREMENT,
    `uid`   INT       NOT NULL,
    `price` DOUBLE    NOT NULL DEFAULT 0,
    `ctime` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `utime` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `stat`  TINYINT   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    FOREIGN KEY (`uid`) REFERENCES `user`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 订单子项表
CREATE TABLE `orderitem` (
    `id`    INT       NOT NULL AUTO_INCREMENT,
    `gid`   INT       NOT NULL,
    `price` DOUBLE    NOT NULL DEFAULT 0,
    `code`  INT       DEFAULT NULL,
    `ctime` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `utime` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    FOREIGN KEY (`gid`)  REFERENCES `game`(`id`),
    FOREIGN KEY (`code`) REFERENCES `code`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 订单-子项关联表
CREATE TABLE `ordermapper` (
    `order` INT NOT NULL,
    `item`  INT NOT NULL,
    PRIMARY KEY (`order`, `item`),
    FOREIGN KEY (`order`) REFERENCES `order`(`id`),
    FOREIGN KEY (`item`)  REFERENCES `orderitem`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Token 表（会话令牌）
-- stat: 0=有效, 1=已过期
CREATE TABLE `token` (
    `uid`          INT          NOT NULL,
    `token`        VARCHAR(128) NOT NULL,
    `expired_time` TIMESTAMP    NOT NULL,
    `ip`           VARCHAR(64)  DEFAULT NULL,
    `device`       VARCHAR(256) DEFAULT NULL,
    `ctime`        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `stat`         TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`token`),
    FOREIGN KEY (`uid`) REFERENCES `user`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 邮箱验证码表
CREATE TABLE `validatecode` (
    `email`  VARCHAR(128) NOT NULL,
    `code`   VARCHAR(32)  NOT NULL,
    `ctime`  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 初始分类数据（可选）
INSERT INTO `kind` (`name`) VALUES ('动作'), ('角色扮演'), ('策略'), ('射击'), ('冒险'), ('体育'), ('模拟'), ('独立');

-- 初始标签数据（可选）
INSERT INTO `tag` (`name`) VALUES ('多人'), ('单人'), ('开放世界'), ('像素风'), ('科幻'), ('奇幻'), ('恐怖'), ('休闲');
