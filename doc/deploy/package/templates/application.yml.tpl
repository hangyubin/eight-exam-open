# ============================================================
# 爱考医院考试系统 - 生产环境配置（安装向导自动生成）
# 放在 eight-admin.jar 同级目录，文件名为 application.yml
# 加载方式（二选一，本文件同时满足）：
#   · 启动命令 --spring.config.additional-location=file:部署目录/backend/
#   · Java 项目管理器工作目录在 jar 同级时自动加载 file:./application.yml
# 说明：本文件非 profile 专属资源，因此可以出现 spring.profiles.active；
#       若改名为 application-prod.yml 则禁止写该键（Spring Boot 2.4+ 会启动失败）。
# ============================================================

spring:
  profiles:
    active: prod
  redis:
    host: __REDIS_HOST__
    port: __REDIS_PORT__
    database: 0
    password: '__REDIS_PASS__'
    timeout: 10s
    lettuce:
      pool:
        min-idle: 0
        max-idle: 8
        max-active: 8
        max-wait: -1ms

  datasource:
    type: com.alibaba.druid.pool.DruidDataSource
    driverClassName: com.mysql.cj.jdbc.Driver
    druid:
      master:
        url: jdbc:mysql://__DB_HOST__:__DB_PORT__/__DB_NAME__?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=GMT%2B8
        username: __DB_USER__
        password: '__DB_PASS__'
      slave:
        enabled: false
      initialSize: 5
      minIdle: 10
      maxActive: 20
      maxWait: 60000
      connectTimeout: 30000
      socketTimeout: 60000
      timeBetweenEvictionRunsMillis: 60000
      minEvictableIdleTimeMillis: 300000
      maxEvictableIdleTimeMillis: 900000
      validationQuery: SELECT 1 FROM DUAL
      testWhileIdle: true
      testOnBorrow: false
      testOnReturn: false
      webStatFilter:
        enabled: true
      statViewServlet:
        enabled: true
        allow:
        url-pattern: /druid/*
        login-username: eight
        login-password: '__DRUID_PASS__'
      filter:
        stat:
          enabled: true
          log-slow-sql: true
          slow-sql-millis: 1000
          merge-sql: true
        wall:
          config:
            multi-statement-allow: true

# 生产日志级别
logging:
  level:
    com.eight: info
    org.springframework: warn

# 文件上传目录（覆盖 jar 内置默认 /home/eight/uploadPath，与向导填写保持一致）
eight:
  profile: __UPLOAD_PATH__
