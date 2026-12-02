import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

/**
 * Student Management System - console menu.
 *
 * Run:  javac *.java && java Main
 * Data: data/students.txt (loaded at start, saved on exit or with option 9)
 */
public class Main {
    private static final Path DATA_FILE = Paths.get("data", "students.txt");
    private static final StudentManager manager = new StudentManager();
    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        if (Files.exists(DATA_FILE)) {
            try {
                int skipped = manager.load(DATA_FILE);
                System.out.println("Loaded " + manager.size() + " student(s) from " + DATA_FILE
                        + (skipped > 0 ? "  (skipped " + skipped + " bad line(s))" : ""));
            } catch (IOException e) {
                System.out.println("Could not read " + DATA_FILE + ": " + e.getMessage());
            }
        } else {
            seedSampleData();
            System.out.println("No data file found - started with " + manager.size() + " sample students.");
        }

        while (true) {
            printMenu();
            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1": addStudent();                              break;
                case "2": viewAll();                                 break;
                case "3": search();                                  break;
                case "4": updateStudent();                           break;
                case "5": deleteStudent();                           break;
                case "6": manager.sortByTotalDesc(); viewAll();      break;
                case "7": manager.sortByName();    viewAll();        break;
                case "8": showStats();                               break;
                case "9": save();                                    break;
                case "0": save(); System.out.println("Bye!");        return;
                default:  System.out.println("Invalid option.");
            }
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("===== Student Management System =====");
        System.out.println("1. Add student");
        System.out.println("2. View all students");
        System.out.println("3. Search student by roll number");
        System.out.println("4. Update student");
        System.out.println("5. Delete student");
        System.out.println("6. Sort by total marks (highest first) and view");
        System.out.println("7. Sort by name (A-Z) and view");
        System.out.println("8. Topper and class average");
        System.out.println("9. Save to file");
        System.out.println("0. Exit (saves automatically)");
        System.out.print("Choose: ");
    }

    // ---------------------------------------------------------------- menu actions

    private static void addStudent() {
        int roll = readInt("Roll number: ");
        if (roll <= 0) { System.out.println("Roll number must be positive."); return; }
        if (manager.find(roll) != null) { System.out.println("Roll number " + roll + " already exists."); return; }
        String name   = readText("Name: ");
        String branch = readText("Branch/Course (e.g. MCA): ");
        String phone  = readPhone("Phone (10 digits): ");
        int[] marks   = readMarks();
        manager.add(new Student(roll, name, branch, phone, marks));
        System.out.println("Added " + name + ".");
    }

    private static void viewAll() {
        List<Student> list = manager.all();
        if (list.isEmpty()) { System.out.println("No students."); return; }
        System.out.println(list.size() + " student(s):");
        for (Student s : list) System.out.println("  " + s);
    }

    private static void search() {
        Student s = manager.find(readInt("Roll number: "));
        System.out.println(s == null ? "Not found." : s);
    }

    private static void updateStudent() {
        Student s = manager.find(readInt("Roll number to update: "));
        if (s == null) { System.out.println("Not found."); return; }
        System.out.println("Current: " + s);
        String name   = readText("New name: ");
        String branch = readText("New branch/course: ");
        String phone  = readPhone("New phone (10 digits): ");
        int[] marks   = readMarks();
        manager.update(s.getRollNo(), name, branch, phone, marks);
        System.out.println("Updated: " + s);
    }

    private static void deleteStudent() {
        Student s = manager.find(readInt("Roll number to delete: "));
        if (s == null) { System.out.println("Not found."); return; }
        System.out.print("Delete " + s.getName() + " (roll " + s.getRollNo() + ")? (y/n): ");
        if (sc.nextLine().trim().equalsIgnoreCase("y")) {
            manager.remove(s.getRollNo());
            System.out.println("Deleted.");
        } else {
            System.out.println("Cancelled.");
        }
    }

    private static void showStats() {
        if (manager.size() == 0) { System.out.println("No students."); return; }
        System.out.println("Topper: " + manager.topper());
        System.out.printf("Class average: %.1f  (%d students)%n", manager.classAverage(), manager.size());
    }

    private static void save() {
        try {
            Files.createDirectories(DATA_FILE.getParent());
            manager.save(DATA_FILE);
            System.out.println("Saved " + manager.size() + " student(s) to " + DATA_FILE);
        } catch (IOException e) {
            System.out.println("Save failed: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- input helpers (keep asking until valid)

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Numbers only, please.");
            }
        }
    }

    private static String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            if (!s.isEmpty() && !s.contains(",")) return s;
            System.out.println("Text cannot be empty or contain commas.");
        }
    }

    private static String readPhone(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            if (s.matches("\\d{10}")) return s;
            System.out.println("Phone must be exactly 10 digits.");
        }
    }

    private static int[] readMarks() {
        int[] marks = new int[3];
        for (int i = 0; i < 3; i++) {
            while (true) {
                int m = readInt("Marks in subject " + (i + 1) + " (0-100): ");
                if (m >= 0 && m <= 100) { marks[i] = m; break; }
                System.out.println("Marks must be between 0 and 100.");
            }
        }
        return marks;
    }

    private static void seedSampleData() {
        manager.add(new Student(1, "Amar",   "MCA", "9876543210", new int[]{78, 85, 92}));
        manager.add(new Student(2, "Divya",  "MCA", "9812345670", new int[]{65, 58, 70}));
        manager.add(new Student(3, "Rahul",  "MCA", "9900112233", new int[]{35, 40, 38}));
        manager.add(new Student(4, "Sneha",  "MCA", "9740012345", new int[]{80, 95, 70}));
        manager.add(new Student(5, "Vikram", "MCA", "9632109876", new int[]{55, 62, 48}));
    }
}
