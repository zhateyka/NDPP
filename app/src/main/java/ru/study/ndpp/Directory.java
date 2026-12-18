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
    boolean stale;

    Directory(Context context) {
        db = context.openOrCreateDatabase("directory.db", 0, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS people(id INTEGER PRIMARY KEY,name TEXT,dep TEXT,job TEXT,phone TEXT,email TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS stars(id INTEGER PRIMARY KEY)");
        if (db.getVersion() < DATA_VERSION) {
            try { load(context); }
            catch (Exception ex) { stale = true; }
        }
        try (Cursor c = db.rawQuery("SELECT * FROM people ORDER BY name", null)) {
            while (c.moveToNext()) people.add(new Person(c.getInt(0), c.getString(1),
                    c.getString(2), c.getString(3), c.getString(4), c.getString(5)));
        }
        try (Cursor c = db.rawQuery("SELECT id FROM stars", null)) {
            while (c.moveToNext()) stars.add(c.getInt(0));
        }
    }

    private void load(Context ctx) throws Exception {
        StringBuilder text = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                ctx.getAssets().open("people.json"), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) text.append(line);
        }
        JSONArray rows = new JSONArray(text.toString());
        if (rows.length() == 0) throw new IOException("Пустой список");
        db.beginTransaction();
        try {
            db.execSQL("DELETE FROM people");
            for (int i=0; i<rows.length(); i++) {
                JSONObject o = rows.getJSONObject(i);
                Person p = new Person(o.getInt("id"), o.getString("name"), o.getString("dep"),
                        o.getString("job"), o.getString("phone"), o.getString("email"));
                db.execSQL("INSERT INTO people VALUES(?,?,?,?,?,?)",
                        new Object[]{p.id,p.name,p.dep,p.job,p.phone,p.email});
            }
            db.execSQL("DELETE FROM stars WHERE id NOT IN (SELECT id FROM people)");
            db.setVersion(DATA_VERSION);
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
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
