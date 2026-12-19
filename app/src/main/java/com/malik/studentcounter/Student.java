package com.malik.studentcounter;

/** Simple model class representing one document from the "students" collection. */
public class Student {

    private final String id;
    private final String name;
    private final String section;

    public Student(String id, String name, String section) {
        this.id = id;
        this.name = name;
        this.section = section;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSection() {
        return section;
    }
}
