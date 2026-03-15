# 🌌 STAR WARS GALAXY FRAMEWORK  
### Episode III½ — **THE FRAMEWORK STRIKES BACK**

> “In a codebase far, far away, one developer dared to bring balance to modular monoliths…”

---

## 🪐 Overview

Welcome, young Padawan.  
You have discovered the **Galaxy Framework**, an elegant modular monolith for a more civilized age.

Forget microservices chaos, Kubernetes drama, and event-bus wars —  
here, the **Force binds all modules together** in harmony and async orchestration.

### ⚡ Architecture at Hyperspeed
✅ Modular Monolith  
✅ Core = lightweight DI + HTTP + EventChannels  
✅ Joda = Orchestrator (Saga of the Force)  
✅ Jedi + Holocron = Domain Modules  
✅ Fully async using Virtual Threads  
✅ Elegant Star Wars–themed architecture  

The result?  
A **fast, async, zero-boilerplate Java galaxy** where modules communicate through EventChannels and sagas are orchestrated by Joda, the wise one.

---

## ⚙️ Structure of the Galaxy

```
com.starwars.galaxy
├── GalaxyMain.java         ← The chosen one (entry point)
│
├── force/                  ← The Core Force (DI + HTTP + async)
│   ├── Core.java           ← Master of registration
│   ├── EventChannel.java   ← A New Thread awakens
│   ├── Synchronizer.java   ← The Synchronizer Strikes Back
│   └── RestHandler.java    ← Return of the Request
│
├── jedi/                   ← The Jedi Order
│   └── JediService.java    ← Knows the rank of every Jedi
│
├── holocron/               ← Ancient knowledge archives
│   └── HolocronService.java← Guards access with the wisdom of the Masters
│
├── joda/                   ← The Orchestrator
│   ├── JodaSagaOrchestrator.java ← Runs the Saga of the Force
│   └── JodaController.java        ← REST endpoint for Force access
│
└── model/                  ← The codex of messages
    └── Messages.java
```

---

## 🚀 Launch Sequence

### Step 1: Clone this galactic repository
```bash
git clone https://github.com/andreykolchev/galaxy.git
```

### Step 2: Engage the hyperdrive (Dev Mode)
```bash
# Run from the root of the project
mvn quarkus:dev -pl app
```

### Step 3: Package and Run (Production Mode)
```bash
mvn clean package
java -jar app/target/quarkus-app/quarkus-run.jar
```

### Step 4: Send a POST request to the Force
```bash
curl -X POST http://localhost:8080/joda/access \
  -H "Content-Type: application/json" \
  -d '{"jediId":"obiwan", "holocronId":"sith_artifacts"}'
```

#### Expected Transmission
```json
{
  "sagaId": "4f9f-1138-42bb",
  "jediId": "obiwan",
  "holocronId": "sith_artifacts",
  "rank": "MASTER",
  "accessLevels": ["MASTER"],
  "granted": true
}
```

> 🧙‍♂️ “The Force is strong with this one.”

---

## 🧩 How the Force Flows

1. **JodaController** receives an access request.  
2. A **Saga begins** (JodaSagaOrchestrator).  
3. The **Jedi module** checks the Jedi’s rank.  
4. The **Holocron module** checks who may read it.  
5. **Joda** combines the results → decides access fate.  
6. A **ForceAccessDecisionEvent** returns balance (or denial).

All of this happens **asynchronously** using **Virtual Threads** and **EventChannels**,  
because even Jedi Masters shouldn’t block threads.

---

## 🌠 Sample Saga Log

```
[INFO] GalaxyMain — Server started on port: 8080
[INFO] JodaSagaOrchestrator — Saga: 1138 started.
[INFO] JediService — Force rank of Jedi [obiwan] -> MASTER
[INFO] HolocronService — Holocron [sith_artifacts] access levels -> [MASTER]
[INFO] JodaSagaOrchestrator — Saga: 1138 completed: Force access: true
```

> “Access granted, young Master. Read you may.”

---

## 🧘 Core Philosophy

- **No frameworks. No YAML. Just the Force.**  
- **DI with reflections** — but no dark side.  
- **Virtual Threads** — because blocking is for stormtroopers.  
- **Event-driven** — because synchronous calls are weak-minded.  
- **Modular Monolith** — because even galaxies need order.

---

## 💫 Design Inspirations

- Saga pattern → *for distributed serenity*  
- Event channels → *for async harmony*  
- Virtual threads → *for infinite concurrency*  
- Yoda wisdom → *for naming conventions that make sense only after enlightenment*

---

## 🧑‍💻 Developer Code of Conduct

> “Do. Or do not. There is no NullPointerException.”  
> — Master REST Yoda

---

## 🪄 Future Episodes

- **Episode VII** — The Framework Awakens (Again)  
- **Episode VIII** — The Last Stacktrace  
- **Episode IX** — Rise of the Modular Monolith  

---

## 🧩 License

This code is released under the **Jedi Public License (JPL)**.  
You may use, modify, or extend it —  
but you must **not fall to the dark side** (e.g., introduce blocking I/O).

---

⭐ **May the Force (and Virtual Threads) be with you.**
