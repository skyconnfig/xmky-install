package com.wcpdoc.install.service;

import com.wcpdoc.install.entity.PageResult;

/**
 * 配置服务层
 * 
 * v1.0 zhanghc 2021年12月10日下午2:20:02
 */
public interface InstallService {

	/**
	 * 获取配置
	 * 
	 * v1.0 zhanghc 2021年12月10日上午9:55:09
	 * 
	 * @return PageResult
	 */
	PageResult get();

	/**
	 * 数据库安装
	 * 
	 * v1.0 zhanghc 2021年12月10日上午10:10:24
	 * 
	 * @return PageResult
	 */
	PageResult dbInstall();

	/**
	 * 数据库卸载
	 * 
	 * v1.0 zhanghc 2021年12月10日上午10:13:46
	 * 
	 * @return PageResult
	 */
	PageResult dbUninstall();

	/**
	 * 更新数据库端口
	 * 
	 * v1.0 zhanghc 2021年12月10日上午10:16:01
	 * 
	 * @param port
	 * @return PageResult
	 */
	PageResult dbPort(Integer port);

	/**
	 * 更新数据库密码
	 * 
	 * v1.0 zhanghc 2021年12月10日上午10:38:40
	 * 
	 * @return PageResult
	 */
	PageResult dbPwd();

	/**
	 * 更新服务端口
	 * 
	 * v1.0 zhanghc 2021年12月10日上午10:02:42
	 * 
	 * @param port
	 * @return PageResult
	 */
	PageResult serverPort(Integer port);

	/**
	 * 启动服务
	 * 
	 * v1.0 zhanghc 2021年12月10日上午10:02:42
	 * 
	 * @param port
	 * @return PageResult
	 */
	PageResult serverStart();

	/**
	 * 停止服务
	 * 
	 * v1.0 zhanghc 2021年12月15日下午2:59:21
	 * 
	 * @return PageResult
	 */
	PageResult serverStop();

	/**
	 * 对外IP
	 * 
	 * v1.0 zhanghc 2021年12月20日下午2:04:21 void
	 * 
	 * @return void
	 */
	PageResult serverIp(String ip);

	/**
	 * 添加防火墙规则（允许外网访问）
	 * 
	 * v1.0 zhanghc 2021年12月23日上午10:56:21
	 * 
	 * @param port
	 * @return PageResult
	 */
	PageResult firewallAddRule(Integer port);

	/**
	 * 删除防火墙规则（允许外网访问）
	 * 
	 * v1.0 zhanghc 2021年12月23日上午10:56:21
	 * 
	 * @return PageResult
	 */
	PageResult firewallDelRule();
}
