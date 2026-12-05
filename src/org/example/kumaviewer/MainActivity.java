package org.example.kumaviewer;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.net.http.SslError;
import android.view.*;
import android.webkit.*;
import android.widget.*;

/** A dedicated, single-origin browser for the user's own Kuma instance. */
public class MainActivity extends Activity {
    static final String DEFAULT_URL = "";
    static final int DARK = Color.rgb(16,44,41), GREEN = Color.rgb(97,228,173);
    private WebView web;
    private TextView subtitle, status;
    private ProgressBar progress;
    private LinearLayout root, problem;
    private TextView problemTitle, problemBody;
    private String base;
    private boolean failed;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable slow = () -> {
        status.setText("连接较慢 · 可重试或检查网络");
        showProblem("暂时无法加载", "请确认手机能访问服务器；如使用私有网络，请检查 VPN 连接和访问规则。此提示不代表被监控设备离线。");
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        base = getPreferences(MODE_PRIVATE).getString("server", DEFAULT_URL);
        if (normalize(base) == null) base = DEFAULT_URL;
        getWindow().setStatusBarColor(DARK);
        root = new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(DARK);
        setContentView(root);
        root.setOnApplyWindowInsetsListener((v,insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);
            } else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout heading = new LinearLayout(this); heading.setOrientation(1); heading.setPadding(dp(20),dp(16),dp(20),dp(8));
        TextView title = text("KUMA  /  设备监控",22,Color.WHITE); title.setTypeface(null,Typeface.BOLD); heading.addView(title);
        subtitle = text(base.isEmpty() ? "尚未配置服务器" : base,12,GREEN); subtitle.setPadding(0,dp(5),0,0); heading.addView(subtitle); root.addView(heading);
        LinearLayout actions = new LinearLayout(this); actions.setPadding(dp(12),0,dp(12),0);
        action(actions,"首页",()->loadHome()); action(actions,"刷新",()->{if(base.isEmpty())settings();else web.reload();}); action(actions,"设置",()->settings()); root.addView(actions);
        status = text("正在连接…",12,Color.WHITE);status.setPadding(dp(20),dp(4),dp(20),dp(10));root.addView(status);
        progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);root.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        FrameLayout content = new FrameLayout(this);content.setBackgroundColor(Color.rgb(245,248,247));root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        web = new WebView(this);content.addView(web,new FrameLayout.LayoutParams(-1,-1));
        WebSettings s = web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setUserAgentString(s.getUserAgentString()+" KumaViewer/1.0");
        CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView v,int n){progress.setProgress(n);}
        });
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                if(sameOrigin(r.getUrl()))return false;
                if(r.isForMainFrame() && r.hasGesture()) openExternal(r.getUrl());
                return true;
            }
            @Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){
                if(!sameOrigin(Uri.parse(url))){v.stopLoading();return;}
                failed=false;problem.setVisibility(View.GONE);status.setText("正在加载…");progress.setVisibility(View.VISIBLE);
                handler.removeCallbacks(slow);handler.postDelayed(slow,20000);
            }
            @Override public void onPageFinished(WebView v,String url){
                handler.removeCallbacks(slow);progress.setVisibility(View.GONE);
                if(!failed && sameOrigin(Uri.parse(url))){problem.setVisibility(View.GONE);status.setText("页面已加载 · 实时状态以 Kuma 页面为准");CookieManager.getInstance().flush();}
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){
                if(r.isForMainFrame()) fail("无法连接 Kuma", "请检查网络、服务器地址与访问规则，然后重试。\n\n网络错误代码："+e.getErrorCode());
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){
                if(r.isForMainFrame())fail("服务器返回错误", "HTTP "+e.getStatusCode()+"。请稍后重试，或检查服务器与登录入口。");
            }
            @Override public void onReceivedSslError(WebView v,SslErrorHandler h,SslError e){
                h.cancel();fail("证书验证失败","请修复服务器 HTTPS 证书后重试。应用不会忽略证书错误。");
            }
        });
        problem = new LinearLayout(this);problem.setOrientation(1);problem.setGravity(Gravity.CENTER);problem.setPadding(dp(28),dp(24),dp(28),dp(24));problem.setBackgroundColor(Color.rgb(245,248,247));
        problemTitle=text("",24,DARK);problemTitle.setTypeface(null,Typeface.BOLD);problem.addView(problemTitle);
        problemBody=text("",16,DARK);problemBody.setPadding(0,dp(20),0,dp(24));problemBody.setLineSpacing(dp(5),1);problem.addView(problemBody);
        Button retry = new Button(this);retry.setText("重新连接");retry.setOnClickListener(v->loadHome());problem.addView(retry);
        Button config = new Button(this);config.setText("服务器设置");config.setOnClickListener(v->settings());problem.addView(config);
        content.addView(problem,new FrameLayout.LayoutParams(-1,-1));problem.setVisibility(View.GONE);
        // Reload on activity recreation; browser storage retains the user's own login session.
        loadHome();
    }
    private TextView text(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void action(LinearLayout row,String title,Runnable run){Button b=new Button(this);b.setText(title);b.setTextColor(DARK);b.setAllCaps(false);row.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));b.setOnClickListener(v->run.run());}
    private void loadHome(){
        web.stopLoading();
        if(base.isEmpty()){
            progress.setVisibility(View.GONE);
            status.setText("等待配置服务器");
            showProblem("欢迎使用 Kuma 查看器", "点击服务器设置，输入你自己的 Kuma HTTPS 主地址。配置前不会连接任何服务器。");
            return;
        }
        failed=false;problem.setVisibility(View.GONE);web.loadUrl(base+"/dashboard");
    }
    private void showProblem(String title,String body){problemTitle.setText(title);problemBody.setText(body);problem.setVisibility(View.VISIBLE);}
    private void fail(String title,String body){failed=true;handler.removeCallbacks(slow);progress.setVisibility(View.GONE);status.setText("连接未完成 · 请检查网络");showProblem(title,body);}
    private boolean sameOrigin(Uri u){if(base.isEmpty() || u.getHost()==null || u.getScheme()==null)return false;Uri b=Uri.parse(base);return b.getScheme().equalsIgnoreCase(u.getScheme()) && b.getHost().equalsIgnoreCase(u.getHost()) && port(b)==port(u);}
    private static int port(Uri u){return u.getPort()==-1?("https".equalsIgnoreCase(u.getScheme())?443:80):u.getPort();}
    private String normalize(String input){
        return ServerAddress.normalize(input, getString(R.string.http_allowed_host), getResources().getInteger(R.integer.http_allowed_port));
    }
    private void openExternal(Uri u){
        if(!"https".equalsIgnoreCase(u.getScheme())&&!"http".equalsIgnoreCase(u.getScheme()))return;
        new AlertDialog.Builder(this).setTitle("在浏览器中打开？").setMessage(u.toString()).setNegativeButton("取消",null).setPositiveButton("打开",(d,w)->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(ActivityNotFoundException e){Toast.makeText(this,"未找到浏览器",Toast.LENGTH_SHORT).show();}
        }).show();
    }
    private void settings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(24),dp(12),dp(24),dp(8));
        TextView help=text("填写你自己的 Kuma HTTPS 主地址，不附加路径。使用私有网络时，请先连接相应 VPN 并确认访问权限。",14,DARK);box.addView(help);
        EditText address=new EditText(this);address.setSingleLine(true);address.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);address.setText(base);address.setHint("https://kuma.example.com");address.setTextSize(15);box.addView(address);
        TextView note=text("首次使用请登录 Kuma；可在登录页选择记住我。报警请在 Kuma 服务端另行配置；关闭本应用不影响服务器监控。\n\n本应用保留完整 Kuma 页面，账户具有的管理操作仍然可用。",13,DARK);note.setPadding(0,dp(12),0,dp(8));box.addView(note);
        Button clear=new Button(this);clear.setText("清除本机登录数据");box.addView(clear);clear.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("清除本机登录数据？").setMessage("将清除本应用的 Cookie 和网页存储，需要重新登录。不会修改服务器账号。").setNegativeButton("取消",null).setPositiveButton("清除",(d,w)->{
            web.stopLoading();web.loadUrl("about:blank");WebStorage.getInstance().deleteAllData();web.clearCache(true);web.clearHistory();CookieManager.getInstance().removeAllCookies(ok->{CookieManager.getInstance().flush();loadHome();});
        }).show());
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("连接设置").setView(box).setNegativeButton("取消",null).setPositiveButton("保存并连接",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String url=normalize(address.getText().toString());if(url==null){address.setError("填写有效的 HTTPS 主地址；HTTP 仅支持构建时明确允许的主机");return;}base=url;getPreferences(MODE_PRIVATE).edit().putString("server",base).apply();subtitle.setText(base);web.clearHistory();dialog.dismiss();loadHome();}));dialog.show();
    }
    @Override public void onBackPressed(){if(problem.getVisibility()==View.VISIBLE){super.onBackPressed();}else if(web.canGoBack()){web.goBack();}else super.onBackPressed();}
    @Override protected void onPause(){super.onPause();CookieManager.getInstance().flush();web.onPause();}
    @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(web!=null){web.stopLoading();((android.view.ViewGroup)web.getParent()).removeView(web);web.destroy();}super.onDestroy();}
}
