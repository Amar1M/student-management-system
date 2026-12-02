import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Quick checks for Student and StudentManager. No JUnit needed.  Run: java StudentManagerTest
 */
public class StudentManagerTest {
    private static int passed = 0, failed = 0;

    private static void check(String name, Object expected, Object actual) {
        boolean ok = java.util.Objects.equals(expected, actual);
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name + "  [expected " + expected + ", got " + actual + "]");
    }

    public static void main(String[] args) throws Exception {
        // ---- Student ----
        Student a = new Student(1, "Amar", "MCA", "9876543210", new int[]{78, 85, 92});
        check("total", 255, a.total());
        check("average", 85.0, a.average());
        check("grade A", "A", a.grade());
        check("csv round-trip", "1,Amar,MCA,9876543210,78,85,92", Student.fromCsv(a.toCsv()).toCsv());
        check("bad csv -> null", null, Student.fromCsv("1,Amar,MCA"));
        check("marks out of range -> null", null, Student.fromCsv("1,Amar,MCA,9876543210,78,105,92"));

        // ---- StudentManager ----
        StudentManager m = new StudentManager();
        check("add first student", true, m.add(a));
        check("duplicate roll number rejected", false, m.add(new Student(1, "X", "MCA", "9876543210", new int[]{1, 2, 3})));
        m.add(new Student(2, "Divya",  "MCA", "9812345670", new int[]{65, 58, 70}));   // total 193
        m.add(new Student(3, "Rahul",  "MCA", "9900112233", new int[]{35, 40, 38}));   // total 113
        check("size", 3, m.size());
        check("find roll 2", "Divya", m.find(2).getName());
        check("find unknown -> null", null, m.find(99));

        check("update existing", true, m.update(3, "Rahul K", "MCA", "9900112233", new int[]{50, 60, 70}));
        check("updated name", "Rahul K", m.find(3).getName());
        check("update unknown -> false", false, m.update(42, "No", "MCA", "9900112233", new int[]{1, 1, 1}));

        check("topper", "Amar", m.topper().getName());
        check("class average ~ 69.78  (85.0, 64.33, 60.0)", true, Math.abs(m.classAverage() - 69.7777) < 0.001);

        m.sortByTotalDesc();
        check("sort by total desc (255, 193, 180)", Arrays.asList(1, 2, 3), rolls(m.all()));
        m.sortByName();
        check("sort by name", Arrays.asList("Amar", "Divya", "Rahul K"), names(m.all()));

        check("remove existing", true, m.remove(2));
        check("remove unknown -> false", false, m.remove(2));
        check("size after delete", 2, m.size());

        // ---- save / load ----
        Path tmp = Files.createTempFile("students", ".txt");
        m.save(tmp);
        Files.write(tmp, Arrays.asList(Files.readAllLines(tmp).get(0), Files.readAllLines(tmp).get(1), "bad,line"));
        StudentManager m2 = new StudentManager();
        check("load skips bad lines", 1, m2.load(tmp));
        check("load restores size", 2, m2.size());
        check("load restores data", "Rahul K", m2.find(3).getName());
        Files.delete(tmp);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static List<Integer> rolls(List<Student> list) {
        List<Integer> out = new java.util.ArrayList<>();
        for (Student s : list) out.add(s.getRollNo());
        return out;
    }

    private static List<String> names(List<Student> list) {
        List<String> out = new java.util.ArrayList<>();
        for (Student s : list) out.add(s.getName());
        return out;
    }
}
