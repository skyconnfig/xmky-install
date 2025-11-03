package com.wcpdoc.service.impl;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import javax.script.Bindings;
import javax.script.ScriptContext;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;

import org.apache.commons.configuration.HierarchicalINIConfiguration;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.Yaml;

import com.wcpdoc.install.entity.PageResult;
import com.wcpdoc.install.entity.PageResultEx;
import com.wcpdoc.install.exception.MyException;
import com.wcpdoc.install.service.InstallService;
import com.wcpdoc.install.util.StringUtil;
import com.wcpdoc.install.util.ValidateUtil;

/**
 * 配置服务层实现
 * 
 * v1.0 zhanghc 2021年12月10日下午2:20:02
 */
public class InstallServiceImpl implements InstallService {
	private static final Logger log = LoggerFactory.getLogger(InstallServiceImpl.class);

	private static final String USER_DIR = System.getProperty("user.dir");

	private static final File H5_CFG_FILE = new File(String.format("%s/xmky-exam/h5/config.js", USER_DIR));
	private static final File M_CFG_FILE = new File(String.format("%s/xmky-exam/m/static/config.js", USER_DIR));

	private static final File SERVER_YML_FILE = new File(
			String.format("%s/xmky-exam/config/application.yml", USER_DIR));
	private static final Integer SERVER_PORT_DEFAULT = 8000;

	private static final String DB_SERVER_NAME = "MYSQL_EXAM";
	private static final File DB_INI_FILE = new File(String.format("%s/mysql7/my.ini", USER_DIR));
	private static final Integer DB_PORT = 8306;

	private static final String FIREWALL_RULL_NAME = "EXAM_SERVER";

	public PageResult get() {
		try {
			Map<String, Object> yml = getYml();

			@SuppressWarnings("unchecked")
			Map<String, Object> server = (Map<String, Object>) yml.get("server");
			Integer serverPort = (Integer) server.get("port");

			@SuppressWarnings("unchecked")
			Map<String, Object> spring = (Map<String, Object>) yml.get("spring");
			@SuppressWarnings("unchecked")
			Map<String, Object> datasource = (Map<String, Object>) spring.get("datasource");
			String dbUsername = (String) datasource.get("username");
			String dbPassword = (String) datasource.get("password");
			dbPassword = ValidateUtil.isValid(dbPassword) ? "******" : null;
			Integer dbPort = getIni().getInteger("mysqld.port", DB_PORT);

			ScriptEngine engine = getJsEngine();
			String confJs = FileUtils.readFileToString(H5_CFG_FILE, "utf-8");
			String fun = String.format("var window = {}; %s;function getUrl() {return window.domain.url}; getUrl();",
					confJs);
			String url = (String) engine.eval(fun);
			String serverIp = url.substring(url.indexOf("//") + 2, url.lastIndexOf(":"));

			return PageResultEx.ok().addAttr("dbServerName", DB_SERVER_NAME).addAttr("dbPort", dbPort)
					.addAttr("dbState", checkPort("127.0.0.1", dbPort)).addAttr("dbUsername", dbUsername)
					.addAttr("dbPassword", dbPassword).addAttr("serverIp", serverIp).addAttr("serverPort", serverPort)
					.addAttr("serverState", checkPort("127.0.0.1", serverPort));
		} catch (Exception e) {
			log.error("获取配置错误：", e);
			return PageResultEx.err();
		}
	}

	private ScriptEngine getJsEngine() {
		ScriptEngine engine = new ScriptEngineManager().getEngineByName("javascript");
		Bindings prams = engine.createBindings();
		engine.setBindings(prams, ScriptContext.ENGINE_SCOPE);
		return engine;
	}

	public PageResult dbInstall() {
		try {
			PageResultEx pageResult = (PageResultEx) cmdExec(
					String.format("mysqld -install %s & net start %s", DB_SERVER_NAME, DB_SERVER_NAME));
			@SuppressWarnings("unchecked")
			List<String> logStrList = (List<String>) pageResult.getData();

			if (logStrList.toString().contains("The service already exists!")) {
				throw new MyException("数据库服务已启动");
			}

			if (pageResult.getCode() != 200) {
				throw new MyException(pageResult.getMsg());
			}

			return PageResult.ok();
		} catch (MyException e) {
			log.error("数据库安装失败：{}。尝试安装mysql7\\vcredist_x64.exe后在试。", e.getMessage());
			return PageResult.err().msg(e.getMessage() + "。尝试安装mysql7\\vcredist_x64.exe后在试。");
		} catch (Exception e) {
			log.error("数据库安装失败：{}。尝试安装mysql7\\vcredist_x64.exe后在试。", e);
			return PageResult.err();
		}
	}

