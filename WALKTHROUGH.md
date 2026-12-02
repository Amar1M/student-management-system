# Student Management System - Code Walkthrough

Read this top to bottom once (20 minutes) and you will be able to explain every part of the project.

## 0. The 30-second picture

```
data/students.txt --load()--> StudentManager (ArrayList<Student>) <--add / update / remove / sort-- Main (menu + Scanner)
                                      |
                                  Student  (rollNo, name, branch, phone, marks[3])  -> total(), average(), grade()
                                      |
                                      +--save()--> data/students.txt
```

Three classes, one job each:

| Class | Job | Python equivalent |
|---|---|---|
| `Student` | one row of data + calculations about itself (total, average, grade, CSV) | a dataclass with methods |
| `StudentManager` | the list of students + the rules (unique roll no, sorting, save/load) | a service class holding `self.students = []` |
| `Main` | the screen and keyboard: menu, read input, print output | the `while True:` menu script |

`Main` never touches the `ArrayList` directly - it only calls `StudentManager` methods.
`StudentManager` never prints anything - it returns values and `Main` prints them.

---

## 1. Student.java (the model)

```java
private final int rollNo;        // key: set once in the constructor, never changes
private String name;             // these four can change later (Update option)
private String branch;
private String phone;
private int[] marks = new int[3];
```

* `private` = only code inside this class can touch the field. Others use getters/setters.
* `final` = cannot be reassigned after the constructor. The roll number is the identity of the student.

**Constructor**

```java
public Student(int rollNo, String name, String branch, String phone, int[] marks) {
    this.rollNo = rollNo;   // this.name = the field;  name = the parameter
    ...
}
```

`this` means "the current object". We need it because the parameter and the field have the same name.

**Calculations**

```java
public int total() {
    int sum = 0;
    for (int m : marks) sum += m;      // for-each: "for m in marks"
    return sum;
}
public double average() {
    return (double) total() / marks.length;   // cast to double: 193 / 3 must give 64.33, not 64
}
public String grade() {
    double avg = average();
    if (avg >= 75) return "A";
    if (avg >= 60) return "B";
    if (avg >= 40) return "C";
    return "F";
}
```

**CSV - two directions**

```java
public String toCsv() {                       // object -> line
    return rollNo + "," + name + "," + branch + "," + phone + "," + marks[0] + "," + marks[1] + "," + marks[2];
}

public static Student fromCsv(String line) {  // line -> object (static = no object needed, like @staticmethod)
    try {
        String[] f = line.split(",");
        if (f.length != 7) return null;                       // wrong number of fields
        int roll = Integer.parseInt(f[0].trim());
        ...
        if (roll <= 0 || name.isEmpty()) return null;
        for (int m : marks) if (m < 0 || m > 100) return null;
        return new Student(roll, name, branch, phone, marks);
    } catch (RuntimeException e) {            // NumberFormatException etc.
        return null;                          // a bad line never crashes the program
    }
}
```

`fromCsv` is the single place where the validation rules live, so the console and the file loader share them.

**toString**

```java
@Override
public String toString() {
    return String.format("Roll %3d | %-12s | %-5s | %-10s | marks %-15s | total %3d | avg %5.1f | grade %s", ...);
}
```

`@Override` replaces the default `toString()` every Java object has, so `System.out.println(student)` prints a readable line.
Format codes: `%3d` integer in 3 characters, `%-12s` text left-aligned in 12 characters, `%5.1f` float with 1 decimal.

---

## 2. StudentManager.java (the list + the rules)

```java
private final List<Student> students = new ArrayList<>();
```

`List` is the interface, `ArrayList` the implementation (grows automatically, like a Python list).
`<Student>` = generics: only `Student` objects can go in, and getters return `Student` without casting.
`final` = the variable always points to this one list (we add/remove objects, we never replace the list).

**Add - with the uniqueness rule**

```java
public boolean add(Student s) {
    if (find(s.getRollNo()) != null) return false;   // duplicate roll number
    students.add(s);
    return true;
}
```

**Find - linear search**

```java
public Student find(int rollNo) {
    for (Student s : students)
        if (s.getRollNo() == rollNo) return s;
    return null;                                      // "None" in Python
}
```

**Update / Remove - find first, then act**

