package ru.study.ndpp;

import java.util.List;

final class Entries {
    static String department(List<String> names, String old, String input) {
        String name = input.trim().replaceAll("\\s+", " ");
        if (name.isEmpty() || name.equalsIgnoreCase("Все отделы"))
            throw new IllegalArgumentException("Укажите название подразделения");
        for (String other : names)
            if (!other.equals(old) && other.equalsIgnoreCase(name))
                throw new IllegalArgumentException("Такое подразделение уже есть");
        return name;
    }

    static Person validate(List<Person> people, Person original, String name, String dep,
                           String job, String number, String mail) {
        if (name.trim().isEmpty() || job.trim().isEmpty() || dep.trim().isEmpty())
            throw new IllegalArgumentException("Заполните ФИО, должность и подразделение");
        String phone = number.replaceAll("[\\s()\\-]", "").replaceFirst("^[78](?=\\d{10}$)", "+7");
        if (!phone.matches("\\+7\\d{10}"))
            throw new IllegalArgumentException("Укажите номер в формате +7 900 000-00-00");
        String email = mail.trim();
        if (!email.matches("[\\w+-]+(?:\\.[\\w+-]+)*@(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,}"))
            throw new IllegalArgumentException("Проверьте адрес электронной почты");
        for (Person p : people) {
            if (original != null && original.id == p.id) continue;
            if (p.phone.equals(phone)) throw new IllegalArgumentException("Этот номер уже указан у " + p.name);
            if (p.email.equalsIgnoreCase(email)) throw new IllegalArgumentException("Эта почта уже указана у " + p.name);
        }
        return new Person(original == null ? 1 : original.id, name, dep, job, phone, email);
    }
}
