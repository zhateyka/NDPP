package ru.study.ndpp;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    static final int GREEN=0xff17483f, INK=0xff172d29, MUTED=0xff576e68, PALE=0xffdff1e8;
    Directory dir;
    EditText query;
    TextView count, filter, all, fav;
    ListView list;
    String department="";
    boolean only;
    final ArrayList<Person> visible=new ArrayList<>();

    int dp(int v) { return Math.round(v*getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }
    LinearLayout box(boolean horizontal) {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    TextView label(String t,int size,int color,boolean bold) {
        TextView v=new TextView(this);
        v.setText(t);
        v.setTextSize(size);
        v.setTextColor(color);
        if(bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }
    TextView action(String t, Runnable fn) {
        TextView v=label(t,14,GREEN,true);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(48));
        v.setPadding(dp(8),0,dp(8),0);
        v.setOnClickListener(x->fn.run());
        v.setFocusable(true);
        return v;
    }
    void expand(LinearLayout l,View v) {
        l.addView(v,new LinearLayout.LayoutParams(0,-2,1));
    }
    void space(LinearLayout l,int n) { l.addView(new Space(this),1,dp(n)); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        dir=new Directory(this);
        LinearLayout head=findViewById(R.id.head),nav=findViewById(R.id.nav);
        list=findViewById(R.id.list);
        LinearLayout brand=box(true);
        expand(brand,label("НИССА   /   СПРАВОЧНИК",13,GREEN,true));
        brand.addView(action("О проекте",this::about));
        head.addView(brand);
        head.addView(label("Сотрудники",30,INK,true));
        space(head,14);
        LinearLayout search=box(true);
        search.setBackground(bg(Color.WHITE,14));
        query=new EditText(this);
        query.setHint("ФИО, отдел, должность");
        query.setHintTextColor(MUTED);
        query.setTextColor(INK);
        query.setTextSize(16);
        query.setSingleLine();
        query.setBackground(null);
        query.setPadding(dp(14),0,0,0);
        query.setMinHeight(dp(50));
        expand(search,query);
        TextView reset=action("×",this::reset);
        reset.setTextSize(23);
        reset.setContentDescription("Сбросить поиск и фильтры");
        search.addView(reset,dp(48),dp(50));
        head.addView(search);
        space(head,10);
        LinearLayout bar=box(true);
        filter=action("",this::departments);
        filter.setBackground(bg(PALE,14));
        bar.addView(filter);
        count=label("",14,MUTED,false);
        count.setGravity(Gravity.END);
        expand(bar,count);
        head.addView(bar);
        if(dir.stale) head.addView(label("Не удалось обновить справочник",14,INK,false));
        all=action("Все сотрудники",()->{only=false;refresh();});
        fav=action("★  Избранное",()->{only=true;refresh();});
        expand(nav,all);
        expand(nav,fav);
        list.setAdapter(new BaseAdapter(){
            public int getCount(){return Math.max(1,visible.size());}
            public Object getItem(int i){return visible.isEmpty()?null:visible.get(i);}
            public long getItemId(int i){return visible.isEmpty()?0:visible.get(i).id;}
            public View getView(int i,View recycled,ViewGroup parent){
                if(visible.isEmpty()) return action(only&&dir.stars.isEmpty()
                    ?"В избранном пока пусто\nНажмите ☆ рядом с именем"
                    :"Ничего не найдено\nСбросить фильтры",MainActivity.this::reset);
                return row(visible.get(i));
            }
        });
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence t,int a,int b,int c){}
            public void onTextChanged(CharSequence t,int a,int b,int c){refresh();}
            public void afterTextChanged(Editable e){}
        });
        if(state!=null){
            department=state.getString("dep","");
            only=state.getBoolean("only");
            query.setText(state.getString("q",""));
        }
        refresh();
    }
    void reset(){only=false;department="";query.setText("");}
    void refresh(){
        visible.clear();
        for(Person p:dir.people)
            if(p.matches(query.getText().toString(),department,only,dir.stars.contains(p.id))) visible.add(p);
        all.setBackground(bg(only?Color.WHITE:GREEN,14));
        all.setTextColor(only?GREEN:Color.WHITE);
        fav.setBackground(bg(only?GREEN:Color.WHITE,14));
        fav.setTextColor(only?Color.WHITE:GREEN);
        count.setText("Найдено: "+visible.size());
        filter.setText((department.isEmpty()?"Все отделы":department)+"  ▾");
        ((BaseAdapter)list.getAdapter()).notifyDataSetChanged();
    }
    void departments(){
        Set<String> names=new TreeSet<>();
        for(Person p:dir.people) names.add(p.dep);
        List<String> options=new ArrayList<>(names);
        options.add(0,"Все отделы");
        new AlertDialog.Builder(this).setTitle("Подразделение")
            .setItems(options.toArray(new String[0]),(d,i)->{
                department=i==0?"":options.get(i);
                refresh();
            }).show();
    }
    View row(Person p){
        LinearLayout row=box(true),col=box(false);
        row.setBackground(bg(Color.WHITE,16));
        row.setPadding(dp(12),dp(14),0,dp(14));
        String[] parts=p.name.split(" ");
        TextView icon=label(parts[0].substring(0,1)+(parts.length>1?parts[1].substring(0,1):""),15,GREEN,true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(bg(new int[]{0xffe6edfe,PALE,0xffffedd6}[p.id%3],24));
        row.addView(icon,dp(44),dp(44));
        col.setPadding(dp(12),0,0,0);
        col.addView(label(p.name,16,INK,true));
        space(col,4);
        col.addView(label(p.job,14,MUTED,false));
        col.addView(label(p.dep,13,GREEN,false));
        expand(row,col);
        boolean marked=dir.stars.contains(p.id);
        TextView star=action(marked?"★":"☆",()->{dir.toggle(p.id);refresh();});
        star.setTextSize(25);
        star.setTextColor(marked?0xffac6300:MUTED);
        star.setContentDescription((marked?"Убрать из избранного: ":"В избранное: ")+p.name);
        row.addView(star,dp(48),dp(48));
        row.setOnClickListener(v->card(p));
        return row;
    }
    void card(Person p){
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(query.getWindowToken(),0);
        LinearLayout col=box(false);
        col.setPadding(dp(22),dp(20),dp(22),dp(14));
        col.addView(label(p.dep,15,GREEN,true));
        space(col,10);
        col.addView(label(p.name,22,INK,true));
        col.addView(label(p.job,16,MUTED,false));
        space(col,18);
        for(String t:new String[]{p.phone,p.email}){
            TextView contact=label(t,17,INK,false);
            contact.setTextIsSelectable(true);
            col.addView(contact);
        }
        space(col,14);
        LinearLayout buttons=box(true);
        expand(buttons,action("Позвонить",()->open(Intent.ACTION_DIAL,"tel",p.phone)));
        expand(buttons,action("Написать",()->open(Intent.ACTION_SENDTO,"mailto",p.email)));
        buttons.setBackground(bg(PALE,12));
        col.addView(buttons);
        col.addView(action(dir.stars.contains(p.id)?"★ Убрать из избранного":"☆ В избранное",()->{
            dir.toggle(p.id);refresh();
            dialog.dismiss();
        }));
        col.addView(label("Демонстрационные контакты",13,MUTED,false));
        ScrollView scroll=new ScrollView(this);
        scroll.addView(col);
        dialog=new AlertDialog.Builder(this).setView(scroll).setPositiveButton("Закрыть",null).show();
    }
    AlertDialog dialog;
    void open(String action,String scheme,String value){
        try{ startActivity(new Intent(action,Uri.fromParts(scheme,value,null))); }
        catch(ActivityNotFoundException ex){
            Toast.makeText(this,"Нет подходящего приложения. Удерживайте контакт для копирования.",Toast.LENGTH_LONG).show();
        }
    }
    void about(){
        new AlertDialog.Builder(this).setTitle("НИССА · 1.0")
            .setMessage("Справочник сотрудников\nУчебный проект ПМ.01 · NDPP\n\nДанные вымышлены. Справочник доступен без интернета. Для копирования удерживайте номер или адрес в карточке.")
            .setPositiveButton("Понятно",null).show();
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);
        b.putString("dep",department);
        b.putString("q",query.getText().toString());
        b.putBoolean("only",only);
    }
    @Override protected void onDestroy(){dir.db.close();super.onDestroy();}
}