```java
public boolean update(int rollNo, String name, String branch, String phone, int[] marks) {
    Student s = find(rollNo);
    if (s == null) return false;
    s.setName(name); s.setBranch(branch); s.setPhone(phone); s.setMarks(marks);
    return true;
}
public boolean remove(int rollNo) {
    Student s = find(rollNo);
    if (s == null) return false;
    students.remove(s);          // remove by object
    return true;
}
```

**Sorting - a Comparator is just "the rule for ordering"**

```java
public void sortByRoll() {
    students.sort(Comparator.comparingInt(Student::getRollNo));          // key = roll number, ascending
}
public void sortByName() {
    students.sort(Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER));   // A-Z, ignore case
}
public void sortByTotalDesc() {
    students.sort((a, b) -> Integer.compare(b.total(), a.total()));     // b before a = descending
}
```

* `Student::getRollNo` is a method reference - Python's `key=lambda s: s.roll_no`.
* `(a, b) -> Integer.compare(b.total(), a.total())` is a lambda: negative = a first, positive = b first.
  Comparing `b` with `a` reverses the order = highest total first.

**Topper and average - one pass each**

```java
public Student topper() {
    if (students.isEmpty()) return null;
    Student best = students.get(0);
    for (Student s : students)
        if (s.total() > best.total()) best = s;
    return best;
}
public double classAverage() {
    if (students.isEmpty()) return 0;
    double sum = 0;
    for (Student s : students) sum += s.average();
    return sum / students.size();
}
```

**Save / load**

```java
public void save(Path file) throws IOException {
    List<String> lines = new ArrayList<>();
    for (Student s : students) lines.add(s.toCsv());
    Files.write(file, lines);                 // one line per student
}

public int load(Path file) throws IOException {
    students.clear();
    int skipped = 0;
    for (String line : Files.readAllLines(file)) {
        if (line.trim().isEmpty()) continue;
        Student s = Student.fromCsv(line);    // null if the line is bad
        if (s == null || !add(s)) skipped++;  // bad line or duplicate -> skipped
    }
    return skipped;
}
```

`throws IOException` = "I don't handle file errors myself; the caller must". `Main` wraps the call in try/catch.

---

## 3. Main.java (the menu)

**Static fields = program-wide**

```java
private static final Path DATA_FILE = Paths.get("data", "students.txt");
private static final StudentManager manager = new StudentManager();
private static final Scanner sc = new Scanner(System.in);
```

`static` = one copy shared by every method (like a module-level variable in Python). All menu methods use `manager` and `sc`.

**Start-up**

```java
if (Files.exists(DATA_FILE)) {
    int skipped = manager.load(DATA_FILE);        // inside try/catch for IOException
    System.out.println("Loaded " + manager.size() + " student(s) ...");
} else {
    seedSampleData();                             // 5 sample students on first run
}
```

**The menu loop**

```java
while (true) {
    printMenu();
    String choice = sc.nextLine().trim();          // read one whole line
    switch (choice) {                              // switch works on Strings in Java
        case "1": addStudent();                              break;
        case "6": manager.sortByTotalDesc(); viewAll();      break;   // two statements, then break
        case "0": save(); System.out.println("Bye!");        return;   // return exits main = program ends
        default:  System.out.println("Invalid option.");
    }
}
```

Python equivalent: `while True:` + `if choice == "1": ... elif ... else: ...`. `break` leaves the switch; `default` = else.

**Input helpers - "keep asking until valid"**

```java
private static int readInt(String prompt) {
    while (true) {
        System.out.print(prompt);
        try {
            return Integer.parseInt(sc.nextLine().trim());     // valid -> exit the loop by returning
        } catch (NumberFormatException e) {
            System.out.println("Numbers only, please.");       // invalid -> loop again
        }
    }
}
```

* `readText`: rejects empty text and text containing a comma (commas would break the CSV).
* `readPhone`: `s.matches("\\d{10}")` = exactly 10 digits (`\\d` inside a Java string is `\d` in the regex).
* `readMarks`: three times `readInt` with the range check 0-100.

**Menu actions**

| Method | Steps |
|---|---|
| `addStudent` | roll (positive? unique?) -> name -> branch -> phone -> marks -> `new Student(...)` -> `manager.add(...)` -> "Added" |
| `viewAll` | `manager.all()` -> if empty say so -> else print each (uses `toString`) |
| `search` | `manager.find(roll)` -> print it or "Not found." |
| `updateStudent` | find -> show current -> read new values -> `manager.update(...)` -> print updated |
| `deleteStudent` | find -> ask y/n -> `manager.remove(...)` -> "Deleted." / "Cancelled." |
| `showStats` | topper + classAverage with `printf` |
| `save` | `Files.createDirectories(data folder)` -> `manager.save(DATA_FILE)` -> print count |

