package com.wcpdoc;

import java.awt.Desktop;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.net.URI;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.wcpdoc.install.entity.PageResult;
import com.wcpdoc.install.entity.PageResultEx;
import com.wcpdoc.install.service.InstallService;
import com.wcpdoc.install.util.ValidateUtil;
import com.wcpdoc.service.impl.InstallServiceImpl;

/**
 * 系统配置应用程序
 * 
 * v1.0 zhanghc 2021年12月17日下午1:18:49
 */
public class Application extends JFrame {
	private static final long serialVersionUID = 1L;
	private static final Logger log = LoggerFactory.getLogger(Application.class);
	private InstallService confService = new InstallServiceImpl();

	private JPanel contentPane;
	private JButton dbStartBtn = new JButton("启动");
	private JButton dbPortBtn = new JButton("端口");
	private JButton dbUpdatePwdBtn = new JButton("更新密码");
	private JLabel msgLabel = new JLabel("检测中，请等待...");

	private JButton serverBtn = new JButton("启动");
	private JButton serverPortBtn = new JButton("端口");
	private JButton serverShowBtn = new JButton("访问服务");

	private JButton serverIpBtn = new JButton("请输入对外访问的ip或域名");

	public static void main(String[] args) {
		EventQueue.invokeLater(new Runnable() {
			public void run() {
				try {
					Application frame = new Application();
					frame.setVisible(true);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		});
	}

	public Application() {
		try {
			UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
		} catch (Exception e) {
			log.error("设置windows主题风格失败");
		}
		setIconImage(Toolkit.getDefaultToolkit().getImage(Application.class.getResource("/res/logo.png")));
		setTitle("小猫开源");
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setBounds(100, 100, 466, 271);
		contentPane = new JPanel();
		contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
		setContentPane(contentPane);
		contentPane.setLayout(null);

		JLabel label_2 = new JLabel("小猫考试 - 安装程序");
		label_2.setFont(new Font("宋体", Font.BOLD, 18));
		label_2.setBounds(136, 25, 240, 15);
		contentPane.add(label_2);

		JLabel lblNewLabel = new JLabel("数据库：");
		lblNewLabel.setBounds(49, 80, 64, 23);
		contentPane.add(lblNewLabel);

		dbStartBtn.setEnabled(false);
		dbStartBtn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				// 禁用按钮
				dbStartBtn.setEnabled(false);
				dbPortBtn.setEnabled(false);
				dbUpdatePwdBtn.setEnabled(false);
				getRootPane().requestFocusInWindow();

				// 执行数据库操作
				PageResult pageResult = null;
				if (e.getActionCommand().equals("启动")) {
					pageResult = confService.dbInstall();
				} else {
					pageResult = confService.dbUninstall();
				}

				JOptionPane.showMessageDialog(null, pageResult.getMsg(), "提示消息", JOptionPane.INFORMATION_MESSAGE);

				// 更新按钮状态
				refresh();
			}
		});
		dbStartBtn.setBounds(123, 80, 64, 23);
		contentPane.add(dbStartBtn);

		dbPortBtn.setEnabled(false);
		dbPortBtn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				// 校验数据有效性
				String port = JOptionPane.showInputDialog(null, "请输入新端口：", "确认消息", JOptionPane.PLAIN_MESSAGE);
				if (!ValidateUtil.isValid(port)) {
					return;
				}

				try {
					Integer.parseInt(port);
				} catch (Exception e1) {
					JOptionPane.showMessageDialog(null, "请输入数字", "提示消息", JOptionPane.INFORMATION_MESSAGE);
					return;
				}

				// 禁用按钮
				dbStartBtn.setEnabled(false);
				dbPortBtn.setEnabled(false);
				dbUpdatePwdBtn.setEnabled(false);
				getRootPane().requestFocusInWindow();

				// 执行数据库操作
				PageResult pageResult = confService.dbPort(Integer.parseInt(port));
				JOptionPane.showMessageDialog(null, pageResult.getMsg(), "提示消息", JOptionPane.INFORMATION_MESSAGE);

