/**
 * 账号模块阅读顺序：
 * <ol>
 *   <li>controller/AuthController：HTTP入口。</li>
 *   <li>dto：请求与响应，不能把含密码哈希的Account直接返回。</li>
 *   <li>service/AuthService：注册、登录、退出业务与事务边界。</li>
 *   <li>mapper：MyBatis执行SQL；entity承载查询结果。</li>
 *   <li>security：认证过滤器与访问规则。</li>
 * </ol>
 *
 * 注册：JSON → DTO校验 → AuthService → BCrypt → 创建player与account → 提交事务。
 * 登录：JSON → 校验密码 → 随机Token → 保存摘要与UTC过期时间 → 返回原始Token。
 * 业务：Authorization头 → 过滤器查询会话与账号状态 → LoginPrincipal → /players/me。
 * 退出：认证后删除当前会话；已进入处理中的并发请求不会被强制中断。
 *
 * 注解是框架读取的元数据，不是普通注释：
 * {@code @RestController} 注册接口对象并输出响应正文；
 * {@code @RequestMapping/@PostMapping/@GetMapping} 定义路径和HTTP方法；
 * {@code @RequestBody} 把JSON转为对象，{@code @Valid} 触发校验；
 * {@code @NotBlank/@Size/@Pattern} 定义非空、长度和格式规则；
 * {@code @Service} 注册业务对象，单构造方法自动注入依赖；
 * {@code @Mapper} 注册数据库代理，{@code @Param} 定义SQL参数名；
 * {@code @Transactional} 定义事务边界（通过Spring代理调用才生效）；
 * {@code @Configuration/@Bean} 定义配置与容器对象；
 * {@code @Value} 读取配置，{@code @AuthenticationPrincipal} 获取已认证身份；
 * {@code @RestControllerAdvice/@ExceptionHandler} 统一处理接口异常。
 *
 * 本地使用前：在Navicat执行sql/create-auth.sql，然后重启服务。
 * 此版本不做自动续期、密码修改、登录限流或跨服会话缓存。
 * 公网部署前应配置HTTPS及认证入口限流；不要记录请求中的密码和Token。
 */
package com.golden.server.auth;
