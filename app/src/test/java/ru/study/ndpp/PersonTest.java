package ru.study.ndpp;

import org.junit.Test;
import static org.junit.Assert.*;

public class PersonTest {
    Person p = new Person(1,"Семёнов Пётр Максимович","ИТ-отдел","Инженер","+12025550110","test@example.org");
    @Test public void all(){ assertTrue(p.matches("","",false,false)); }
    @Test public void surname(){ assertTrue(p.matches("семен","",false,false)); }
    @Test public void multi(){ assertTrue(p.matches(" ПЕТР   семёН ","",false,false)); }
    @Test public void role(){ assertTrue(p.matches("инжен","",false,false)); }
    @Test public void department(){ assertTrue(p.matches("ит-от","ИТ-отдел",false,false)); }
    @Test public void otherDepartment(){ assertFalse(p.matches("","Склад",false,true)); }
    @Test public void noResults(){ assertFalse(p.matches("бухгалтер","",false,true)); }
    @Test public void marked(){ assertTrue(p.matches("петр","",true,true)); }
    @Test public void unmarked(){ assertFalse(p.matches("петр","",true,false)); }
    @Test(expected=IllegalArgumentException.class) public void invalidEmail(){new Person(2,p.name,p.dep,p.job,p.phone,"broken");}
    @Test(expected=IllegalArgumentException.class) public void invalidNumber(){new Person(2,p.name,p.dep,p.job,"123",p.email);}
    @Test(expected=IllegalArgumentException.class) public void blank(){new Person(2,"  ",p.dep,p.job,p.phone,p.email);}

    @Test public void extension(){assertTrue(p.matches("301","",false,false));}
    @Test public void email(){assertTrue(p.matches("TEST@EXAMPLE","",false,false));}
    @Test public void initials(){
        Person q=new Person(2,"  Котов   Иван ",p.dep,p.job,p.phone,p.email);
        assertEquals("КИ",q.initials);
    }
    @Test public void partialMatch(){assertFalse(p.matches("Петр склад","",false,false));}
}