				// 更新按钮状态
				refresh();
			}
		});
		dbPortBtn.setBounds(216, 80, 80, 23);
		contentPane.add(dbPortBtn);

		dbUpdatePwdBtn.setEnabled(false);
		dbUpdatePwdBtn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				// 禁用按钮
				dbStartBtn.setEnabled(false);
				dbPortBtn.setEnabled(false);
				dbUpdatePwdBtn.setEnabled(false);
				getRootPane().requestFocusInWindow();

				// 执行数据库操作
				PageResult pageResult = confService.dbPwd();
				JOptionPane.showMessageDialog(null, pageResult.getMsg(), "提示消息", JOptionPane.INFORMATION_MESSAGE);

				// 更新按钮状态
				refresh();
			}
		});
		dbUpdatePwdBtn.setBounds(324, 80, 93, 23);
		contentPane.add(dbUpdatePwdBtn);

		JLabel label_1 = new JLabel("考试服务：");
		label_1.setBounds(38, 120, 65, 23);
		contentPane.add(label_1);

		serverBtn.setEnabled(false);
		serverBtn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				// 禁用按钮
				serverBtn.setEnabled(false);
				serverPortBtn.setEnabled(false);
				serverShowBtn.setEnabled(false);
				getRootPane().requestFocusInWindow();
				revalidate();
				// 执行操作
				PageResult pageResult = null;
				if (e.getActionCommand().equals("启动")) {
					pageResult = confService.serverStart();
				} else {
					pageResult = confService.serverStop();
				}

				JOptionPane.showMessageDialog(null, pageResult.getMsg(), "提示消息", JOptionPane.INFORMATION_MESSAGE);

				// 更新按钮状态
				refresh();
			}
		});
		serverBtn.setBounds(123, 120, 64, 23);
		contentPane.add(serverBtn);

		serverPortBtn.setEnabled(false);
		serverPortBtn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				// 校验数据有效性
				String port = JOptionPane.showInputDialog(null, "请输入新端口：", "确认消息", JOptionPane.PLAIN_MESSAGE);
				if (!ValidateUtil.isValid(port)) {
					return;
				}

				try {
					Integer.parseInt(port);
				} catch (Exception e1) {
					JOptionPane.showMessageDialog(null, "请输入数字", "提示消息", JOptionPane.INFORMATION_MESSAGE);
					return;
				}

				// 禁用按钮
				serverBtn.setEnabled(false);
				serverPortBtn.setEnabled(false);
				serverShowBtn.setEnabled(false);
				getRootPane().requestFocusInWindow();

				// 执行数据库操作
				PageResult pageResult = confService.serverPort(Integer.parseInt(port));
				JOptionPane.showMessageDialog(null, pageResult.getMsg(), "提示消息", JOptionPane.INFORMATION_MESSAGE);

				// 更新按钮状态
				refresh();
			}
		});
		serverPortBtn.setBounds(216, 120, 80, 23);
		contentPane.add(serverPortBtn);

		msgLabel.setFont(new Font("宋体", Font.BOLD, 12));
		msgLabel.setBounds(171, 47, 161, 23);
		contentPane.add(msgLabel);

		serverShowBtn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Desktop desktop = Desktop.getDesktop();
				String url = String.format("http://%s:%s", serverIpBtn.getText(), serverPortBtn.getText());
				if (!(Desktop.isDesktopSupported() && desktop.isSupported(Desktop.Action.BROWSE))) {
					JOptionPane.showMessageDialog(null, String.format("打开浏览器访问：%s", url), "提示消息",
							JOptionPane.INFORMATION_MESSAGE);
					return;
				}
				try {
					desktop.browse(new URI(url));
				} catch (Exception e1) {
					JOptionPane.showMessageDialog(null, String.format("打开浏览器访问：%s", url), "提示消息",
							JOptionPane.INFORMATION_MESSAGE);
				}
			}
		});
		serverShowBtn.setEnabled(false);
		serverShowBtn.setBounds(324, 120, 93, 23);
		contentPane.add(serverShowBtn);

		JLabel label = new JLabel("外网访问：");
		label.setBounds(38, 159, 65, 23);
		contentPane.add(label);

		serverIpBtn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				// 校验数据有效性
				String ip = JOptionPane.showInputDialog(null, "请输入外网访问的IP或域名（无需输入http:// 端口）：", "确认消息",
						JOptionPane.PLAIN_MESSAGE);
				if (!ValidateUtil.isValid(ip)) {
					return;
				}

				// 禁用按钮
				serverIpBtn.setEnabled(false);
				getRootPane().requestFocusInWindow();

				// 更新ip
				PageResult pageResult = confService.serverIp(ip);
				JOptionPane.showMessageDialog(null, pageResult.getMsg(), "提示消息", JOptionPane.INFORMATION_MESSAGE);

				// 更新按钮状态
				refresh();
			}
		});
		serverIpBtn.setEnabled(false);
		serverIpBtn.setBounds(123, 159, 294, 23);
		contentPane.add(serverIpBtn);

		JLabel label_3 = new JLabel("防火墙规则：");
		label_3.setBounds(27, 192, 80, 23);
		contentPane.add(label_3);

		JButton button = new JButton("允许外网访问服务");
		button.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				PageResult pageResult = confService.firewallAddRule(Integer.parseInt(serverPortBtn.getText()));
				JOptionPane.showMessageDialog(null, pageResult.getMsg(), "提示消息", JOptionPane.INFORMATION_MESSAGE);
			}
		});
		button.setBounds(123, 192, 131, 23);
		contentPane.add(button);

		JButton button_1 = new JButton("恢复默认规则");
		button_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				PageResult pageResult = confService.firewallDelRule();
				JOptionPane.showMessageDialog(null, pageResult.getMsg(), "提示消息", JOptionPane.INFORMATION_MESSAGE);
			}
		});
		button_1.setBounds(279, 192, 138, 23);
		contentPane.add(button_1);

		refresh();
	}

	private void refresh() {
		new Thread(new Runnable() {
			@Override
			public void run() {
				PageResultEx pageResult = (PageResultEx) confService.get();
				@SuppressWarnings("unchecked")
				Map<String, Object> data = (Map<String, Object>) pageResult.getData();

				SwingUtilities.invokeLater(() -> {

					if ((boolean) data.get("dbState")) {
						dbStartBtn.setText("停止");
					} else {
						dbStartBtn.setText("启动");
					}
					dbStartBtn.setEnabled(true);

					dbPortBtn.setEnabled(true);
					dbPortBtn.setText(data.get("dbPort").toString());

					dbUpdatePwdBtn.setEnabled(true);

					msgLabel.setText("");

					if ((boolean) data.get("serverState")) {
						serverBtn.setText("停止");
					} else {
						serverBtn.setText("启动");
					}
					serverBtn.setEnabled(true);

					serverPortBtn.setText(data.get("serverPort").toString());
					serverPortBtn.setEnabled(true);

					serverShowBtn.setEnabled(true);

					serverIpBtn.setText(data.get("serverIp").toString());
					serverIpBtn.setEnabled(true);
				});
			}
		}).start();
	}
}
