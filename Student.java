import java.util.Arrays;

/**
 * One student: roll number, name, branch, phone and marks in 3 subjects.
 * The roll number is the key and never changes; everything else can be updated.
 */
public class Student {
    private final int rollNo;
    private String name;
    private String branch;
    private String phone;
    private int[] marks = new int[3];

    public Student(int rollNo, String name, String branch, String phone, int[] marks) {
        this.rollNo = rollNo;
        this.name = name;
        this.branch = branch;
        this.phone = phone;
        this.marks = marks;
    }

    public int getRollNo()    { return rollNo; }
    public String getName()   { return name; }
    public String getBranch() { return branch; }
    public String getPhone()  { return phone; }
    public int[] getMarks()   { return marks.clone(); }   // copy, so callers cannot change the marks

    public void setName(String name)     { this.name = name; }
    public void setBranch(String branch) { this.branch = branch; }
    public void setPhone(String phone)   { this.phone = phone; }
    public void setMarks(int[] marks)    { this.marks = marks; }

    /** Sum of the 3 subject marks. */
    public int total() {
        int sum = 0;
        for (int m : marks) sum += m;
        return sum;
    }

    /** Average mark (0-100). */
    public double average() {
        return (double) total() / marks.length;
    }

    /** Grade from the average: A >= 75, B >= 60, C >= 40, otherwise F. */
    public String grade() {
        double avg = average();
        if (avg >= 75) return "A";
        if (avg >= 60) return "B";
        if (avg >= 40) return "C";
        return "F";
    }

    /** CSV line: rollNo,name,branch,phone,m1,m2,m3 */
    public String toCsv() {
        return rollNo + "," + name + "," + branch + "," + phone + ","
                + marks[0] + "," + marks[1] + "," + marks[2];
    }

    /** Builds a Student from a CSV line; returns null if the line is malformed. */
    public static Student fromCsv(String line) {
        try {
            String[] f = line.split(",");
            if (f.length != 7) return null;
            int roll = Integer.parseInt(f[0].trim());
            String name = f[1].trim();
            String branch = f[2].trim();
            String phone = f[3].trim();
            int[] marks = { Integer.parseInt(f[4].trim()), Integer.parseInt(f[5].trim()), Integer.parseInt(f[6].trim()) };
            if (roll <= 0 || name.isEmpty()) return null;
            for (int m : marks)
                if (m < 0 || m > 100) return null;
            return new Student(roll, name, branch, phone, marks);
        } catch (RuntimeException e) {          // NumberFormatException etc.
            return null;
        }
    }

    @Override
    public String toString() {
        return String.format("Roll %3d | %-12s | %-5s | %-10s | marks %-15s | total %3d | avg %5.1f | grade %s",
                rollNo, name, branch, phone, Arrays.toString(marks), total(), average(), grade());
    }
}
