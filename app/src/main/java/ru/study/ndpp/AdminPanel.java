package ru.study.ndpp;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;

final class AdminPanel {
    private final MainActivity a;
    private final Directory dir;
    private LinearLayout form;

    AdminPanel(MainActivity activity) {
        a = activity;
        dir = a.dir;
    }

    private AlertDialog.Builder dialog(String title) {
        return new AlertDialog.Builder(a).setTitle(title).setNegativeButton("Отмена", null);
    }

    private void message(String text) {
        Toast.makeText(a, text, Toast.LENGTH_LONG).show();
    }

    void menu() {
        a.hideKeyboard();
        String[] items = a.admin
            ? new String[]{"Выйти из режима администратора", "Подразделения", "Сбросить справочник", "О проекте"}
            : new String[]{"Режим администратора", "О проекте"};
        dialog("Меню").setItems(items, (d,i) -> {
            if (i == 0) {
                a.admin = !a.admin;
                a.refresh();
            } else if (i == items.length-1) a.about();
            else if (i == 1) departments();
            else confirm("Восстановить справочник?",
                "Вернутся 10 исходных контактов и их подразделения. Все местные изменения и избранное будут удалены. Отменить сброс нельзя.",
                "Сбросить", () -> {
                    try { dir.restore(a); }
                    catch (Exception ex) { throw new IllegalArgumentException("Сброс не выполнен"); }
                    a.only = false;
                    a.reset();
                    a.refresh();
                    message("Исходный справочник восстановлен");
                });
        }).show();
    }

    private void confirm(String title, String detail, String action, Runnable run) {
        AlertDialog box = dialog(title).setMessage(detail).setPositiveButton(action, (d,i) -> {
            if (!a.admin) return;
            try { run.run(); a.refresh(); }
            catch (IllegalArgumentException ex) { message(ex.getMessage()); }
            catch (android.database.SQLException ex) { message("Ошибка записи в базу"); }
        }).show();
        box.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(0xffa32b25);
    }

    void delete(Person p) {
        confirm("Удалить сотрудника?", p.name + "\nЗапись также исчезнет из избранного.",
                "Удалить", () -> dir.remove(p));
    }

    private void begin() {
        form = a.box(false);
        int pad = a.dp(22);
        form.setPadding(pad,a.dp(12),pad,a.dp(6));
    }

    private void caption(String text) {
        a.space(form,6);
        form.addView(a.label(text,13,MainActivity.GREEN,true));
    }

    private EditText field(String title, String value, int type) {
        caption(title);
        EditText field = new EditText(a);
        field.setSingleLine();
        field.setInputType(type);
        field.setTextSize(16);
        field.setTextColor(MainActivity.INK);
        field.setMinHeight(a.dp(48));
        field.setText(value);
        field.setContentDescription(title);
        form.addView(field);
        return field;
    }

    private String value(EditText input) { return input.getText().toString().trim(); }

    private void showForm(String title, Runnable save) {
        TextView error = a.label("",14,0xffa32b25,false);
        error.setVisibility(View.GONE);
        form.addView(error);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(form);
        AlertDialog box = dialog(title).setView(scroll).setPositiveButton("Сохранить", null).show();
        box.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (!a.admin) return;
            try {
                save.run();
                a.refresh();
                box.dismiss();
                return;
            } catch (IllegalArgumentException ex) { error.setText(ex.getMessage()); }
            catch (android.database.SQLException ex) { error.setText("Ошибка записи в базу"); }
            error.setVisibility(View.VISIBLE);
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        });
    }

    void edit(Person p) {
        a.hideKeyboard();
        if (dir.departments.isEmpty()) {
            message("Сначала создайте подразделение");
            editDepartment(null);
            return;
        }
        begin();
        EditText name = field("ФИО", p == null ? "" : p.name, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        caption("Подразделение");
        Spinner dep = new Spinner(a);
        dep.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,
                new ArrayList<>(dir.departments)));
        dep.setSelection(Math.max(0,dir.departments.indexOf(p == null ? a.department : p.dep)));
        dep.setMinimumHeight(a.dp(48));
        form.addView(dep);
        EditText job = field("Должность",p == null ? "" : p.job,InputType.TYPE_CLASS_TEXT);
        EditText phone = field("Телефон",p == null ? "" : p.phone,InputType.TYPE_CLASS_PHONE);
        phone.setHint("+7 900 000-00-00");
        EditText email = field("Электронная почта",p == null ? "" : p.email,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        showForm(p == null ? "Новый сотрудник" : "Изменить контакт", () -> {
            dir.save(p,value(name),(String)dep.getSelectedItem(),value(job),value(phone),value(email));
            a.only = false;
            a.reset();
            message(p == null ? "Сотрудник добавлен" : "Контакт изменён");
        });
    }

    private void departments() {
        ArrayList<String> items = new ArrayList<>(dir.departments);
        items.add(0,"＋ Создать подразделение");
        dialog("Подразделения").setItems(items.toArray(new String[0]),(d,i) -> {
            if (i == 0) { editDepartment(null); return; }
            String name = items.get(i);
            dialog(name).setItems(new String[]{"Переименовать","Удалить"}, (box,index) -> {
                if (index == 0) editDepartment(name);
                else confirm("Удалить подразделение?",name,"Удалить",() -> {
                    dir.removeDepartment(name);
                    if (name.equals(a.department)) a.department = "";
                });
            }).show();
        }).show();
    }

    private void editDepartment(String old) {
        begin();
        EditText name = field("Название",old == null ? "" : old,InputType.TYPE_CLASS_TEXT);
        showForm(old == null ? "Новое подразделение" : "Переименование", () -> {
            String result = dir.department(old,value(name));
            if (a.department.equals(old)) a.department = result;
            message(old == null ? "Подразделение создано" : "Название изменено");
        });
    }
}