	public PageResult dbUninstall() {
		try {
			PageResultEx pageResult = (PageResultEx) cmdExec(
					String.format("net stop %s & mysqld -remove %s", DB_SERVER_NAME, DB_SERVER_NAME));
			@SuppressWarnings("unchecked")
			List<String> logStrList = (List<String>) pageResult.getData();

			if (logStrList.toString().contains("The service doesn't exist!")) {
				throw new MyException("数据库服务已关闭");
			}

			if (pageResult.getCode() != 200) {
				throw new MyException(pageResult.getMsg());
			}

			return PageResult.ok();
		} catch (MyException e) {
			log.error("数据库卸载失败：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("数据库卸载失败：", e);
			return PageResult.err();
		}
	}

	public PageResult dbPort(Integer port) {
		try {
			// 校验数据有效性
			port = port == null ? DB_PORT : port;

			// 更新数据库配置文件
			HierarchicalINIConfiguration iniConf = getIni();
			iniConf.setProperty("mysqld.port", port);
			iniConf.save();

			// 更新服务配置文件
			Map<String, Object> yml = getYml();
			@SuppressWarnings("unchecked")
			Map<String, Object> spring = (Map<String, Object>) yml.get("spring");
			@SuppressWarnings("unchecked")
			Map<String, Object> datasource = (Map<String, Object>) spring.get("datasource");
			datasource.put("url", String.format(
					"jdbc:p6spy:mysql://127.0.0.1:%s/xmky_exam?useUnicode=true&characterEncoding=utf-8&serverTimezone=GMT%%2B8&useSSL=false",
					port));
			FileUtils.write(SERVER_YML_FILE, new Yaml().dumpAsMap(yml), "utf-8");

			// 重启数据库服务
			PageResultEx pageResult = (PageResultEx) cmdExec(
					String.format("net stop %s & net start %s", DB_SERVER_NAME, DB_SERVER_NAME));
			@SuppressWarnings("unchecked")
			List<String> logStrList = (List<String>) pageResult.getData();

			if (logStrList.toString().contains("服务名无效")) {
				throw new MyException("数据库服务已关闭");
			}

			if (pageResult.getCode() != 200) {
				throw new MyException(pageResult.getMsg());
			}

			return PageResult.ok();
		} catch (MyException e) {
			log.error("更新数据库端口失败：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("更新数据库端口失败：", e);
			return PageResult.err();
		}
	}

	public PageResult dbPwd() {
		File batchFile = new File("update_mysql_pwd.sql");
		try {
			// 从配置文件中获取数据库账号密码端口号
			Map<String, Object> yml = getYml();
			@SuppressWarnings("unchecked")
			Map<String, Object> spring = (Map<String, Object>) yml.get("spring");
			@SuppressWarnings("unchecked")
			Map<String, Object> datasource = (Map<String, Object>) spring.get("datasource");
			String dbUsername = (String) datasource.get("username");
			String dbPassword = (String) datasource.get("password");
			String newDbPassword = StringUtil.getRandomStr(32);

			Integer dbPort = getIni().getInteger("mysqld.port", DB_PORT);

			// 更新数据库密码
			FileUtils.write(batchFile, String.format(
					"update mysql.User set authentication_string=password('%s') where User='%s';flush privileges;",
					newDbPassword, dbUsername), // 命令大小写不要变更，linux下默认为敏感
					"UTF-8");

			PageResultEx pageResult = (PageResultEx) cmdExec(String.format("mysql -u%s -p%s -P %s < %s", dbUsername,
					dbPassword, dbPort, batchFile.getAbsolutePath()));// 指定端口更新，因为有可能有多个mysql
			@SuppressWarnings("unchecked")
			List<String> logStrList = (List<String>) pageResult.getData();
			if (logStrList.toString().contains("ERROR 1045 (28000)")) {
				throw new MyException("原始密码错误");
			}
			if (logStrList.toString().contains("ERROR 2003 (HY000)")) {
				throw new MyException("数据库服务已关闭");
			}

			if (pageResult.getCode() != 200) {
				throw new MyException(pageResult.getMsg());
			}

			// 更新服务配置文件
			datasource.put("password", newDbPassword);
			FileUtils.write(SERVER_YML_FILE, new Yaml().dumpAsMap(yml), "utf-8");

			return PageResultEx.ok().msg(String.format("新密码：%s", newDbPassword));
		} catch (MyException e) {
			log.error("更新数据库密码错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("更新数据库密码错误：", e);
			return PageResult.err();
		} finally {
			batchFile.delete();
		}
	}

	public PageResult serverPort(Integer port) {
		try {
			// 校验数据有效性
			Integer serverPort = port == null ? SERVER_PORT_DEFAULT : port;

			// 更新服务端口
			Map<String, Object> yml = getYml();
			@SuppressWarnings("unchecked")
			Map<String, Object> server = (Map<String, Object>) yml.get("server");
			Integer oldPort = (Integer) server.get("port");
			server.put("port", serverPort);
			FileUtils.write(SERVER_YML_FILE, new Yaml().dumpAsMap(yml), "utf-8");// 更改后端端口

			ScriptEngine engine = getJsEngine();
			String jsConf = FileUtils.readFileToString(H5_CFG_FILE, "utf-8");
			String fun = String.format("var window = {}; %s;function getUrl() {return window.domain.url}; getUrl();",
					jsConf);
			String url = (String) engine.eval(fun);// http://192.168.9.194:8000/api/
			String serverIp = url.substring(url.indexOf("//") + 2, url.lastIndexOf(":"));
			jsConf = String.format("window.domain = {url: 'http://%s:%s/api/',}", serverIp, serverPort);

			try {
				FileUtils.write(H5_CFG_FILE, jsConf, "utf-8");
			} catch (IOException e) {
				throw new MyException("写入ip到h5/conf.js失败");
			}

			jsConf = String.format("window.server = {BASE_URL: 'http://%s:%s/api',}", serverIp, serverPort);
			try {
				FileUtils.write(M_CFG_FILE, jsConf, "utf-8");
			} catch (IOException e) {
				throw new MyException("写入ip到m/static/conf.js失败");
			}

			// 如果当前服务已开启，则重启服务
			if (checkPort("127.0.0.1", oldPort)) {
				PageResult pageResult = serverStop();
				if (pageResult.getCode() != 200) {
					throw new MyException(pageResult.getMsg());
				}

				pageResult = serverStart();
				if (pageResult.getCode() != 200) {
					throw new MyException(pageResult.getMsg());
				}
			}
			return PageResult.ok();
		} catch (MyException e) {
			log.error("更新服务端口错误：{}", e.getMessage());
			return PageResult.err();
		} catch (Exception e) {
			log.error("更新服务端口错误：", e);
			return PageResult.err();
		}
	}

	public PageResult serverStart() {
		try {
			// 启动jar包程序
			File serverDir = new File(String.format("%s/xmky-exam", USER_DIR));
			Collection<File> listFiles = FileUtils.listFiles(serverDir, new String[] { "jar" }, false);
			File warFile = listFiles.iterator().next();

			new Thread(new Runnable() {
				@Override
				public void run() {// 程序启动日志不要打印了，它本身自带日志
					cmdExec(String.format("java -Dfile.encoding=UTF-8 -jar %s", warFile.getName()),
							warFile.getParentFile(), "UTF-8", false);// 异步执行，因为该程序不会停止，不会再往下执行
				}
			}).start();

			// 检测是否启动
			Map<String, Object> yml = getYml();
			@SuppressWarnings("unchecked")
			Map<String, Object> server = (Map<String, Object>) yml.get("server");
			Integer serverPort = (Integer) server.get("port");

			for (int i = 0; i < 60; i++) {
				if (checkPort("127.0.0.1", serverPort)) {// 如果1分钟未启动，提示启动超时
					return PageResult.ok();
				}

				Thread.sleep(1 * 1000);
			}

			throw new MyException("启动超时");
		} catch (MyException e) {
			log.error("启动服务错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("启动服务错误：", e);
			return PageResult.err();
		}
	}

	@Override
	public PageResult serverStop() {
		try {
			File file = new File(String.format("%s/xmky-exam/application.pid", USER_DIR));
			String pid = FileUtils.readFileToString(file, "utf-8");
			PageResultEx pageResult = (PageResultEx) cmdExec(String.format("taskkill /f /PID %s", pid));
			@SuppressWarnings("unchecked")
			List<String> logStrList = (List<String>) pageResult.getData();
			if (logStrList.toString().contains("没有找到进程")) {
				throw new MyException("不能结束程序，可能问题为服务端口被其他程序使用中");
			}
			if (pageResult.getCode() != 200) {
				throw new MyException(pageResult.getMsg());
			}

			return PageResult.ok();
		} catch (MyException e) {
			log.error("停止服务错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("停止服务错误：", e);
			return PageResult.err();
		}
	}

	@Override
	public PageResult serverIp(String ip) {
		try {
			PageResultEx pageResult = (PageResultEx) get();
			if (pageResult.getCode() != 200) {
				throw new MyException(pageResult.getMsg());
			}

			@SuppressWarnings("unchecked")
			Map<String, Object> data = (Map<String, Object>) pageResult.getData();
			Integer serverPort = (Integer) data.get("serverPort");
			String jsConf = String.format("window.domain = {url: 'http://%s:%s/api/',}", ip, serverPort);

			try {
				FileUtils.write(H5_CFG_FILE, jsConf, "utf-8");
			} catch (IOException e) {
				throw new MyException("写入ip到h5/conf.js失败");
			}

			jsConf = String.format("window.server = {BASE_URL: 'http://%s:%s/api',}", ip, serverPort);
			try {
				FileUtils.write(M_CFG_FILE, jsConf, "utf-8");
			} catch (IOException e) {
				throw new MyException("写入ip到m/static/conf.js失败");
			}

			return PageResult.ok();
		} catch (MyException e) {
			log.error("启动服务错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("启动服务错误：", e);
			return PageResult.err();
		}
	}

	@SuppressWarnings("unchecked")
	@Override
	public PageResult firewallAddRule(Integer port) {
		try {
			String cmd = String.format("netsh advfirewall firewall show rule name=\"%s\"", FIREWALL_RULL_NAME);
			PageResultEx pageResult = (PageResultEx) cmdExec(cmd);
			/**
			 * 
			 * 规则名称: EXAM_SERVER
			 * ---------------------------------------------------------------------- 已启用: 是
			 * 方向: 入 配置文件: 域,专用,公用 分组: 本地 IP: 任何 远程 IP: 任何 协议: TCP 本地端口: 8000 远程端口: 任何 边缘遍历:
			 * 否 操作: 允许 确定。
			 */
			List<String> logStrList = (List<String>) pageResult.getData();
			if (logStrList.toString().contains("请确保该服务正在运行")) {
				throw new MyException("防火墙未启用，可以正常访问");
			}
			if (!logStrList.toString().contains("没有与指定标准相匹配的规则")) {
				throw new MyException("规则已添加");
			}
			if (logStrList.toString().contains(FIREWALL_RULL_NAME)) {
				throw new MyException("规则已添加");
			}
			// if (pageResult.code != 200) {// 提示“没有与指定标准相匹配的规则”时，返回值为异常结束。应该允许往下执行
			// throw new MyException(pageResult.getMsg());
			// }

			cmd = String.format(
					"netsh advfirewall firewall add rule name=\"%s\" protocol=TCP dir=in localport=%s action=allow",
					FIREWALL_RULL_NAME, port);
			pageResult = (PageResultEx) cmdExec(cmd);
			logStrList = (List<String>) pageResult.getData();
			if (pageResult.getCode() != 200) {
				throw new MyException(pageResult.getMsg());
			}
			return PageResult.ok();
		} catch (MyException e) {
			log.error("添加防火墙规则错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("添加防火墙规则错误：", e);
			return PageResult.err();
		}
	}

	@Override
	public PageResult firewallDelRule() {
		try {
			String cmd = String.format("netsh advfirewall firewall delete rule name=\"%s\"", FIREWALL_RULL_NAME);
			PageResultEx pageResult = (PageResultEx) cmdExec(cmd);
			@SuppressWarnings("unchecked")
			List<String> logStrList = (List<String>) pageResult.getData();
			if (logStrList.toString().contains("请确保该服务正在运行")) {
				throw new MyException("防火墙未启用，可以正常访问");
			}
			if (logStrList.toString().contains("没有与指定标准相匹配的规则")) {
				throw new MyException("规则未添加");
			}

			if (pageResult.getCode() != 200) {
				throw new MyException(pageResult.getMsg());
			}
			return PageResult.ok();
		} catch (MyException e) {
			log.error("删除防火墙规则错误：{}", e.getMessage());
			return PageResult.err().msg(e.getMessage());
		} catch (Exception e) {
			log.error("删除防火墙规则错误：", e);
			return PageResult.err();
		}
	}

	/**
	 * 批处理命令
	 * 
	 * v1.0 zhanghc 2021年12月10日上午11:14:35
	 * 
	 * @param cmd
	 * @param dir 工作目录
	 * @return
	 * @throws MyException PageResult
	 */
	private PageResult cmdExec(String cmd, File dir, String charset, boolean print) throws MyException {
		log.info("执行命令：{}", cmd);
		Process process = null;
		List<String> logStrList = new ArrayList<>();
		try {
			List<String> execCmd = new ArrayList<>(3);
			execCmd.add("cmd");
			execCmd.add("/c");
			execCmd.add(cmd);
			ProcessBuilder processBuilder = new ProcessBuilder(execCmd);
			processBuilder.redirectErrorStream(true);// 错误流重定向到标准输入流，不管正常错误处理一个流就可以了
			if (dir != null) {
				processBuilder.directory(dir);
			}
			String wkBin = new File("wkhtmltox/bin").getAbsolutePath();
			String mysqlBin = new File("mysql7/bin").getAbsolutePath();
			String jreBin = new File("jre8/bin").getAbsolutePath();
			Map<String, String> env = processBuilder.environment();
			env.put("PATH", wkBin + ";" + mysqlBin + ";" + jreBin + ";" + System.getenv().get("Path"));

			process = processBuilder.start();
			BufferedReader bufferedReader = new BufferedReader(
					new InputStreamReader(process.getInputStream(), charset));
			String line;
			while ((line = bufferedReader.readLine()) != null) {
				if (print) {
					log.info(line);
				}
				logStrList.add(line);
			}

			boolean succ = process.waitFor(1, TimeUnit.SECONDS);
			if (!succ) {// processImpl实现类第一行if (getExitCodeProcess(handle) != STILL_ACTIVE) return true;
				throw new MyException("超时中断");// 超时在下面判断，目前测试一直返回true，目前不影响正常业务。
			}

			if (process.exitValue() != 0) {
				throw new MyException("异常结束");
			}

			return PageResultEx.ok().data(logStrList);
		} catch (Exception e) {
			return PageResultEx.err().data(logStrList).msg(e.getMessage());
		} finally {
			IOUtils.closeQuietly(process.getInputStream());
			IOUtils.closeQuietly(process.getOutputStream());
			IOUtils.closeQuietly(process.getErrorStream());
			process.destroy();
		}
	}

	/**
	 * 批处理命令
	 * 
	 * v1.0 zhanghc 2021年12月10日上午11:14:35
	 * 
	 * @param cmd
	 * @return
	 * @throws MyException PageResult
	 */
	private PageResult cmdExec(String cmd) throws MyException {
		return cmdExec(cmd, null, "GBK", true);// 默认win gbk，java启动用utf8
	}

	/**
	 * 获取yml配置
	 * 
	 * v1.0 zhanghc 2021年12月10日上午9:55:56
	 * 
	 * @return Map<String,Object>
	 */
	private Map<String, Object> getYml() {
		Yaml yaml = new Yaml();
		try (FileInputStream fis = new FileInputStream(SERVER_YML_FILE)) {
			return yaml.load(fis);
		} catch (Exception e) {
			log.error("获取yml错误：", e);
			throw new MyException(e.getMessage());
		}
	}

	/**
	 * 获取ini配置
	 * 
	 * v1.0 zhanghc 2021年12月10日上午9:55:56
	 * 
	 * @return Map<String,Object>
	 */
	private HierarchicalINIConfiguration getIni() {
		try {
			HierarchicalINIConfiguration iniConf = new HierarchicalINIConfiguration(DB_INI_FILE);
			return iniConf;
		} catch (Exception e) {
			log.error("获取ini错误：", e);
			throw new MyException(e.getMessage());
		}
	}

	/**
	 * 检查端口是否被占用
	 * 
	 * v1.0 zhanghc 2021年12月10日下午1:42:18
	 * 
	 * @param ip
	 * @param port
	 * @return boolean
	 */
	private static boolean checkPort(String ip, Integer port) {
		Socket socket = new Socket();
		try {
			socket.connect(new InetSocketAddress(ip, port), 1000);
			return true;
		} catch (Exception e) {
			return false;
		} finally {
			try {
				socket.close();
			} catch (IOException e) {

			}
		}
	}
}
