# xmky-install
xmky-install win10 - windows一键安装程序

## 使用方式
-  qq群(811189776)下载xmky-exam-5.7.0-win64.zip，解压文件到{程序根目录}\target\
-  {程序根目录}执行cmd命令：mvn assembly:assembly，生成文件sys-install-jar-with-dependencies.jar
-  qq群(811189776)下载exe4j安装包进行安装
-  qq群(811189776)下载exe4j配置文件，改成自己的路径后打包

## 更新日志

### v1.1.0 zhc 2025-11-02 17:14:00
-  优化改进：集成wkhtmltopdf，无须人工安装
-  bug修复：数据库自动备份失败，找不到mysql（通过程序设置环境变量）
-  bug修复：安装日志部分文字乱码（命令行日志用gbk，程序日志用utf-8）
-  bug修复：操作任意按钮，考试服务的启动按钮自动获得焦点，鼠标移出也不失去焦点，看着像无响应（操作任意按钮后让面板获得焦点） 

### v1.0.0 zhc 2025-10-23 23:13:00
-  发布windows一键安装程序
-  人数和电脑最低配置参考：
-   http://examdoc.xiaomaokaiyuan.com/guide/advanced/test.html
