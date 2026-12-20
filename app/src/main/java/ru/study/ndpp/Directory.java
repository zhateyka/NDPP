package ru.study.ndpp;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import org.json.*;
import java.util.*;
import java.io.*;

final class Directory {
    private static final int DATA_VERSION = 3;
    final List<Person> people = new ArrayList<>();
    final Set<Integer> stars = new HashSet<>();
    final SQLiteDatabase db;
    final List<String> departments = new ArrayList<>();
    boolean stale;

    Directory(Context context) {
        db = context.openOrCreateDatabase("directory.db", 0, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS people(id INTEGER PRIMARY KEY,name TEXT,dep TEXT,job TEXT,phone TEXT,email TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS stars(id INTEGER PRIMARY KEY)");
        db.execSQL("CREATE TABLE IF NOT EXISTS departments(name TEXT PRIMARY KEY)");
        db.execSQL("INSERT OR IGNORE INTO departments SELECT DISTINCT dep FROM people");
        if (db.getVersion() < DATA_VERSION) {
            try { restore(context); }
            catch (Exception ex) { stale = true; }
        }
        read();
    }

    private void read() {
        people.clear();
        stars.clear();
        departments.clear();
        try (Cursor c = db.rawQuery("SELECT name FROM departments ORDER BY name", null)) {
            while (c.moveToNext()) departments.add(c.getString(0));
        }
        try (Cursor c = db.rawQuery("SELECT * FROM people ORDER BY name", null)) {
            while (c.moveToNext()) people.add(new Person(c.getInt(0), c.getString(1),
                    c.getString(2), c.getString(3), c.getString(4), c.getString(5)));
        }
        try (Cursor c = db.rawQuery("SELECT id FROM stars", null)) {
            while (c.moveToNext()) stars.add(c.getInt(0));
        }
    }

    void restore(Context ctx) throws Exception {
        StringBuilder text = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                ctx.getAssets().open("people.json"), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) text.append(line);
        }
        importRows(new JSONArray(text.toString()));
    }

    void importRows(JSONArray rows) throws Exception {
        if (rows.length() == 0) throw new IOException("Пустой список");
        db.beginTransaction();
        try {
            db.execSQL("DELETE FROM people");
            db.execSQL("DELETE FROM departments");
            Set<String> phones = new HashSet<>(), emails = new HashSet<>();
            for (int i=0; i<rows.length(); i++) {
                JSONObject o = rows.getJSONObject(i);
                for (String key : new String[]{"name","dep","job","phone","email"})
                    if (!(o.get(key) instanceof String)) throw new IOException("Некорректное поле: " + key);
                Person p = new Person(o.getInt("id"), o.getString("name"), o.getString("dep"),
                        o.getString("job"), o.getString("phone"), o.getString("email"));
                if (!phones.add(p.phone) || !emails.add(p.email.toLowerCase(Locale.ROOT)))
                    throw new IOException("Повтор контакта");
                db.execSQL("INSERT OR IGNORE INTO departments VALUES(?)", new Object[]{p.dep});
                db.execSQL("INSERT INTO people VALUES(?,?,?,?,?,?)",
                        new Object[]{p.id,p.name,p.dep,p.job,p.phone,p.email});
            }
            db.execSQL("DELETE FROM stars");
            db.setVersion(DATA_VERSION);
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        stale = false;
        read();
    }

    private void change(Runnable action) {
        db.beginTransaction();
        try {
            action.run();
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        read();
    }

    void save(Person original, String name, String dep, String job, String number, String mail) {
        Person p = Entries.validate(people, original, name, dep, job, number, mail);
        if (!departments.contains(dep)) throw new IllegalArgumentException("Выберите подразделение");
        change(() -> {
            if (original == null)
                db.execSQL("INSERT INTO people(name,dep,job,phone,email) VALUES(?,?,?,?,?)",
                        new Object[]{p.name,p.dep,p.job,p.phone,p.email});
            else
                db.execSQL("UPDATE people SET name=?,dep=?,job=?,phone=?,email=? WHERE id=?",
                        new Object[]{p.name,p.dep,p.job,p.phone,p.email,original.id});
        });
    }

    void remove(Person p) {
        change(() -> {
            db.execSQL("DELETE FROM stars WHERE id=?", new Object[]{p.id});
            db.execSQL("DELETE FROM people WHERE id=?", new Object[]{p.id});
        });
    }

    String department(String old, String input) {
        String name = Entries.department(departments,old,input);
        change(() -> {
            if (old == null)
                db.execSQL("INSERT INTO departments VALUES(?)", new Object[]{name});
            else {
                db.execSQL("UPDATE departments SET name=? WHERE name=?", new Object[]{name,old});
                db.execSQL("UPDATE people SET dep=? WHERE dep=?", new Object[]{name,old});
            }
        });
        return name;
    }

    void removeDepartment(String name) {
        for (Person p : people) if (p.dep.equals(name))
            throw new IllegalArgumentException("Сначала переведите сотрудников в другой отдел");
        change(() -> db.execSQL("DELETE FROM departments WHERE name=?",new Object[]{name}));
    }

    void toggle(int id) {
        if (stars.contains(id)) {
            db.execSQL("DELETE FROM stars WHERE id=?", new Object[]{id});
            stars.remove(id);
        } else {
            db.execSQL("INSERT INTO stars VALUES(?)", new Object[]{id});
            stars.add(id);
        }
    }
}
