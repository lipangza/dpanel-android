package com.workbuddy.droiddocker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends Activity {

    private static final String DOCKER = "/mi_ext/docker/bin/docker";
    private static final String SOCKET = "unix:///data/docker/run/docker.sock";

    private LinearLayout content;
    private TextView statusText;
    private TextView outputView;
    private String currentTab = "containers";
    private final List<Button> navButtons = new ArrayList<Button>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        checkDocker();
        switchTab("containers");
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF3F4F6);
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(0xFF001529);
        header.setPadding(dp(18), dp(20), dp(18), dp(16));
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(brand, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_dpanel_logo);
        logo.setAdjustViewBounds(true);
        brand.addView(logo, new LinearLayout.LayoutParams(dp(56), dp(52)));

        LinearLayout brandText = new LinearLayout(this);
        brandText.setOrientation(LinearLayout.VERTICAL);
        brandText.setPadding(dp(12), 0, 0, 0);
        brand.addView(brandText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(this);
        title.setText("dPanel");
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFFFFFFFF);
        brandText.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Docker 可视化管理 · Android 原生版");
        sub.setTextSize(12);
        sub.setTextColor(0xFF9CA3AF);
        sub.setPadding(0, dp(2), 0, dp(10));
        brandText.addView(sub);

        statusText = new TextView(this);
        statusText.setText("状态：检测中…");
        statusText.setTextSize(12);
        statusText.setTypeface(Typeface.DEFAULT_BOLD);
        statusText.setTextColor(0xFFFFFFFF);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(dp(10), dp(6), dp(10), dp(6));
        statusText.setBackground(rounded(0xFF374151, 20, 0, 0));
        header.addView(statusText);

        HorizontalScrollView navScroll = new HorizontalScrollView(this);
        navScroll.setBackgroundColor(0xFFFFFFFF);
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(10), dp(10), dp(10), dp(10));
        addNavButton(nav, "容器", "containers");
        addNavButton(nav, "镜像", "images");
        addNavButton(nav, "数据卷", "volumes");
        addNavButton(nav, "网络", "networks");
        addNavButton(nav, "拉取镜像", "pull");
        addNavButton(nav, "命令", "command");
        addNavButton(nav, "关于", "about");
        navScroll.addView(nav);
        root.addView(navScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView contentScroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(12), dp(12), dp(16));
        contentScroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(contentScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        outputView = new TextView(this);
        outputView.setText("输出区：执行命令后显示结果");
        outputView.setTextSize(11);
        outputView.setTypeface(Typeface.MONOSPACE);
        outputView.setTextColor(0xFFA5F3FC);
        outputView.setBackgroundColor(0xFF111827);
        outputView.setPadding(dp(14), dp(10), dp(14), dp(10));
        outputView.setMaxLines(4);
        outputView.setMovementMethod(new ScrollingMovementMethod());
        root.addView(outputView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void addNavButton(LinearLayout nav, String label, final String key) {
        Button b = new Button(this);
        b.setText(label);
        b.setTag(key);
        b.setTextSize(12);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        b.setTextColor(0xFF374151);
        b.setBackground(rounded(0xFFE5E7EB, 10, 0, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(8), 0);
        b.setLayoutParams(lp);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if ("pull".equals(key)) {
                    showPullDialog();
                } else {
                    switchTab(key);
                }
            }
        });
        navButtons.add(b);
        nav.addView(b);
    }

    private void updateNavSelection() {
        for (Button b : navButtons) {
            String key = (String) b.getTag();
            if (key.equals(currentTab)) {
                b.setTextColor(0xFFFFFFFF);
                b.setBackground(rounded(0xFF1677FF, 10, 0, 0));
            } else {
                b.setTextColor(0xFF374151);
                b.setBackground(rounded(0xFFE5E7EB, 10, 0, 0));
            }
        }
    }

    private void setStatus(String text, boolean ok) {
        statusText.setText(text);
        statusText.setBackground(rounded(ok ? 0xFF065F46 : 0xFF991B1B, 20, 0, 0));
    }

    private void checkDocker() {
        runAsync(Arrays.asList("version"), new CmdCallback() {
            public void done(String out) {
                if (out.contains("Server Version") || out.contains("Server:")) {
                    setStatus("● 已连接本机 dockerd", true);
                } else {
                    setStatus("● 连接失败：请授权 root 或检查 dockerd", false);
                }
            }
        });
    }

    private void switchTab(String tab) {
        currentTab = tab;
        updateNavSelection();
        setStatus("● 加载 " + tab + " …", true);
        if ("command".equals(tab)) {
            renderCommandTab();
            return;
        }
        if ("about".equals(tab)) {
            renderAbout();
            return;
        }
        beginSection("加载中…");
        if ("containers".equals(tab)) {
            runAsync(Arrays.asList("ps", "-a", "--format", "{{json .}}"), new CmdCallback() {
                public void done(String out) { renderContainers(out); }
            });
        } else if ("images".equals(tab)) {
            runAsync(Arrays.asList("images", "--format", "{{json .}}"), new CmdCallback() {
                public void done(String out) { renderImages(out); }
            });
        } else if ("volumes".equals(tab)) {
            runAsync(Arrays.asList("volume", "ls", "--format", "{{json .}}"), new CmdCallback() {
                public void done(String out) { renderVolumes(out); }
            });
        } else if ("networks".equals(tab)) {
            runAsync(Arrays.asList("network", "ls", "--format", "{{json .}}"), new CmdCallback() {
                public void done(String out) { renderNetworks(out); }
            });
        }
    }

    private void beginSection(String title) {
        content.removeAllViews();
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(0xFF111827);
        t.setPadding(dp(2), dp(4), dp(2), dp(8));
        content.addView(t);
    }

    private LinearLayout card(String title, String details) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(rounded(0xFFFFFFFF, 12, 0xFFE5E7EB, 1));
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(6), 0, dp(6));
        c.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(0xFF111827);
        c.addView(t);

        TextView d = new TextView(this);
        d.setText(details);
        d.setTextSize(12);
        d.setTextColor(0xFF6B7280);
        d.setPadding(0, dp(6), 0, dp(4));
        c.addView(d);
        return c;
    }

    private Button actionButton(String text, int color, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(10);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(7), dp(5), dp(7), dp(5));
        b.setTextColor(0xFFFFFFFF);
        b.setBackground(rounded(color, 8, 0, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(8), dp(4), 0);
        b.setLayoutParams(lp);
        b.setOnClickListener(listener);
        return b;
    }

    private LinearLayout actionRow() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(2), 0, 0);
        scroll.addView(row, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setTag(scroll);
        return row;
    }

    private void addActionRow(LinearLayout card, LinearLayout row) {
        Object tag = row.getTag();
        if (tag instanceof View) {
            card.addView((View) tag);
        } else {
            card.addView(row);
        }
    }

    private void renderContainers(String out) {
        beginSection("容器");
        JSONArray arr = parseLines(out);
        if (arr.length() == 0) {
            addEmpty("暂无容器");
            setOutput("已加载 0 个容器");
            setStatus("● 共 0 个容器", true);
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final String id = safe(o, "ID");
            String name = safe(o, "Names");
            String state = safe(o, "State");
            String details = "ID  " + shortId(id)
                    + "\n镜像  " + safe(o, "Image")
                    + "\n状态  " + safe(o, "Status")
                    + "\n端口  " + safe(o, "Ports");
            LinearLayout c = card(name + "  ·  " + state, details);
            LinearLayout row1 = actionRow();
            row1.addView(actionButton("启动", 0xFF059669, new View.OnClickListener() {
                public void onClick(View v) { action("启动容器", Arrays.asList("start", id), "containers"); }
            }));
            row1.addView(actionButton("停止", 0xFFD97706, new View.OnClickListener() {
                public void onClick(View v) { action("停止容器", Arrays.asList("stop", id), "containers"); }
            }));
            row1.addView(actionButton("重启", 0xFF1677FF, new View.OnClickListener() {
                public void onClick(View v) { action("重启容器", Arrays.asList("restart", id), "containers"); }
            }));
            addActionRow(c, row1);
            LinearLayout row2 = actionRow();
            row2.addView(actionButton("日志", 0xFF7C3AED, new View.OnClickListener() {
                public void onClick(View v) { showLogs(id); }
            }));
            row2.addView(actionButton("删除", 0xFFDC2626, new View.OnClickListener() {
                public void onClick(View v) { confirmDelete("容器", name, Arrays.asList("rm", "-f", id)); }
            }));
            addActionRow(c, row2);
            content.addView(c);
        }
        setStatus("● 共 " + arr.length() + " 个容器", true);
        setOutput("已加载 " + arr.length() + " 个容器");
    }

    private void renderImages(String out) {
        beginSection("镜像");
        JSONArray arr = parseLines(out);
        if (arr.length() == 0) {
            addEmpty("暂无镜像");
            setOutput("已加载 0 个镜像");
            setStatus("● 共 0 个镜像", true);
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final String id = safe(o, "ID");
            final String repo = safe(o, "Repository");
            final String tag = safe(o, "Tag");
            final String image = repo + ":" + tag;
            String details = "ID  " + shortId(id) + "\n大小  " + safe(o, "Size");
            LinearLayout c = card(image, details);
            LinearLayout row = actionRow();
            row.addView(actionButton("运行", 0xFF1677FF, new View.OnClickListener() {
                public void onClick(View v) { showRunDialog(image); }
            }));
            row.addView(actionButton("删除", 0xFFDC2626, new View.OnClickListener() {
                public void onClick(View v) { confirmDelete("镜像", id, Arrays.asList("rmi", "-f", id)); }
            }));
            addActionRow(c, row);
            content.addView(c);
        }
        setStatus("● 共 " + arr.length() + " 个镜像", true);
        setOutput("已加载 " + arr.length() + " 个镜像");
    }

    private void renderVolumes(String out) {
        beginSection("数据卷");
        JSONArray arr = parseLines(out);
        if (arr.length() == 0) {
            addEmpty("暂无数据卷");
            setOutput("已加载 0 个数据卷");
            setStatus("● 共 0 个数据卷", true);
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final String name = safe(o, "Name");
            LinearLayout c = card(name, "驱动  " + safe(o, "Driver"));
            LinearLayout row = actionRow();
            row.addView(actionButton("删除", 0xFFDC2626, new View.OnClickListener() {
                public void onClick(View v) { confirmDelete("数据卷", name, Arrays.asList("volume", "rm", name)); }
            }));
            addActionRow(c, row);
            content.addView(c);
        }
        setStatus("● 共 " + arr.length() + " 个数据卷", true);
        setOutput("已加载 " + arr.length() + " 个数据卷");
    }

    private void renderNetworks(String out) {
        beginSection("网络");
        JSONArray arr = parseLines(out);
        if (arr.length() == 0) {
            addEmpty("暂无网络");
            setOutput("已加载 0 个网络");
            setStatus("● 共 0 个网络", true);
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final String id = safe(o, "ID");
            final String name = safe(o, "Name");
            LinearLayout c = card(name, "ID  " + shortId(id) + "\n驱动  " + safe(o, "Driver"));
            LinearLayout row = actionRow();
            row.addView(actionButton("删除", 0xFFDC2626, new View.OnClickListener() {
                public void onClick(View v) { confirmDelete("网络", name, Arrays.asList("network", "rm", name)); }
            }));
            addActionRow(c, row);
            content.addView(c);
        }
        setStatus("● 共 " + arr.length() + " 个网络", true);
        setOutput("已加载 " + arr.length() + " 个网络");
    }

    private void renderCommandTab() {
        beginSection("自定义 Docker 命令");
        LinearLayout c = card("直接执行本机 docker 命令", "无需输入 docker 和 -H 参数。\n例如：ps -a  或  run -d --name web -p 8080:80 nginx:alpine");
        final EditText input = new EditText(this);
        input.setHint("docker 参数");
        input.setTextColor(0xFF111827);
        input.setSingleLine(true);
        c.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout row = actionRow();
        row.addView(actionButton("执行", 0xFF1677FF, new View.OnClickListener() {
            public void onClick(View v) {
                String cmd = input.getText().toString().trim();
                if (cmd.length() == 0) {
                    Toast.makeText(MainActivity.this, "请输入命令", Toast.LENGTH_SHORT).show();
                    return;
                }
                final String full = DOCKER + " -H " + shq(SOCKET) + " " + cmd;
                setStatus("● 执行中…", true);
                runRawAsync(full, new CmdCallback() {
                    public void done(String out) {
                        setStatus("● 命令执行完成", true);
                        setOutput("$ docker " + cmd + "\n" + out);
                    }
                });
            }
        }));
        addActionRow(c, row);
        content.addView(c);
    }

    private void renderAbout() {
        beginSection("关于");
        LinearLayout c = card("dPanel Android v1.3", "用途：以 dPanel 的视觉布局，在安卓上原生管理本机 Docker\n"
                + "Docker CLI：" + DOCKER + "\n"
                + "Socket：" + SOCKET + "\n"
                + "权限：通过 root 授权执行 docker 命令\n\n"
                + "不部署任何网页面板，所有操作由 App 直接调用本机 docker CLI 完成。");
        content.addView(c);
    }

    private void addEmpty(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13);
        t.setTextColor(0xFF9CA3AF);
        t.setPadding(dp(12), dp(20), dp(12), dp(20));
        t.setGravity(Gravity.CENTER);
        content.addView(t);
    }

    private void setOutput(String text) {
        if (text == null) text = "";
        if (text.length() > 3000) text = text.substring(text.length() - 3000);
        outputView.setText(text);
    }

    private void action(String label, List<String> args, final String refresh) {
        setStatus("● " + label + "…", true);
        runAsync(args, new CmdCallback() {
            public void done(String out) {
                setStatus("● " + label + " 完成", true);
                setOutput(out);
                switchTab(refresh);
            }
        });
    }

    private void confirmDelete(String what, final String name, final List<String> args) {
        new AlertDialog.Builder(this)
                .setTitle("删除" + what)
                .setMessage("确定删除 " + name + " 吗？此操作不可撤销。")
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        action("删除", args, currentTab);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showLogs(final String id) {
        setStatus("● 读取日志…", true);
        runAsync(Arrays.asList("logs", "--tail", "300", id), new CmdCallback() {
            public void done(String out) {
                setStatus("● 日志已读取", true);
                showTextDialog("容器日志 · " + shortId(id), out);
            }
        });
    }

    private void showPullDialog() {
        final EditText input = new EditText(this);
        input.setHint("镜像名，例如：alpine:latest");
        new AlertDialog.Builder(this)
                .setTitle("拉取镜像")
                .setView(input)
                .setPositiveButton("拉取", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        String image = input.getText().toString().trim();
                        if (image.length() == 0) return;
                        final List<String> args = Arrays.asList("pull", image);
                        setStatus("● 拉取中…", true);
                        runAsync(args, new CmdCallback() {
                            public void done(String out) {
                                setStatus("● 拉取完成", true);
                                setOutput(out);
                                switchTab("images");
                            }
                        });
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showRunDialog(final String image) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(22), dp(12), dp(22), dp(6));

        final EditText name = new EditText(this);
        name.setHint("容器名（可留空）");
        v.addView(name);
        final EditText ports = new EditText(this);
        ports.setHint("端口映射：8080:80,443:443");
        v.addView(ports);
        final EditText cmd = new EditText(this);
        cmd.setHint("启动命令（可留空）");
        v.addView(cmd);

        new AlertDialog.Builder(this)
                .setTitle("运行镜像：" + image)
                .setView(v)
                .setPositiveButton("创建", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        List<String> a = new ArrayList<String>();
                        a.add("run");
                        a.add("-d");
                        String n = name.getText().toString().trim();
                        if (n.length() > 0) {
                            a.add("--name");
                            a.add(n);
                        }
                        String ps = ports.getText().toString().trim();
                        if (ps.length() > 0) {
                            String[] parts = ps.split(",");
                            for (String p : parts) {
                                p = p.trim();
                                if (p.length() > 0) {
                                    a.add("-p");
                                    a.add(p);
                                }
                            }
                        }
                        a.add(image);
                        String c = cmd.getText().toString().trim();
                        if (c.length() > 0) {
                            String[] tokens = c.split("\\s+");
                            for (String t : tokens) a.add(t);
                        }
                        setStatus("● 创建容器…", true);
                        runAsync(a, new CmdCallback() {
                            public void done(String out) {
                                setStatus("● 容器已创建", true);
                                setOutput(out);
                                switchTab("containers");
                            }
                        });
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showTextDialog(String title, String text) {
        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText(text == null ? "" : text);
        tv.setTextSize(12);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextColor(0xFFE5E7EB);
        tv.setBackgroundColor(0xFF111827);
        tv.setPadding(dp(14), dp(12), dp(14), dp(12));
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(sv)
                .setPositiveButton("关闭", null)
                .show();
    }

    private interface CmdCallback {
        void done(String output);
    }

    private void runAsync(final List<String> args, final CmdCallback callback) {
        final List<String> full = new ArrayList<String>();
        full.add(DOCKER);
        full.add("-H");
        full.add(SOCKET);
        full.addAll(args);
        final StringBuilder cmd = new StringBuilder();
        for (String p : full) {
            cmd.append(shq(p)).append(' ');
        }
        runRawAsync(cmd.toString().trim(), callback);
    }

    private void runRawAsync(final String fullCmd, final CmdCallback callback) {
        new Thread(new Runnable() {
            public void run() {
                final String out = execRaw(fullCmd);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (callback != null) callback.done(out);
                    }
                });
            }
        }).start();
    }

    private String execRaw(String fullCmd) {
        StringBuilder sb = new StringBuilder();
        try {
            ProcessBuilder pb = new ProcessBuilder("su", "-c", fullCmd);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            br.close();
            p.waitFor();
        } catch (Exception e) {
            sb.append("ERROR: ").append(e.toString()).append('\n');
        }
        return sb.toString();
    }

    private static String shq(String s) {
        if (s == null) s = "";
        return "'" + s.replace("'", "'\\''") + "'";
    }

    private JSONArray parseLines(String out) {
        JSONArray arr = new JSONArray();
        if (out == null) return arr;
        String[] lines = out.split("\\r?\\n");
        for (String line : lines) {
            String t = line.trim();
            if (t.startsWith("{") && t.endsWith("}")) {
                try {
                    arr.put(new JSONObject(t));
                } catch (Exception ignored) {
                }
            }
        }
        return arr;
    }

    private static String safe(JSONObject o, String key) {
        if (o == null) return "";
        String v = o.optString(key, "");
        return v == null ? "" : v;
    }

    private static String shortId(String id) {
        if (id == null) return "";
        return id.length() > 12 ? id.substring(0, 12) : id;
    }
}
