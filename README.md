# Student Management System (Java)

A **console Student Management System in plain Java** (no libraries): add, view, search,
update and delete students, sort by name or total marks, see the topper and class average,
and keep everything saved in a text file.

Three small classes + one test class, ~450 lines in total. Built to show **OOP**, **ArrayList +
Comparator sorting**, **input validation**, **file persistence** and **automated checks**.

---

## 1. Run it

```bash
cd StudentManagementSystem-Java
javac *.java                # compile
java Main                   # run - loads data/students.txt (5 sample students)
java StudentManagerTest     # 24 quick checks -> "24 passed, 0 failed"
```

Windows: double-click `run.bat`.  Linux/Mac: `./run.sh`.

---

## 2. Features (menu)

| Option | What it does |
|---|---|
| 1. Add student | roll no (unique, positive), name, branch, phone (exactly 10 digits), 3 marks (0-100 each) |
| 2. View all | prints every student: roll, name, branch, phone, marks, total, average, grade |
| 3. Search | by roll number (linear search) |
| 4. Update | change name, branch, phone and marks of an existing roll number |
| 5. Delete | asks for confirmation before removing |
| 6. Sort by total | highest total first (Comparator), then shows the list |
| 7. Sort by name | A-Z, case-insensitive (Comparator), then shows the list |
| 8. Stats | topper (one pass) + class average |
| 9. Save | writes `data/students.txt` (also saved automatically on exit) |

Grades: A (avg >= 75), B (>= 60), C (>= 40), F otherwise.

---

## 2b. Web version (same core, browser UI)

```bash
javac *.java && java WebMain        # then open http://localhost:8080
```

`WebMain` is a second front-end: it serves `web/index.html` and a JSON API
(`GET/POST /api/students`, `PUT/DELETE /api/students/{roll}`, `GET /api/stats`) using the JDK's
built-in `HttpServer` - no Spring, no libraries. `Json.java` is a ~150-line JSON parser/escaper.
The console app and the web app share the same `Student` and `StudentManager` classes.
See `DEPLOY.md` for GitHub, Render and Railway steps.

## 3. Files

| File | Lines | Role |
|---|---|---|
| `Student.java` | ~80 | **Model** - roll no, name, branch, phone, marks[3]; `total()`, `average()`, `grade()`, `toCsv()` / `fromCsv()` |
| `StudentManager.java` | ~105 | **Logic** - the `ArrayList<Student>` and every operation on it: add / find / update / remove / sort / topper / average / save / load |
| `Main.java` | ~185 | **Console UI** - menu loop, input helpers that keep asking until the input is valid |
| `WebMain.java` | ~190 | **Web UI server** - built-in `HttpServer`, JSON API, validation, save after every change |
| `Json.java` | ~150 | minimal JSON parser + escaper (no libraries) |
| `web/index.html` | ~230 | the browser page (HTML + CSS + JavaScript in one file) |
| `StudentManagerTest.java` | ~80 | 24 checks for the model and the manager (no JUnit) |
| `data/students.txt` | 5 | one student per line: `roll,name,branch,phone,m1,m2,m3` |

Data flow:  `students.txt -> StudentManager.load() -> ArrayList<Student> -> menu actions -> save()`

---

## 4. Sample session

```
Loaded 5 student(s) from data/students.txt

===== Student Management System =====
1. Add student
2. View all students
3. Search student by roll number
4. Update student
5. Delete student
6. Sort by total marks (highest first) and view
7. Sort by name (A-Z) and view
8. Topper and class average
9. Save to file
0. Exit (saves automatically)
Choose: 6
5 student(s):
  Roll   1 | Amar   | MCA | 9876543210 | marks [78, 85, 92] | total 255 | avg  85.0 | grade A
  Roll   4 | Sneha  | MCA | 9740012345 | marks [80, 95, 70] | total 245 | avg  81.7 | grade A
  Roll   2 | Divya  | MCA | 9812345670 | marks [65, 58, 70] | total 193 | avg  64.3 | grade B
  ...

Choose: 1
Roll number: 6
Name: Keerthi
Branch/Course (e.g. MCA): MCA
Phone (10 digits): abc
Phone must be exactly 10 digits.
Phone (10 digits): 9812300011
Marks in subject 1 (0-100): 101
Marks must be between 0 and 100.
Marks in subject 1 (0-100): 90
Marks in subject 2 (0-100): 85
Marks in subject 3 (0-100): 80
Added Keerthi.
```

---

## 5. Interview talking points (read twice)

**"Explain the project."**
> "A console Student Management System in Java with three classes: Student is the model, StudentManager holds
> the ArrayList and every operation on it, and Main is the menu. You can add, view, search, update and delete
> students, sort by name or total, see the topper and class average, and everything is saved to a text file."

**"Why three classes and not everything in main?"**
> "Separation of concerns. Student knows how to compute its own total and grade. StudentManager knows the rules
> for the list - for example roll numbers must be unique. Main only handles input and output. Each part can be
> tested on its own."

**"How do you sort?"**
> "Collections sort on the ArrayList with a Comparator - `Integer.compare(b.total(), a.total())` for descending
> total, and a case-insensitive name comparator for A-Z. O(n log n)."

**"How do you find the topper?"**
> "One pass, keeping the student with the highest total so far - O(n). No sorting needed."

**"How do you search? How would you make it faster?"**
> "Linear search by roll number, O(n). For a big list I would keep a HashMap<Integer, Student> for O(1) lookup,
> or keep the list sorted by roll number and use binary search."

**"How do you handle wrong input?"**
> "Every input goes through a helper that keeps asking until the value is valid - numbers only, 10-digit phone,
> marks 0-100, non-empty text without commas. Roll numbers must be unique, and delete asks for confirmation."

**"How does saving work?"**
> "Each student becomes one CSV line in data/students.txt. On start the file is loaded; lines that do not parse
> are skipped and counted, so a corrupted line never crashes the program. The same validation lives in
> Student.fromCsv, so the console and the file loader share one set of rules."

**"What would you add next?"**
> "Edit single fields instead of re-typing everything, a HashMap index for roll numbers, a GUI or a REST API
> with Spring Boot, and JUnit 5 tests."

---

## 6. Concepts used (quick revision)
- class, `private` fields, constructor, getters/setters, `final` key field, `@Override toString`
- `int[]` array, for-each, `ArrayList`, `Collections`/`List.sort` with `Comparator` (method references + lambda)
- `switch` inside a `while (true)` menu loop, `Scanner`, `try/catch` for `NumberFormatException`
- `String.matches("\\d{10}")` validation; `Files.readAllLines` / `Files.write`
- linear search, running maximum (topper), running sum (average), if/else-if grade rules
