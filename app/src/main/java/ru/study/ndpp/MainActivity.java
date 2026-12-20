package ru.study.ndpp;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    static final int GREEN=0xff17483f, INK=0xff172d29, MUTED=0xff576e68, PALE=0xffdff1e8;
    Directory dir;
    EditText query;
    TextView count, filter, all, fav, title, reset;
    ListView list;
    String department="";
    boolean only, admin;
    TextView add, status, warning;
    AdminPanel panel;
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
        ImageView logo=new ImageView(this);
        logo.setImageResource(R.drawable.nissa);
        logo.setContentDescription("Оптовый центр НИССА");
        brand.addView(logo,dp(132),dp(51));
        brand.addView(new View(this),new LinearLayout.LayoutParams(0,0,1f));
        panel=new AdminPanel(this);
        status=label("Администратор",13,GREEN,true);
        status.setBackground(bg(PALE,12));
        status.setPadding(dp(9),dp(6),dp(9),dp(6));
        brand.addView(status);
        TextView menu=action("⋮",panel::menu);
        menu.setTextSize(25);
        menu.setContentDescription("Меню справочника");
        brand.addView(menu,dp(48),dp(48));
        head.addView(brand);
        title=label("Сотрудники",28,INK,true);
        LinearLayout heading=box(true);
        expand(heading,title);
        add=action("＋ Добавить",()->panel.edit(null));
        add.setTextColor(Color.WHITE);
        add.setBackground(bg(GREEN,14));
        heading.addView(add);
        head.addView(heading);
        space(head,14);
        LinearLayout search=box(true);
        search.setBackground(bg(Color.WHITE,14));
        query=new EditText(this);
        query.setHint("Поиск по имени, отделу, номеру");
        query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v,id,event)->{
            hideKeyboard();
            return true;
        });
        query.setHintTextColor(MUTED);
        query.setTextColor(INK);
        query.setTextSize(16);
        query.setSingleLine();
        query.setBackground(null);
        query.setPadding(dp(14),0,0,0);
        query.setMinHeight(dp(50));
        expand(search,query);
        reset=action("×",()->query.setText(""));
        reset.setTextSize(23);
        reset.setContentDescription("Очистить строку поиска");
        search.addView(reset,dp(48),dp(50));
        head.addView(search);
        space(head,10);
        LinearLayout bar=box(true);
        filter=action("",this::departments);
        filter.setBackground(bg(PALE,14));
        filter.setMaxWidth(getResources().getDisplayMetrics().widthPixels-dp(188));
        bar.addView(filter);
        count=label("",14,MUTED,false);
        count.setGravity(Gravity.END);
        expand(bar,count);
        head.addView(bar);
        warning=label("Не удалось обновить справочник",14,INK,false);
        head.addView(warning);
        all=action("Все сотрудники",()->{only=false;refresh();list.setSelection(0);});
        fav=action("★  Избранное",()->{only=true;refresh();list.setSelection(0);});
        expand(nav,all);
        expand(nav,fav);
        list.setOnItemClickListener((parent,v,pos,id)->{
            if(pos<visible.size()) card(visible.get(pos));
        });
        list.setAdapter(new BaseAdapter(){
            public int getCount(){return Math.max(1,visible.size());}
            public Object getItem(int i){return visible.isEmpty()?null:visible.get(i);}
            public long getItemId(int i){return visible.isEmpty()?0:visible.get(i).id;}
            public View getView(int i,View recycled,ViewGroup parent){
                if(visible.isEmpty()) return action(only&&dir.stars.isEmpty()
                    ?"В избранном пока пусто\nПерейти ко всем сотрудникам"
                    :"Ничего не найдено\nСбросить фильтры",MainActivity.this::reset);
                return row(visible.get(i));
            }
        });
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence t,int a,int b,int c){}
            public void onTextChanged(CharSequence t,int a,int b,int c){refresh();list.setSelection(0);}
            public void afterTextChanged(Editable e){}
        });
        if(state!=null){
            department=state.getString("dep","");
            only=state.getBoolean("only");
            query.setText(state.getString("q",""));
        }
        refresh();
    }
    void hideKeyboard(){
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(query.getWindowToken(),0);
        query.clearFocus();
    }
    void reset(){
        hideKeyboard();
        if(dir.stars.isEmpty()) only=false;
        department="";
        query.setText("");
    }
    void refresh(){
        status.setVisibility(admin?View.VISIBLE:View.GONE);
        add.setVisibility(admin?View.VISIBLE:View.GONE);
        warning.setVisibility(dir.stale?View.VISIBLE:View.GONE);
        title.setText(only?"Избранное":"Сотрудники");
        reset.setVisibility(query.length()==0?View.GONE:View.VISIBLE);
        fav.setText("★  Избранное"+(dir.stars.isEmpty()?"":"  "+dir.stars.size()));
        visible.clear();
        for(Person p:dir.people)
            if(p.matches(query.getText().toString(),department,only,dir.stars.contains(p.id))) visible.add(p);
        all.setBackground(bg(only?Color.WHITE:GREEN,14));
        all.setTextColor(only?GREEN:Color.WHITE);
        fav.setBackground(bg(only?GREEN:Color.WHITE,14));
        fav.setTextColor(only?Color.WHITE:GREEN);
        count.setText("Показано: "+visible.size()+" из "+dir.people.size());
        filter.setText((department.isEmpty()?"Все отделы":department)+"  ▾");
        ((BaseAdapter)list.getAdapter()).notifyDataSetChanged();
    }
    void departments(){
        hideKeyboard();
        Set<String> names=new TreeSet<>();
        names.addAll(dir.departments);
        List<String> options=new ArrayList<>(names);
        options.add(0,"Все отделы");
        new AlertDialog.Builder(this).setTitle("Подразделение")
            .setItems(options.toArray(new String[0]),(d,i)->{
                department=i==0?"":options.get(i);
                refresh();
                list.setSelection(0);
            }).show();
    }
    View row(Person p){
        LinearLayout row=box(true),col=box(false);
        row.setBackground(bg(Color.WHITE,16));
        row.setPadding(dp(12),dp(14),0,dp(14));

        TextView icon=label(p.initials,15,GREEN,true);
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
        star.setFocusable(false);
        return row;
    }
    void card(Person p){
        hideKeyboard();
        LinearLayout col=box(false);
        col.setPadding(dp(22),dp(20),dp(22),dp(14));
        LinearLayout top=box(true);
        TextView avatar=label(p.initials,20,GREEN,true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(bg(PALE,28));
        top.addView(avatar,dp(56),dp(56));
        expand(top,label("   "+p.dep,15,GREEN,true));
        col.addView(top);
        space(col,10);
        col.addView(label(p.name,22,INK,true));
        col.addView(label(p.job,16,MUTED,false));
        space(col,18);
        contact(col,"Телефон",p.phone);
        contact(col,"Электронная почта",p.email);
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
        if(admin){
            LinearLayout manage=box(true);
            expand(manage,action("Изменить",()->{dialog.dismiss();panel.edit(p);}));
            TextView delete=action("Удалить",()->{dialog.dismiss();panel.delete(p);});
            delete.setTextColor(0xffa32b25);
            expand(manage,delete);
            col.addView(manage);
        }
        ScrollView scroll=new ScrollView(this);
        scroll.addView(col);
        dialog=new AlertDialog.Builder(this).setView(scroll).setPositiveButton("Закрыть",null).show();
    }
    void contact(LinearLayout col,String title,String value){
        col.addView(label(title,13,MUTED,false));
        LinearLayout line=box(true);
        String displayed=value.replaceFirst("^\\+7(\\d{3})(\\d{3})(\\d{2})(\\d{2})$", "+7 ($1) $2-$3-$4");
        TextView text=label(displayed,16,INK,false);
        text.setTextIsSelectable(true);
        expand(line,text);
        TextView copy=action("Копия",()->{
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(title,value));
            if(android.os.Build.VERSION.SDK_INT<33)
                Toast.makeText(this,"Скопировано",Toast.LENGTH_SHORT).show();
        });
        copy.setContentDescription("Скопировать "+title.toLowerCase(Locale.ROOT));
        line.addView(copy);
        col.addView(line);
    }
    AlertDialog dialog;
    void open(String action,String scheme,String value){
        try{ startActivity(new Intent(action,Uri.fromParts(scheme,value,null))); }
        catch(ActivityNotFoundException ex){
            Toast.makeText(this,"Нет подходящего приложения. Удерживайте контакт для копирования.",Toast.LENGTH_LONG).show();
        }
    }
    void about(){
        new AlertDialog.Builder(this).setTitle("НИССА · 1.3.0")
            .setMessage("Справочник сотрудников\nУчебный проект ПМ.01 · NDPP\n\nДанные вымышлены. Справочник доступен без интернета. Изменения хранятся на этом устройстве. Режим администратора доступен без пароля.")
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
