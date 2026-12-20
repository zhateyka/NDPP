package ru.study.ndpp;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class EntriesTest {
    private final Person original = new Person(11,"Котов Иван","Отдел IT","Инженер",
            "+79000000000","ivan@example.org");
    private final List<Person> contacts = Collections.singletonList(original);

    private Person add(String phone, String mail) {
        return Entries.validate(contacts,null,"Орлов Пётр","Склад","Кладовщик",phone,mail);
    }

    @Test public void nationalNumber() {
        assertEquals("+79000000001",add("8 (900) 000-00-01","p@example.org").phone);
    }

    @Test public void editKeepsId() {
        Person p = Entries.validate(contacts,original,"Котов Иван","IT","Стажёр",
                original.phone,original.email);
        assertEquals(11,p.id);
        assertEquals("Стажёр",p.job);
    }

    @Test(expected=IllegalArgumentException.class) public void duplicateNumber() {
        add("8 900 000 00 00","p@example.org");
    }

    @Test(expected=IllegalArgumentException.class) public void duplicateEmail() {
        add("+79000000001"," IVAN@example.org ");
    }

    @Test(expected=IllegalArgumentException.class) public void invalidEmail() {
        add("+79000000001","ivan@a..org");
    }

    @Test(expected=IllegalArgumentException.class) public void invalidPhone() {
        add("8900","p@example.org");
    }

    @Test(expected=IllegalArgumentException.class) public void blankJob() {
        Entries.validate(contacts,null,"Орлов Пётр","Склад","  ","+79000000001","p@example.org");
    }

    @Test(expected=IllegalArgumentException.class) public void duplicateDepartment() {
        Entries.department(Arrays.asList("Отдел IT"),null," отдел   it ");
    }

    @Test(expected=IllegalArgumentException.class) public void reservedDepartment() {
        Entries.department(Collections.emptyList(),null,"Все отделы");
    }

    @Test public void renameCase() {
        assertEquals("Склад",Entries.department(Arrays.asList("склад"),"склад"," Склад "));
    }

    @Test public void renamedIT() {
        assertTrue(original.matches("ИТ-отдел","",false,false));
    }
}
