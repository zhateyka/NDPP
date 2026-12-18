package ru.study.ndpp;

import org.junit.Test;
import static org.junit.Assert.*;

public class PersonTest {
    Person p = new Person(1,"Семёнов Пётр Максимович","IT-отдел","Инженер","+79005550110","semenov@mail.ru");
    @Test public void all(){ assertTrue(p.matches("","",false,false)); }
    @Test public void surname(){ assertTrue(p.matches("семен","",false,false)); }
    @Test public void multi(){ assertTrue(p.matches(" ПЕТР   семёН ","",false,false)); }
    @Test public void role(){ assertTrue(p.matches("инжен","",false,false)); }
    @Test public void department(){ assertTrue(p.matches("ит","IT-отдел",false,false)); }
    @Test public void otherDepartment(){ assertFalse(p.matches("","Склад",false,true)); }
    @Test public void noResults(){ assertFalse(p.matches("бухгалтер","",false,true)); }
    @Test public void marked(){ assertTrue(p.matches("петр","",true,true)); }
    @Test public void unmarked(){ assertFalse(p.matches("петр","",true,false)); }
    @Test(expected=IllegalArgumentException.class) public void invalidEmail(){new Person(2,p.name,p.dep,p.job,p.phone,"broken");}
    @Test(expected=IllegalArgumentException.class) public void invalidNumber(){new Person(2,p.name,p.dep,p.job,"123",p.email);}
    @Test(expected=IllegalArgumentException.class) public void blank(){new Person(2,"  ",p.dep,p.job,p.phone,p.email);}

    @Test public void phone(){assertTrue(p.matches("7900555","",false,false));}
    @Test public void email(){assertTrue(p.matches("SEMENOV@MAIL","",false,false));}
    @Test public void initials(){
        Person q=new Person(2,"  Котов   Иван ",p.dep,p.job,p.phone,p.email);
        assertEquals("КИ",q.initials);
    }
    @Test public void partialMatch(){assertFalse(p.matches("Петр склад","",false,false));}

    private final Person other = new Person(31, "Зайцева Софья Олеговна", "Отдел документооборота",
            "Специалист", "+79005550116", "zaitseva@mail.ru");

    @Test public void itDepartmentAliases() {
        for (String query : new String[]{"ит-отдел", "IT-отдел", "ИТ", "it", "ит отдел", "IT отдел", "ИТ‑отдел"}) {
            assertTrue(query, p.matches(query, "", false, false));
            assertFalse(query, other.matches(query, "", false, false));
        }
    }

    @Test public void surnameAndEmailStillSearchable() {
        for (String query : new String[]{"Зайцева", "zaitseva", "ZAITSEVA@MAIL.RU", "itsev"})
            assertTrue(query, other.matches(query, "", false, false));
    }

    @Test public void departmentWithOtherTerms() {
        assertTrue(p.matches("ИТ-отдел семен", "", false, false));
        assertFalse(p.matches("ИТ-отдел зайцева", "", false, false));
        assertFalse(other.matches("IT отдел зайцева", "", false, false));
        assertFalse(p.matches("IT", "Бухгалтерия", false, false));
        assertFalse(p.matches("IT", "", true, false));
    }
}
