# PawLink: A Unified Digital Platform for Animal Rescue Reporting, Adoption Opportunities, Care Information, and Welfare Promotion

PawLink is a standalone Java Swing desktop application that brings stray animal reporting, pet adoption, nearest-help search, lost and found matching, and community posts into one program. It was built for the Data Structures and Algorithms course (CIT10333P) to show how custom data structures and algorithms solve real problems in a working system.

**Course:** CIT10333P – Data Structures and Algorithms, Section K22, Group 12
**School:** College of Information Technology, University of Negros Occidental – Recoletos, Inc.
**Instructor:** Mr. Maxil S. Urocay, MSCS candidate
**Members:** Jenica T. Pama, Sherry G. Sales, Chris Justine P. Valencia
**Version:** 3.0 (Final Term, December 2026)

---

## Table of Contents

1. [Project Description](#project-description)
2. [Features](#features)
3. [Implemented Data Structures and Algorithms](#implemented-data-structures-and-algorithms)
4. [Repository Contents](#repository-contents)
5. [Classes and Modules](#classes-and-modules)
6. [Requirements and Dependencies](#requirements-and-dependencies)
7. [How to Run the System](#how-to-run-the-system)
8. [Demo Accounts](#demo-accounts)
9. [Running the Tests and Benchmark](#running-the-tests-and-benchmark)
10. [Configuration](#configuration)
11. [System Resources](#system-resources)
12. [Security and Privacy Notes](#security-and-privacy-notes)
13. [Limitations](#limitations)

---

## Project Description

Information about stray animals is often scattered. Rescue reports are posted in group chats, adoption posts are spread across many pages, and clinic or shelter contacts are hard to find in a hurry, so help can come too late. PawLink puts these tasks in one desktop program with two user roles:

- **Community User:** searches and adopts animals, reports strays, finds nearby help, posts lost and found reports, and joins the community feed.
- **Shelter Administrator:** does everything a Community User can, and also manages animal profiles, processes adoption requests, manages the area network, and adds service providers.

PawLink does not use built-in Java collections such as `ArrayList`, `HashMap`, `LinkedList`, `Stack`, or `PriorityQueue` for its main data. All main structures were written by the group.

## Features

| Feature | What it does | Main data structure or algorithm |
|---|---|---|
| Accounts and login | Register, log in, and log out with role-based access | Hash table, salted SHA-256 hashing |
| Animal profiles | Add, edit, delete, and view animals with photo, status, and details (administrator) | Dynamic array |
| Search and sort | Search by any word, exact ID, or name prefix; sort by ID, name, age, or area | Prefix tree, binary search, merge sort |
| Recently viewed pets | Go back to previously opened animals | Linked stack |
| Adoption requests | Request an available animal; requests are handled first come, first served | FIFO linked queue |
| Stray animal reporting | Submit, search, edit, and update the status of rescue reports | Hash table with separate chaining |
| Find Nearest Help | Find the closest veterinary clinic, shelter, or pet supply store for a report | Area graph with breadth-first search |
| Area network | View, add, link, and remove areas (administrator) | Adjacency-list graph |
| Lost and found | Post lost or found reports and list possible matches | Dynamic array with matching rules |
| Community feed | Write posts and comments, newest first | Doubly linked list |
| Notifications | Alerts for important actions, with read and unread status | Doubly linked list |

## Implemented Data Structures and Algorithms

All of these are written from scratch in `PawLink.java`, Section 1.

| Structure or algorithm | Class | Used for | Time complexity |
|---|---|---|---|
| Dynamic array | `DynamicArray` | Animals, search results, lost and found reports | Append O(1) amortized; access O(1) |
| Doubly linked list | `DoublyLinkedList` | Community posts, comments, notifications | Insert at front or back O(1) |
| Linked stack | `LinkedStack` | Recently viewed animals | Push and pop O(1) |
| FIFO linked queue | `LinkedQueue` | Adoption requests, BFS frontier | Enqueue and dequeue O(1) |
| Hash table (separate chaining, rehash at load factor 0.75) | `HashTable` | Rescue reports and accounts | Lookup O(1) average |
| Graph (adjacency list) with breadth-first search | `AreaGraph` | Area network and Find Nearest Help | BFS O(V + E) |
| Merge sort (stable) | `Sorting` | Sorting animals by name, age, area, or ID | O(n log n) |
| Insertion sort | `Sorting` | Benchmark comparison only | O(n²) |
| Binary search and lower bound | `Searching` | Finding animals by ID in a sorted list | O(log n) |
| Prefix tree (trie) | `PrefixTree` | Name search and name suggestions | O(length of prefix) to find the prefix |

## Repository Contents

```
PawLink/
├── PawLink.java   Complete source code: data structures, models, logic, GUI, tests, and benchmark
└── README.md      Project description and instructions (this file)
```

The whole system is in one Java file so it can be compiled and run with a standard Java installation and no build tool.

## Classes and Modules

`PawLink.java` (3,434 lines) is divided into five sections that act as modules:

| Section | Classes |
|---|---|
| 1. Custom data structures and algorithms | `DynamicArray`, `DoublyLinkedList`, `LinkedStack`, `LinkedQueue`, `HashTable`, `AreaGraph`, `Sorting`, `Searching`, `PrefixTree` |
| 2. Data models | `Role`, `Account`, `Animal`, `RescueReport`, `AdoptionRequest`, `ServiceProvider`, `LostFoundReport`, `Comment`, `Post`, `Notification`, `HelpResult` |
| 3. Validation and application logic | `Validator`, `Passwords`, `PawLinkService` |
| 4. Graphical user interface | `Ui`, `SwingUi`, `PawLink` (main window and `main` method) |
| 5. Automated tests and benchmark | `RecordingUi`, `PawLinkTests`, `PawLinkBenchmark` |

The GUI screens never change data directly. Every action goes through `PawLinkService`, which checks the user's role and validates the input first.

## Requirements and Dependencies

- **Java Development Kit (JDK) 17 or newer.** Tested with OpenJDK 21.
- **No external libraries.** PawLink uses only the standard Java library (Swing, AWT, and `java.security` for SHA-256).
- **A desktop environment** (Windows, macOS, or Linux with a display) to show the GUI.

To check your Java version:

```bash
java -version
javac -version
```

If Java is not installed, download a JDK such as Eclipse Temurin from https://adoptium.net/ or Oracle JDK from https://www.oracle.com/java/.

## How to Run the System

1. Clone or download this repository.

   ```bash
   git clone https://github.com/<your-username>/<repository-name>.git
   cd <repository-name>
   ```

2. Compile the source code.

   ```bash
   javac PawLink.java
   ```

3. Start the application.

   ```bash
   java PawLink
   ```

4. Log in with one of the demo accounts below, or press **Create an account** to register a new Community User.

You can also open `PawLink.java` in an IDE such as IntelliJ IDEA, NetBeans, Eclipse, or VS Code with the Java extension, and run the `main` method of the `PawLink` class.

### Using the program

- The bottom navigation bar opens **Home**, **Adopt**, **Report Stray**, and **Find Help**.
- The **Menu** button opens every other screen: Search Animals, Add Animal (admin), Recent Pets, Adoption Queue, Rescue Reports, Area Network, Service Providers, Lost & Found, Community, Notifications, and Log Out.
- The **Alerts** button shows the number of unread notifications.
- Every form checks the input and shows a message if something is missing or wrong.

## Demo Accounts

The program creates these sample accounts every time it starts. They exist only in memory, are fictional, and are not real credentials for any service.

| Role | Email | Password |
|---|---|---|
| Shelter Administrator | `admin@pawlink.local` | `admin123` |
| Community User | `user01@pawlink.local` | `user123` |

Sample data loaded at startup: eight sample areas (Alijis, Taculing, Villamonte, Mandalagan, Bata, Singcang-Airport, Tangub, Granada), the animals Max (A0001), Milo (A0002), and Bantay (A0003), rescue report R0001, and four fictional sample service providers.

## Running the Tests and Benchmark

PawLink includes 77 automated test cases at the Unit, Service, and GUI levels, and a performance benchmark.

| Command | What it does |
|---|---|
| `java PawLink --test` | Runs the 77 test cases and prints each result |
| `java PawLink --test results.tsv` | Runs the tests and saves the results to `results.tsv` |
| `java PawLink --bench` | Runs the benchmark at six input sizes (1,000 to 32,000) and prints the median of 15 trials |
| `java PawLink --bench bench.tsv` | Runs the benchmark and saves the results to `bench.tsv` |

The 24 GUI tests need a display. Without one, they are reported as **Not Executed**. In the final run on December 9, 2026, all 77 test cases passed.

## Configuration

No configuration file, database, environment variable, or internet connection is needed. All settings, such as the hash table load factor (0.75) and the sample data, are set in the source code. To change the sample data, edit the `loadSampleData()` method in `PawLinkService`.

## System Resources

- **Memory:** the default Java heap is enough. The benchmark at 32,000 items also runs with default settings.
- **Storage:** less than 1 MB for the source and compiled classes.
- **Display:** a window of about 430 × 800 pixels, similar to a phone screen.
- **Photos:** animal and report photos are optional. Only the file path of a chosen image is stored, so the image must stay in the same place on your computer.

## Security and Privacy Notes

- This repository contains **no real passwords, API keys, access tokens, or personal information**.
- Passwords are never stored as plain text. Each password is stored as a salted SHA-256 hash.
- The demo accounts above are fictional sample accounts that exist only while the program is running.
- The service providers in the program are fictional samples, not real businesses.
- Users can change only their own rescue reports and adoption requests. Administrator actions are checked in `PawLinkService`.

## Limitations

- Records are kept in memory only and are lost when the program closes.
- The program runs on one computer; it is not a web or mobile app and has no online features.
- Find Nearest Help counts links between neighboring areas, not road distance.
- Lost and found matches are suggestions only.
- No usability study with real users has been conducted for this version.

---

© 2026 PawLink Group 12, CIT10333P K22, University of Negros Occidental – Recoletos, Inc. Made for academic purposes.
