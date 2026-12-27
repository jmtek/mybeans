package com.jmtek.coffeebeancellartv;

import android.app.Activity;
import android.os.Bundle;
import android.os.AsyncTask;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class TvMainActivity extends Activity {
    private static final int BG=Color.rgb(14,24,21), PANEL=Color.rgb(29,48,42), GREEN=Color.rgb(73,214,183), INK=Color.rgb(244,255,250), MUTED=Color.rgb(181,211,201);
    private LinearLayout body; private String page="beans"; private JSONObject data;
    @Override public void onCreate(Bundle state){ super.onCreate(state); load(); render(); }
    private void load(){ try { String raw=getSharedPreferences("tv",0).getString("data",""); if(!raw.isEmpty()) data=new JSONObject(raw); }catch(Exception ignored){} }
    private void render(){
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(56),dp(30),dp(56),dp(30)); root.setBackgroundColor(BG);
        LinearLayout head=new LinearLayout(this); head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout title=new LinearLayout(this); title.setOrientation(LinearLayout.VERTICAL); title.addView(text("豆库 TV",34,INK,true)); title.addView(text(data==null?"连接手机后开始浏览":"只读浏览 · 最近同步 "+data.optLong("updated_at"),17,MUTED,false)); head.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button sync=button("从手机同步"); sync.setOnClickListener(v->syncPage()); head.addView(sync,new LinearLayout.LayoutParams(dp(190),dp(58))); root.addView(head);
        LinearLayout nav=new LinearLayout(this); nav.setGravity(Gravity.CENTER_VERTICAL); nav.setPadding(0,dp(24),0,dp(18)); addNav(nav,"beans","豆子画廊"); addNav(nav,"stats","算一算"); addNav(nav,"brews","冲煮册"); root.addView(nav);
        ScrollView scroll=new ScrollView(this); body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); scroll.addView(body); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1)); setContentView(root);
        if(data==null) empty(); else if("beans".equals(page)) beans(); else if("stats".equals(page)) stats(); else brews();
    }
    private void addNav(LinearLayout row,String key,String label){ Button b=button(label); b.setOnClickListener(v->{page=key;render();}); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(210),dp(55)); lp.setMargins(0,0,dp(18),0); row.addView(b,lp); }
    private void empty(){ TextView t=text("还没有同步数据\n\n在手机豆库：设置 → TV 只读同步 → 开启服务\n然后在这里输入手机地址与配对码。",24,MUTED,false);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(90),0,0);body.addView(t); }
    private void syncPage(){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(40),dp(30),dp(40),dp(30));form.setBackground(round(PANEL,20,GREEN));
        TextView h=text("从手机导入",30,INK,true);form.addView(h);form.addView(text("在手机“设置 → TV 只读同步”中获取地址和配对码。",17,MUTED,false));
        EditText host=input("手机地址，例如 192.168.31.27:12345"); EditText code=input("6 位配对码");form.addView(host);form.addView(code);
        Button start=button("开始同步");start.setOnClickListener(v->fetch(host.getText().toString().trim(),code.getText().toString().trim(),start));form.addView(start,new LinearLayout.LayoutParams(-1,dp(58))); body.removeAllViews();body.addView(form);
    }
    private void fetch(String host,String code,Button button){ if(host.isEmpty()||code.isEmpty())return;button.setText("正在同步…"); AsyncTask.execute(()->{try{
        URL url=new URL("http://"+host+"/export?token="+URLEncoder.encode(code,"UTF-8"));HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setConnectTimeout(8000);c.setReadTimeout(30000); if(c.getResponseCode()!=200)throw new IOException();
        BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));StringBuilder out=new StringBuilder();String line;while((line=r.readLine())!=null)out.append(line);data=new JSONObject(out.toString());getSharedPreferences("tv",0).edit().putString("data",out.toString()).apply();runOnUiThread(()->{page="beans";render();});
    }catch(Exception e){runOnUiThread(()->{button.setText("同步失败，请检查地址、配对码和手机服务");});}}); }
    private void beans(){ JSONArray beans=data.optJSONArray("beans");body.addView(text("豆子画廊",30,INK,true)); if(beans==null)return; LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.HORIZONTAL); for(int i=0;i<beans.length();i++){try{JSONObject b=beans.getJSONObject(i);LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(14),dp(14),dp(14));card.setBackground(round(PANEL,18,GREEN)); Bitmap image=image(b.optString("image"));if(image!=null){ImageView v=new ImageView(this);v.setImageBitmap(image);v.setScaleType(ImageView.ScaleType.CENTER_CROP);card.addView(v,new LinearLayout.LayoutParams(dp(220),dp(140)));}card.addView(text(b.optString("name"),20,INK,true));card.addView(text(b.optString("origin")+" · "+b.optString("roast"),15,MUTED,false));card.addView(text(String.format(Locale.CHINA,"剩余 %.0fg / %.0fg",b.optDouble("remaining"),b.optDouble("total")),15,GREEN,true));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(248),-2);lp.setMargins(0,dp(16),dp(16),0);grid.addView(card,lp);}catch(Exception ignored){}}HorizontalScrollView cards=new HorizontalScrollView(this);cards.setHorizontalScrollBarEnabled(false);cards.addView(grid);body.addView(cards); }
    private void stats(){ JSONArray beans=data.optJSONArray("beans"),brews=data.optJSONArray("brews");double remaining=0,score=0;int count=brews==null?0:brews.length();if(beans!=null)for(int i=0;i<beans.length();i++)remaining+=beans.optJSONObject(i).optDouble("remaining");if(brews!=null)for(int i=0;i<brews.length();i++)score+=brews.optJSONObject(i).optDouble("score");body.addView(text("算一算",30,INK,true));String[] values={String.format(Locale.CHINA,"%.0fg",remaining),String.valueOf(count),count==0?"-":String.format(Locale.CHINA,"%.1f",score/count)};String[] labels={"库存剩余","冲煮次数","平均评分"};LinearLayout row=new LinearLayout(this);for(int i=0;i<3;i++){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(26),dp(22),dp(26),dp(22));c.setBackground(round(PANEL,18,GREEN));c.addView(text(values[i],34,INK,true));c.addView(text(labels[i],17,MUTED,false));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(i==0?0:dp(16),dp(24),0,0);row.addView(c,lp);}body.addView(row); }
    private void brews(){ JSONArray list=data.optJSONArray("brews");body.addView(text("冲煮册",30,INK,true));if(list==null)return;for(int i=0;i<list.length();i++){try{JSONObject b=list.getJSONObject(i);LinearLayout row=new LinearLayout(this);row.setPadding(dp(20),dp(16),dp(20),dp(16));row.setGravity(Gravity.CENTER_VERTICAL);row.setBackground(round(PANEL,16,GREEN));Bitmap img=image(b.optString("image"));if(img!=null){ImageView v=new ImageView(this);v.setImageBitmap(img);v.setScaleType(ImageView.ScaleType.CENTER_CROP);row.addView(v,new LinearLayout.LayoutParams(dp(150),dp(100)));}LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(18),0,0,0);c.addView(text(b.optString("bean"),21,INK,true));c.addView(text(b.optString("date")+" "+b.optString("time")+" · "+b.optString("method"),16,MUTED,false));c.addView(text(String.format(Locale.CHINA,"%.0fg / %.0g  ·  %.1f 分",b.optDouble("dose"),b.optDouble("water"),b.optDouble("score")),16,GREEN,true));row.addView(c,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(12),0,0);body.addView(row,lp);}catch(Exception ignored){}}}
    private Bitmap image(String b64){try{return b64.isEmpty()?null:BitmapFactory.decodeByteArray(Base64.decode(b64,Base64.NO_WRAP),0,Base64.decode(b64,Base64.NO_WRAP).length);}catch(Exception e){return null;}}
    private TextView text(String s,int z,int c,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);if(bold)t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);return t;}
    private EditText input(String hint){EditText e=new EditText(this);e.setHint(hint);e.setHintTextColor(MUTED);e.setTextColor(INK);e.setTextSize(18);e.setSingleLine();e.setPadding(dp(18),0,dp(18),0);e.setBackground(round(PANEL,12,GREEN));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(56));p.setMargins(0,dp(18),0,0);e.setLayoutParams(p);return e;}
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(18);b.setTextColor(INK);b.setFocusable(true);b.setBackground(focus());return b;}
    private StateListDrawable focus(){StateListDrawable d=new StateListDrawable();d.addState(new int[]{android.R.attr.state_focused},round(GREEN,14,Color.WHITE));d.addState(new int[]{},round(PANEL,14,GREEN));return d;}
    private GradientDrawable round(int color,int r,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));d.setStroke(dp(2),stroke);return d;} private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
}
