# How to deploy this project

Three levels of "deployed" - do A first, B and C are optional.

---

## A. Publish the code on GitHub (5 minutes)

The folder is already a git repository with everything committed. You only need your GitHub login.

1. On GitHub: **New repository** -> name `student-management-system-java` -> **Private/Public** -> **do not** add README (we have one) -> **Create**.
2. On your laptop, in this folder:

```bash
cd StudentManagementSystem-Java
git remote add origin https://github.com/Amar1M/student-management-system-java.git
git branch -M main
git push -u origin main          # asks for your GitHub username + token
```

3. Open the repo page - README is shown automatically. Your profile `github.com/Amar1M` (on the resume) now lists the project.

> GitHub needs a **personal access token** instead of your password for pushing over HTTPS:
> GitHub -> Settings -> Developer settings -> Personal access tokens -> Generate (repo scope).

---

## B. Run the web version locally

```bash
cd StudentManagementSystem-Java
javac *.java
java WebMain                     # http://localhost:8080
PORT=9090 java WebMain           # or any other port
```

`WebMain` serves `web/index.html` and a JSON API on top of the same `StudentManager` the console app uses.
Every add / update / delete is written to `data/students.txt`.

| Method | Path | Body | Result |
|---|---|---|---|
| GET | `/api/students?sort=roll\|name\|total` | - | JSON array of students |
| POST | `/api/students` | `{"rollNo":7,"name":"Keerthi","branch":"MCA","phone":"9812300011","marks":[90,85,80]}` | 201 + student, 400 validation error, 409 duplicate |
| PUT | `/api/students/7` | same body | 200 + updated student, 404 if missing |
| DELETE | `/api/students/7` | - | `{"ok":true}`, 404 if missing |
| GET | `/api/stats` | - | `{"count":..,"classAverage":..,"topper":{..}}` |

---

## C. Host it for free on the internet

### Render (https://render.com) - easiest
1. Push to GitHub (step A).
2. Render dashboard -> **New +** -> **Web Service** -> connect the GitHub repo.
3. Settings: Runtime **Docker** (uses the included `Dockerfile`), Region Singapore, Instance Free.
   (Or Native: Build command `javac *.java`, Start command `java WebMain` - Render sets `PORT` automatically.)
4. **Create Web Service** -> in ~2 minutes you get a public URL like `https://student-management-system-java.onrender.com`.

### Railway (https://railway.app)
1. New Project -> **Deploy from GitHub repo** -> pick the repo.
2. Railway detects the `Dockerfile` -> Settings -> Networking -> **Generate Domain**.

### Note on data
`data/students.txt` lives inside the container, so on free tiers the data **resets on every redeploy**
(ephemeral disk). For a permanent store you would attach a disk (Render "Disk" / Railway "Volume")
or move to a database - a good "what next" answer in an interview.

---

## D. What to write on the resume / say in the interview
- "Console **and web** Student Management System in Java - the web UI is served by the JDK's built-in
  `HttpServer` with a hand-written JSON layer, **zero dependencies**, same `StudentManager` core as the console app."
- Live URL if you did step C; otherwise the GitHub URL.
