import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * All operations on the list of students: add, find, update, delete, sort, save and load.
 * Main only talks to this class - it never touches the ArrayList directly.
 */
public class StudentManager {
    private final List<Student> students = new ArrayList<>();

    /** Adds a student; returns false if the roll number already exists. */
    public boolean add(Student s) {
        if (find(s.getRollNo()) != null) return false;
        students.add(s);
        return true;
    }

    /** Linear search by roll number - O(n). Returns null if not found. */
    public Student find(int rollNo) {
        for (Student s : students)
            if (s.getRollNo() == rollNo) return s;
        return null;
    }

    /** Deletes the student with this roll number; returns false if not found. */
    public boolean remove(int rollNo) {
        Student s = find(rollNo);
        if (s == null) return false;
        students.remove(s);
        return true;
    }

    /** Updates name, branch, phone and marks of an existing student. */
    public boolean update(int rollNo, String name, String branch, String phone, int[] marks) {
        Student s = find(rollNo);
        if (s == null) return false;
        s.setName(name);
        s.setBranch(branch);
        s.setPhone(phone);
        s.setMarks(marks);
        return true;
    }

    public List<Student> all() {
        return students;
    }

    public int size() {
        return students.size();
    }

    /** Sorts the list in place by roll number (ascending). */
    public void sortByRoll() {
        students.sort(Comparator.comparingInt(Student::getRollNo));
    }

    /** Sorts the list in place by name, case-insensitive (A-Z). */
    public void sortByName() {
        students.sort(Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER));
    }

    /** Sorts the list in place by total marks (highest first). */
    public void sortByTotalDesc() {
        students.sort((a, b) -> Integer.compare(b.total(), a.total()));
    }

    /** Student with the highest total - one pass, O(n). Returns null if the list is empty. */
    public Student topper() {
        if (students.isEmpty()) return null;
        Student best = students.get(0);
        for (Student s : students)
            if (s.total() > best.total()) best = s;
        return best;
    }

    /** Average of every student's average. 0 if the list is empty. */
    public double classAverage() {
        if (students.isEmpty()) return 0;
        double sum = 0;
        for (Student s : students) sum += s.average();
        return sum / students.size();
    }

    /** Writes every student as one CSV line. */
    public void save(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Student s : students) lines.add(s.toCsv());
        Files.write(file, lines);
    }

    /** Replaces the list with the students from a CSV file. Returns how many lines were skipped as bad data. */
    public int load(Path file) throws IOException {
        students.clear();
        int skipped = 0;
        for (String line : Files.readAllLines(file)) {
            if (line.trim().isEmpty()) continue;
            Student s = Student.fromCsv(line);
            if (s == null || !add(s)) skipped++;
        }
        return skipped;
    }
}
