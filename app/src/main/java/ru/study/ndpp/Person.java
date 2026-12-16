package ru.study.ndpp;

import java.util.Locale;

final class Person {
    final int id;
    final String name, dep, job, phone, email;
    private final String index;
    final String extension, room, initials;

    Person(int id, String name, String dep, String job, String phone, String email) {
        this.id = id;
        this.name = name.trim().replaceAll("\\s+", " ");
        this.dep = dep.trim();
        this.job = job.trim();
        this.phone = phone;
        this.email = email;
        if (id < 1 || this.name.isEmpty() || this.dep.isEmpty() || this.job.isEmpty()
                || !phone.matches("\\+[0-9]{10,15}")
                || !email.matches("[\\w.+-]+@[\\w.-]+\\.[a-zA-Z]{2,}"))
            throw new IllegalArgumentException("Проверьте запись " + id);
        // В учебном наборе добавочные номера и кабинеты условные.
        extension = String.valueOf(300 + id);
        room = String.valueOf(101 + (id-1) % 8);
        String[] parts = this.name.split(" ");
        initials = parts[0].substring(0,1) + (parts.length > 1 ? parts[1].substring(0,1) : "");
        index = norm(name + " " + dep + " " + job + " " + extension + " " + email + " " + phone);
    }

    private static String norm(String text) {
        return text.trim().toLowerCase(Locale.ROOT).replace('ё','е');
    }

    boolean matches(String q, String department, boolean starredOnly, boolean starred) {
        if (starredOnly && !starred) return false;
        if (!department.isEmpty() && !department.equals(dep)) return false;
        for (String word : norm(q).split("\\s+"))
            if (!index.contains(word)) return false;
        return true;
    }
}