---

## 4. One flow end to end: option 1 "Add student"

1. Menu prints. You type `1` -> `switch` -> `addStudent()`.
2. `readInt("Roll number: ")` -> you type `6` -> returns 6 (positive, so we continue).
3. `manager.find(6)` loops over the list comparing 1, 2, 3, 4, 5 -> no match -> returns `null` -> not a duplicate.
4. `readText` -> "Keerthi"; `readText` -> "MCA".
5. `readPhone` -> you type `abc` -> regex fails -> "Phone must be exactly 10 digits." -> asks again -> `9812300011` -> ok.
6. `readMarks` -> 90, 85, 80.
7. `new Student(6, "Keerthi", "MCA", "9812300011", new int[]{90, 85, 80})` - the constructor stores the values in the object.
8. `manager.add(student)` -> `find(6)` is still null -> `students.add(student)` -> list size 6 -> returns true.
9. "Added Keerthi." -> back to the top of the `while (true)` loop.
10. Later, option 0 -> `save()` -> for each student `toCsv()` -> `Files.write` -> the file now has 6 lines.

---

## 5. Python -> Java translation table

| Python | Java (as used in this project) |
|---|---|
| `class Student:` + `def __init__(self, ...)` | `class Student` + `public Student(...)` constructor |
| `self.name = name` | `this.name = name;` |
| "private" by convention `_name` | `private String name;` + `getName()` / `setName()` |
| `@staticmethod def from_csv(line)` | `static Student fromCsv(String line)` |
| `def __str__(self)` | `@Override public String toString()` |
| `students = []` | `List<Student> students = new ArrayList<>();` |
| `students.append(s)` | `students.add(s);` |
| `len(students)` | `students.size()` |
| `for s in students:` | `for (Student s : students)` |
| `sorted(students, key=lambda s: s.roll_no)` | `students.sort(Comparator.comparingInt(Student::getRollNo));` |
| `sorted(students, key=lambda s: -s.total())` | `students.sort((a, b) -> Integer.compare(b.total(), a.total()));` |
| `int(input())` inside `try/except ValueError` | `Integer.parseInt(sc.nextLine().trim())` inside `try/catch (NumberFormatException e)` |
| `open(path).read().splitlines()` | `Files.readAllLines(path)` |
| `"\n".join(lines)` + write | `Files.write(path, lines)` |
| `re.fullmatch(r"\d{10}", s)` | `s.matches("\\d{10}")` |
| f-string `f"{avg:.1f}"` | `String.format("%.1f", avg)` / `System.out.printf("%.1f", avg)` |
| `None` | `null` |
| `while True:` + `if/elif/else` on `choice` | `while (true)` + `switch (choice) { case "1": ... }` |

---

## 6. How to present it in the interview (60 seconds)

> "It is a console Student Management System in Java with three classes. `Student` is the model - roll number,
> name, branch, phone and three marks - and it computes its own total, average and grade. `StudentManager` holds
> an `ArrayList<Student>` and every operation on it: add with a unique-roll-number check, find by linear search,
> update, delete, sort by roll, name or total using Comparators, topper, class average, and save/load to a text
> file where every line is one student. `Main` is just the menu and input validation - every input goes through a
> helper that keeps asking until the value is valid. There is also a test class with 24 checks."

Follow-ups you should be ready for (answers are in README section 5): why three classes, how sorting works,
how the topper is found, how search could be faster (HashMap / binary search), how bad input is handled,
how saving works, what to add next.

---

## 7. "Change it live" - small modifications they might ask for

| Request | Change |
|---|---|
| Sort by average instead of total | `students.sort((a, b) -> Double.compare(b.average(), a.average()));` |
| List only one branch | loop over `all()` and print where `s.getBranch().equalsIgnoreCase(branch)` |
| Faster search | keep a `HashMap<Integer, Student>` beside the list; `find` becomes O(1) |
| Never delete the topper | in `deleteStudent`, compare `s == manager.topper()` before removing |
| Count students per grade | loop, `switch (s.grade())` with four counters |
