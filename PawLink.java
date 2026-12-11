/*
 * =====================================================================================
 *  PawLink: A Java Desktop Application for Stray Animal Reporting, Adoption Requests,
 *           Animal-Care Information, and Community Animal-Welfare Updates
 *  Version : 3.0 (Final version, December 2026)
 *  Course  : CIT10333P Data Structures and Algorithms
 *  Group   : Jenica T. Pama, Sherry G. Sales, Chris Justine P. Valencia
 * -------------------------------------------------------------------------------------
 *  HOW TO RUN (Java 17 or newer, no extra libraries):
 *      javac PawLink.java
 *      java PawLink                 -> opens the graphical user interface (GUI)
 *      java PawLink --test [file]   -> runs the automated test suite (optional CSV output)
 *      java PawLink --bench [file]  -> runs the performance benchmarks (optional CSV output)
 *
 *  Demo accounts (created every time the program starts):
 *      Shelter administrator : admin@pawlink.local / admin123
 *      Community user        : user01@pawlink.local / user123
 *
 *  IMPORTANT LIMITATION: all records are kept in memory only. Nothing is saved to a file
 *  or database, so every record is lost when the program is closed. PawLink is a
 *  standalone desktop program; it does not share data between different computers.
 * -------------------------------------------------------------------------------------
 *  FILE ORGANIZATION (one file, divided into clearly separated sections)
 *    SECTION 1  Custom data structures and algorithms written by the group
 *               DynamicArray, DoublyLinkedList, LinkedStack, LinkedQueue, HashTable,
 *               AreaGraph (adjacency list + breadth-first search), Sorting (merge sort,
 *               insertion sort), Searching (binary search), PrefixTree (trie)
 *    SECTION 2  Data models (Account, Animal, RescueReport, AdoptionRequest, ...)
 *    SECTION 3  Validation helpers and application logic (PawLinkService)
 *    SECTION 4  Graphical user interface (PawLink JFrame) – calls PawLinkService only
 *    SECTION 5  Automated tests (PawLinkTests) and benchmarks (PawLinkBenchmark)
 *
 *  No java.util collection classes (ArrayList, LinkedList, HashMap, Stack, Queue,
 *  PriorityQueue) are used for application data. Only the interfaces Iterator and
 *  Predicate from java.util are used so that the custom structures work with for-each
 *  loops and search conditions.
 * =====================================================================================
 */

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.function.Predicate;

// =====================================================================================
// SECTION 1: CUSTOM DATA STRUCTURES
// =====================================================================================

/**
 * Custom resizable (dynamic) array.
 * Stores items in a plain Object[] array. When the array is full, a new array with
 * double the capacity is created and all items are copied (resize).
 * Used for: animal profiles, service providers, lost-and-found reports,
 * processed adoption requests, and search results.
 */
class DynamicArray<T> implements Iterable<T> {
    static final int DEFAULT_CAPACITY = 4;
    private Object[] data;
    private int size;          // number of items actually stored
    private int resizeCount;   // how many times the array has grown

    DynamicArray() { this(DEFAULT_CAPACITY); }

    DynamicArray(int initialCapacity) {
        if (initialCapacity < 1) throw new IllegalArgumentException("Capacity must be at least 1.");
        data = new Object[initialCapacity];
    }

    int size() { return size; }
    int capacity() { return data.length; }
    int resizeCount() { return resizeCount; }

    /** Inserts an item at an index and shifts later items to the right. O(n). */
    void insertAt(int index, T item) {
        if (index < 0 || index > size) throw new IndexOutOfBoundsException("Index " + index + " is outside 0.." + size);
        if (size == data.length) resize(data.length * 2);
        for (int i = size; i > index; i--) data[i] = data[i - 1];
        data[index] = item;
        size++;
    }

    /** Copies the items into a new dynamic array (used before sorting search results). O(n). */
    DynamicArray<T> copy() {
        DynamicArray<T> c = new DynamicArray<>(Math.max(1, size));
        for (int i = 0; i < size; i++) { @SuppressWarnings("unchecked") T v = (T) data[i]; c.add(v); }
        return c;
    }
    boolean isEmpty() { return size == 0; }

    /** Adds an item at the end. Amortized O(1); O(n) when a resize happens. */
    void add(T item) {
        if (size == data.length) resize(data.length * 2);
        data[size++] = item;
    }

    /** Returns the item at an index. O(1). */
    @SuppressWarnings("unchecked")
    T get(int index) {
        checkIndex(index);
        return (T) data[index];
    }

    /** Replaces the item at an index. O(1). */
    void set(int index, T item) {
        checkIndex(index);
        data[index] = item;
    }

    /** Removes the item at an index and shifts later items to the left. O(n). */
    @SuppressWarnings("unchecked")
    T removeAt(int index) {
        checkIndex(index);
        T removed = (T) data[index];
        for (int i = index; i < size - 1; i++) data[i] = data[i + 1];
        data[--size] = null;
        return removed;
    }

    /** Linear search for the first item equal to the given item. O(n). */
    int indexOf(T item) {
        for (int i = 0; i < size; i++) {
            if (item == null ? data[i] == null : item.equals(data[i])) return i;
        }
        return -1;
    }

    /** Linear search for the first item that matches a condition. O(n). */
    @SuppressWarnings("unchecked")
    T find(Predicate<T> condition) {
        for (int i = 0; i < size; i++) if (condition.test((T) data[i])) return (T) data[i];
        return null;
    }

    /** Removes every item that matches a condition in one pass. O(n). Returns the count removed. */
    @SuppressWarnings("unchecked")
    int removeIf(Predicate<T> condition) {
        int write = 0;
        for (int read = 0; read < size; read++) {
            if (!condition.test((T) data[read])) data[write++] = data[read];
        }
        int removed = size - write;
        for (int i = write; i < size; i++) data[i] = null;
        size = write;
        return removed;
    }

    void clear() {
        for (int i = 0; i < size; i++) data[i] = null;
        size = 0;
    }

    private void resize(int newCapacity) {
        Object[] bigger = new Object[newCapacity];
        for (int i = 0; i < size; i++) bigger[i] = data[i];
        data = bigger;
        resizeCount++;
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= size)
            throw new IndexOutOfBoundsException("Index " + index + " is outside 0.." + (size - 1));
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            int next = 0;
            public boolean hasNext() { return next < size; }
            @SuppressWarnings("unchecked")
            public T next() {
                if (!hasNext()) throw new NoSuchElementException();
                return (T) data[next++];
            }
        };
    }
}

/**
 * Custom doubly linked list. Every node points to the previous and the next node,
 * so items can be added or removed at both ends in O(1) and the list can be read
 * forward (newest first) or backward (oldest first).
 * Used for: community posts (newest first), comments of a post (oldest first),
 * notifications (newest first), and the neighbor lists of the area graph.
 */
class DoublyLinkedList<T> implements Iterable<T> {
    private static class Node<T> {
        T value;
        Node<T> prev, next;
        Node(T value) { this.value = value; }
    }

    private Node<T> head, tail;
    private int size;

    int size() { return size; }
    boolean isEmpty() { return size == 0; }

    /** Inserts at the front. O(1). */
    void addFirst(T value) {
        Node<T> node = new Node<>(value);
        if (head == null) { head = tail = node; }
        else { node.next = head; head.prev = node; head = node; }
        size++;
    }

    /** Inserts at the back. O(1). */
    void addLast(T value) {
        Node<T> node = new Node<>(value);
        if (tail == null) { head = tail = node; }
        else { tail.next = node; node.prev = tail; tail = node; }
        size++;
    }

    T getFirst() { if (head == null) throw new NoSuchElementException("List is empty."); return head.value; }
    T getLast() { if (tail == null) throw new NoSuchElementException("List is empty."); return tail.value; }

    T removeFirst() {
        if (head == null) throw new NoSuchElementException("List is empty.");
        T value = head.value;
        unlink(head);
        return value;
    }

    /** Returns the item at a position by walking from the nearer end. O(n). */
    T get(int index) {
        if (index < 0 || index >= size) throw new IndexOutOfBoundsException("Index " + index);
        Node<T> current;
        if (index < size / 2) { current = head; for (int i = 0; i < index; i++) current = current.next; }
        else { current = tail; for (int i = size - 1; i > index; i--) current = current.prev; }
        return current.value;
    }

    /** Removes the first node whose value equals the given value. O(n) search, O(1) unlink. */
    boolean remove(T value) {
        for (Node<T> n = head; n != null; n = n.next) {
            if (value == null ? n.value == null : value.equals(n.value)) { unlink(n); return true; }
        }
        return false;
    }

    int removeIf(Predicate<T> condition) {
        int removed = 0;
        Node<T> n = head;
        while (n != null) {
            Node<T> next = n.next;
            if (condition.test(n.value)) { unlink(n); removed++; }
            n = next;
        }
        return removed;
    }

    boolean contains(T value) {
        for (Node<T> n = head; n != null; n = n.next)
            if (value == null ? n.value == null : value.equals(n.value)) return true;
        return false;
    }

    void clear() { head = tail = null; size = 0; }

    private void unlink(Node<T> n) {
        if (n.prev == null) head = n.next; else n.prev.next = n.next;
        if (n.next == null) tail = n.prev; else n.next.prev = n.prev;
        n.prev = n.next = null;
        size--;
    }

    /** Forward traversal: head to tail. */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            Node<T> current = head;
            public boolean hasNext() { return current != null; }
            public T next() {
                if (current == null) throw new NoSuchElementException();
                T v = current.value; current = current.next; return v;
            }
        };
    }

    /** Backward traversal: tail to head. */
    Iterable<T> backward() {
        return () -> new Iterator<T>() {
            Node<T> current = tail;
            public boolean hasNext() { return current != null; }
            public T next() {
                if (current == null) throw new NoSuchElementException();
                T v = current.value; current = current.prev; return v;
            }
        };
    }
}

/**
 * Custom stack (last in, first out) built from linked nodes.
 * Used for: the "recently viewed animals" history. Opening a new animal pushes the
 * previous one; "Previous Viewed" pops the most recent one.
 */
class LinkedStack<T> implements Iterable<T> {
    private static class Node<T> {
        T value; Node<T> next;
        Node(T value, Node<T> next) { this.value = value; this.next = next; }
    }

    private Node<T> top;
    private int size;

    void push(T value) { top = new Node<>(value, top); size++; }           // O(1)

    T pop() {                                                                // O(1)
        if (top == null) throw new IllegalStateException("Stack is empty.");
        T value = top.value; top = top.next; size--; return value;
    }

    T peek() {                                                               // O(1)
        if (top == null) throw new IllegalStateException("Stack is empty.");
        return top.value;
    }

    boolean isEmpty() { return top == null; }
    int size() { return size; }
    void clear() { top = null; size = 0; }

    /** Removes every matching item (for example, a deleted animal). O(n). */
    int removeIf(Predicate<T> condition) {
        int removed = 0;
        while (top != null && condition.test(top.value)) { top = top.next; size--; removed++; }
        for (Node<T> n = top; n != null && n.next != null; ) {
            if (condition.test(n.next.value)) { n.next = n.next.next; size--; removed++; }
            else n = n.next;
        }
        return removed;
    }

    /** Traversal from top (newest) to bottom (oldest). */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            Node<T> current = top;
            public boolean hasNext() { return current != null; }
            public T next() {
                if (current == null) throw new NoSuchElementException();
                T v = current.value; current = current.next; return v;
            }
        };
    }
}

/**
 * Custom first-in, first-out (FIFO) queue built from linked nodes with front and rear
 * references. This is the ONLY queue type used in PawLink (the earlier priority queue
 * was removed). Used for: adoption requests (served in the order they were submitted)
 * and as the working queue of breadth-first search in AreaGraph.
 */
class LinkedQueue<T> implements Iterable<T> {
    private static class Node<T> {
        T value; Node<T> next;
        Node(T value) { this.value = value; }
    }

    private Node<T> front, rear;
    private int size;

    /** Adds to the rear. O(1). */
    void enqueue(T value) {
        Node<T> node = new Node<>(value);
        if (rear == null) front = rear = node;
        else { rear.next = node; rear = node; }
        size++;
    }

    /** Removes from the front. O(1). Throws an exception when the queue is empty. */
    T dequeue() {
        if (front == null) throw new IllegalStateException("Queue is empty.");
        T value = front.value;
        front = front.next;
        if (front == null) rear = null;
        size--;
        return value;
    }

    /** Returns the front item without removing it, or null when the queue is empty. O(1). */
    T peek() { return front == null ? null : front.value; }

    boolean isEmpty() { return size == 0; }
    int size() { return size; }

    /** Removes matching items while keeping the order of the others. O(n). */
    int removeIf(Predicate<T> condition) {
        int removed = 0;
        while (front != null && condition.test(front.value)) { front = front.next; size--; removed++; }
        if (front == null) { rear = null; return removed; }
        Node<T> n = front;
        while (n.next != null) {
            if (condition.test(n.next.value)) { n.next = n.next.next; size--; removed++; }
            else n = n.next;
        }
        rear = n;
        return removed;
    }

    /** Traversal from front to rear. */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            Node<T> current = front;
            public boolean hasNext() { return current != null; }
            public T next() {
                if (current == null) throw new NoSuchElementException();
                T v = current.value; current = current.next; return v;
            }
        };
    }
}

/**
 * Custom hash table with String keys and separate chaining.
 *  - Hash function: polynomial rolling hash of the key characters (h = 31*h + c),
 *    then Math.floorMod(h, capacity) so the bucket index is never negative.
 *  - Collisions: entries with the same bucket index are linked together in a chain.
 *  - Load factor = size / capacity. Before an insertion that would make the load
 *    factor greater than 0.75, the table doubles its capacity and re-inserts every
 *    entry (rehashing).
 * Used for: rescue reports (key = report ID such as "R0001"), user accounts
 * (key = e-mail in lower case), and the neighbor lists, visited marks, and parent
 * links of the area graph.
 */
class HashTable<V> {
    static final int INITIAL_CAPACITY = 10;
    static final double MAX_LOAD_FACTOR = 0.75;

    private static class Entry<V> {
        final String key; V value; Entry<V> next;
        Entry(String key, V value, Entry<V> next) { this.key = key; this.value = value; this.next = next; }
    }

    private Entry<V>[] buckets;
    private int size;
    private int rehashCount;

    HashTable() { this(INITIAL_CAPACITY); }

    @SuppressWarnings("unchecked")
    HashTable(int initialCapacity) {
        if (initialCapacity < 1) throw new IllegalArgumentException("Capacity must be at least 1.");
        buckets = (Entry<V>[]) new Entry[initialCapacity];
    }

    /** Polynomial string hash computed by the group (does not call String.hashCode()). */
    static int polynomialHash(String key) {
        int h = 0;
        for (int i = 0; i < key.length(); i++) h = 31 * h + key.charAt(i);
        return h;
    }

    /** Bucket index for a key with the current capacity. */
    int indexFor(String key) { return Math.floorMod(polynomialHash(key), buckets.length); }

    int size() { return size; }
    int capacity() { return buckets.length; }
    int rehashCount() { return rehashCount; }
    boolean isEmpty() { return size == 0; }
    double loadFactor() { return (double) size / buckets.length; }

    /** Inserts a new key. Returns false (and changes nothing) when the key already exists. */
    boolean put(String key, V value) {
        if (key == null || key.trim().isEmpty()) throw new IllegalArgumentException("Key is required.");
        if (containsKey(key)) return false;
        if ((double) (size + 1) / buckets.length > MAX_LOAD_FACTOR) rehash();
        int index = indexFor(key);
        buckets[index] = new Entry<>(key, value, buckets[index]);   // insert at the head of the chain
        size++;
        return true;
    }

    /** Replaces the value of an existing key. Returns false when the key is missing. */
    boolean update(String key, V value) {
        Entry<V> e = findEntry(key);
        if (e == null) return false;
        e.value = value;
        return true;
    }

    V get(String key) {
        Entry<V> e = findEntry(key);
        return e == null ? null : e.value;
    }

    boolean containsKey(String key) { return findEntry(key) != null; }

    /** Removes a key from its chain (first, middle, or last node). Returns the old value or null. */
    V remove(String key) {
        if (key == null) return null;
        int index = indexFor(key);
        Entry<V> previous = null;
        for (Entry<V> e = buckets[index]; e != null; previous = e, e = e.next) {
            if (e.key.equals(key)) {
                if (previous == null) buckets[index] = e.next; else previous.next = e.next;
                size--;
                return e.value;
            }
        }
        return null;
    }

    /** Length of the chain stored in one bucket. */
    int chainLength(int bucket) {
        int count = 0;
        for (Entry<V> e = buckets[bucket]; e != null; e = e.next) count++;
        return count;
    }

    /** Number of buckets that hold more than one key (buckets with collisions). */
    int collidedBuckets() {
        int count = 0;
        for (int i = 0; i < buckets.length; i++) if (chainLength(i) > 1) count++;
        return count;
    }

    int longestChain() {
        int max = 0;
        for (int i = 0; i < buckets.length; i++) max = Math.max(max, chainLength(i));
        return max;
    }

    DynamicArray<String> keys() {
        DynamicArray<String> result = new DynamicArray<>();
        for (Entry<V> head : buckets) for (Entry<V> e = head; e != null; e = e.next) result.add(e.key);
        return result;
    }

    DynamicArray<V> values() {
        DynamicArray<V> result = new DynamicArray<>();
        for (Entry<V> head : buckets) for (Entry<V> e = head; e != null; e = e.next) result.add(e.value);
        return result;
    }

    /** Text view of every non-empty bucket, shown in the GUI to visualize chaining. */
    String bucketView() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < buckets.length; i++) {
            if (buckets[i] == null) continue;
            sb.append('[').append(i).append("] ");
            for (Entry<V> e = buckets[i]; e != null; e = e.next) {
                sb.append(e.key);
                if (e.next != null) sb.append(" -> ");
            }
            sb.append('\n');
        }
        return sb.length() == 0 ? "(all buckets are empty)" : sb.toString();
    }

    private Entry<V> findEntry(String key) {
        if (key == null) return null;
        for (Entry<V> e = buckets[indexFor(key)]; e != null; e = e.next) if (e.key.equals(key)) return e;
        return null;
    }

    /** Doubles the capacity and moves every existing entry to its new bucket. O(n). */
    @SuppressWarnings("unchecked")
    private void rehash() {
        Entry<V>[] old = buckets;
        buckets = (Entry<V>[]) new Entry[old.length * 2];
        for (Entry<V> head : old) {
            Entry<V> e = head;
            while (e != null) {
                Entry<V> next = e.next;
                int index = indexFor(e.key);
                e.next = buckets[index];
                buckets[index] = e;
                e = next;
            }
        }
        rehashCount++;          // size does not change during rehashing
    }
}

/**
 * Undirected, unweighted graph of barangays/areas stored as an adjacency list.
 *  - Vertex  = an area name (for example "Alijis"). Every animal, rescue report,
 *              service provider, and lost-and-found report is tagged with one area.
 *  - Edge    = "these two areas are neighbors" (entered by the administrator).
 *              An edge is NOT a road, a distance, or a travel time.
 *  - Storage = HashTable<DoublyLinkedList<String>> (area key -> neighbor list) plus a
 *              DynamicArray of area names that keeps insertion order so that every
 *              traversal prints in the same order each time.
 *  - Breadth-first search (BFS) is used for traversal and for the path with the
 *    fewest area links ("hops") between two areas.
 */
class AreaGraph {
    private final HashTable<DoublyLinkedList<String>> adjacency = new HashTable<>();
    private final HashTable<String> displayNames = new HashTable<>();  // lower-case key -> name as typed
    private final DynamicArray<String> areaOrder = new DynamicArray<>();
    private int linkCount;

    static String key(String name) { return name == null ? "" : name.trim().toLowerCase(); }

    int areaCount() { return areaOrder.size(); }
    int linkCount() { return linkCount; }
    boolean hasArea(String name) { return adjacency.containsKey(key(name)); }

    /** Returns the stored spelling of an area, or null when the area does not exist. */
    String canonical(String name) { return displayNames.get(key(name)); }

    DynamicArray<String> areas() {
        DynamicArray<String> copy = new DynamicArray<>();
        for (String a : areaOrder) copy.add(a);
        return copy;
    }

    void addArea(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) throw new IllegalArgumentException("Area name is required.");
        if (clean.length() > 40) throw new IllegalArgumentException("Area name must be 40 characters or fewer.");
        if (hasArea(clean)) throw new IllegalArgumentException("Area \"" + clean + "\" already exists.");
        adjacency.put(key(clean), new DoublyLinkedList<>());
        displayNames.put(key(clean), clean);
        areaOrder.add(clean);
    }

    /** Removes an area and every link that touches it, so no neighbor list keeps an old name. */
    void removeArea(String name) {
        String area = requireArea(name);
        for (String neighbor : neighbors(area)) {
            adjacency.get(key(neighbor)).remove(area);
            linkCount--;
        }
        adjacency.remove(key(area));
        displayNames.remove(key(area));
        areaOrder.removeIf(a -> a.equals(area));
    }

    void addLink(String first, String second) {
        String a = requireArea(first), b = requireArea(second);
        if (a.equals(b)) throw new IllegalArgumentException("An area cannot be linked to itself.");
        if (adjacency.get(key(a)).contains(b)) throw new IllegalArgumentException(a + " and " + b + " are already linked.");
        adjacency.get(key(a)).addLast(b);     // undirected: store the link in both lists
        adjacency.get(key(b)).addLast(a);
        linkCount++;
    }

    void removeLink(String first, String second) {
        String a = requireArea(first), b = requireArea(second);
        if (!adjacency.get(key(a)).remove(b)) throw new IllegalArgumentException(a + " and " + b + " are not linked.");
        adjacency.get(key(b)).remove(a);
        linkCount--;
    }

    boolean isLinked(String first, String second) {
        if (!hasArea(first) || !hasArea(second)) return false;
        return adjacency.get(key(first)).contains(canonical(second));
    }

    DynamicArray<String> neighbors(String name) {
        String area = requireArea(name);
        DynamicArray<String> result = new DynamicArray<>();
        for (String n : adjacency.get(key(area))) result.add(n);
        return result;
    }

    /** Breadth-first traversal order starting from one area. O(V + E). */
    DynamicArray<String> bfsOrder(String startName) {
        String start = requireArea(startName);
        DynamicArray<String> order = new DynamicArray<>();
        HashTable<Boolean> visited = new HashTable<>();
        LinkedQueue<String> queue = new LinkedQueue<>();
        visited.put(key(start), Boolean.TRUE);
        queue.enqueue(start);
        while (!queue.isEmpty()) {
            String current = queue.dequeue();
            order.add(current);
            for (String next : adjacency.get(key(current))) {
                if (!visited.containsKey(key(next))) {
                    visited.put(key(next), Boolean.TRUE);
                    queue.enqueue(next);
                }
            }
        }
        return order;
    }

    /** Path with the fewest links between two areas, or null when no path exists. O(V + E). */
    DynamicArray<String> shortestPath(String startName, String targetName) {
        String target = requireArea(targetName);
        return pathToNearest(startName, area -> area.equals(target), null);
    }

    /**
     * BFS that stops at the first area (closest in number of links) that satisfies the goal.
     * The start area itself is checked first (0 links). The order in which areas were
     * visited is copied into visitedOut when it is not null. Returns null when no area
     * reachable from the start satisfies the goal.
     */
    DynamicArray<String> pathToNearest(String startName, Predicate<String> goal, DynamicArray<String> visitedOut) {
        String start = requireArea(startName);
        HashTable<String> parent = new HashTable<>();     // area key -> previous area on the path
        LinkedQueue<String> queue = new LinkedQueue<>();
        parent.put(key(start), "");
        queue.enqueue(start);
        while (!queue.isEmpty()) {
            String current = queue.dequeue();
            if (visitedOut != null) visitedOut.add(current);
            if (goal.test(current)) return buildPath(parent, current);
            for (String next : adjacency.get(key(current))) {
                if (!parent.containsKey(key(next))) {
                    parent.put(key(next), current);
                    queue.enqueue(next);
                }
            }
        }
        return null;
    }

    private DynamicArray<String> buildPath(HashTable<String> parent, String end) {
        LinkedStack<String> reversed = new LinkedStack<>();
        for (String step = end; !step.isEmpty(); step = parent.get(key(step))) reversed.push(step);
        DynamicArray<String> path = new DynamicArray<>();
        while (!reversed.isEmpty()) path.add(reversed.pop());
        return path;
    }

    private String requireArea(String name) {
        String found = canonical(name);
        if (found == null) throw new IllegalArgumentException("Area \"" + (name == null ? "" : name.trim()) + "\" does not exist.");
        return found;
    }

    /** Text listing of every area and its neighbors (adjacency list view). */
    String adjacencyView() {
        if (areaOrder.isEmpty()) return "(no areas yet)";
        StringBuilder sb = new StringBuilder();
        for (String area : areaOrder) {
            sb.append(area).append(" -> ");
            DoublyLinkedList<String> list = adjacency.get(key(area));
            if (list.isEmpty()) sb.append("(no links)");
            int i = 0;
            for (String n : list) { if (i++ > 0) sb.append(", "); sb.append(n); }
            sb.append('\n');
        }
        return sb.toString();
    }
}

/**
 * Sorting algorithms written by the group.
 *  - mergeSort: divide-and-conquer, stable, O(n log n) time in every case, O(n) extra space.
 *    Used to sort animal search results (by ID, name, age, or area) and rescue reports.
 *  - insertionSort: stable, O(n^2) worst case; kept only as the baseline in the benchmark.
 * The comparison counter lets the tests and benchmark report how much work was done.
 */
final class Sorting {
    private Sorting() { }
    static long comparisons;

    static <T> void mergeSort(DynamicArray<T> list, Comparator<T> order) {
        comparisons = 0;
        int n = list.size();
        if (n < 2) return;
        Object[] items = new Object[n], buffer = new Object[n];
        for (int i = 0; i < n; i++) items[i] = list.get(i);
        sortRange(items, buffer, 0, n - 1, order);
        for (int i = 0; i < n; i++) { @SuppressWarnings("unchecked") T v = (T) items[i]; list.set(i, v); }
    }

    /** Divide: split the range in half; conquer: sort each half; combine: merge the two sorted halves. */
    private static <T> void sortRange(Object[] a, Object[] buffer, int low, int high, Comparator<T> order) {
        if (low >= high) return;                       // base case: zero or one item is already sorted
        int mid = low + (high - low) / 2;
        sortRange(a, buffer, low, mid, order);
        sortRange(a, buffer, mid + 1, high, order);
        merge(a, buffer, low, mid, high, order);
    }

    @SuppressWarnings("unchecked")
    private static <T> void merge(Object[] a, Object[] buffer, int low, int mid, int high, Comparator<T> order) {
        for (int i = low; i <= high; i++) buffer[i] = a[i];
        int left = low, right = mid + 1, out = low;
        while (left <= mid && right <= high) {
            comparisons++;
            // "<= 0" takes the left item first when keys are equal, which keeps the sort stable
            if (order.compare((T) buffer[left], (T) buffer[right]) <= 0) a[out++] = buffer[left++];
            else a[out++] = buffer[right++];
        }
        while (left <= mid) a[out++] = buffer[left++];
        while (right <= high) a[out++] = buffer[right++];
    }

    static <T> void insertionSort(DynamicArray<T> list, Comparator<T> order) {
        comparisons = 0;
        for (int i = 1; i < list.size(); i++) {
            T current = list.get(i);
            int j = i - 1;
            while (j >= 0) {
                comparisons++;
                if (order.compare(list.get(j), current) <= 0) break;
                list.set(j + 1, list.get(j));
                j--;
            }
            list.set(j + 1, current);
        }
    }
}

/**
 * Binary search written by the group. Requires the list to be sorted by the same key.
 * Returns the index of the matching item, or -1 when the key is not present. O(log n) time, O(1) space.
 */
final class Searching {
    private Searching() { }
    static int steps;

    interface KeyCompare<T> { int compare(T item, String key); }

    static <T> int binarySearch(DynamicArray<T> sorted, String key, KeyCompare<T> cmp) {
        steps = 0;
        int low = 0, high = sorted.size() - 1;
        while (low <= high) {
            steps++;
            int mid = low + (high - low) / 2;          // avoids integer overflow of (low + high)
            int c = cmp.compare(sorted.get(mid), key);
            if (c == 0) return mid;
            if (c < 0) low = mid + 1; else high = mid - 1;
        }
        return -1;
    }

    /** Position where the key should be inserted to keep the list sorted (first index whose key >= key). */
    static <T> int lowerBound(DynamicArray<T> sorted, String key, KeyCompare<T> cmp) {
        int low = 0, high = sorted.size();
        while (low < high) {
            int mid = low + (high - low) / 2;
            if (cmp.compare(sorted.get(mid), key) < 0) low = mid + 1; else high = mid;
        }
        return low;
    }
}

/**
 * Prefix tree (trie) for animal names. This is the advanced structure of the Final version.
 * Character rule: letters are changed to lower case and accents are removed (for example
 * "Ñora" becomes "nora"); letters a-z, digits 0-9, the space, and the hyphen are kept; every other
 * character is ignored. Each node therefore has at most 38 children, stored in a plain array.
 * The node at the end of a name keeps the IDs of every animal with that name, because two
 * animals may share a name.
 */
class PrefixTree {
    static final int ALPHABET = 38;   // 26 letters + 10 digits + space + hyphen

    private static class Node {
        final Node[] children = new Node[ALPHABET];
        final DynamicArray<String> ids = new DynamicArray<>(1);   // IDs of animals whose name ends here
        int childCount;
    }

    private final Node root = new Node();
    private int wordCount;            // number of (name, id) pairs stored
    private int nodeCount = 1;

    int size() { return wordCount; }
    int nodeCount() { return nodeCount; }

    /** Applies the character rule. Returns "" when nothing usable is left. */
    static String clean(String text) {
        if (text == null) return "";
        String plain = Normalizer.normalize(text.trim().toLowerCase(), Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < plain.length(); i++) if (index(plain.charAt(i)) >= 0) sb.append(plain.charAt(i));
        return sb.toString().replaceAll(" +", " ").trim();
    }

    private static int index(char c) {
        if (c >= 'a' && c <= 'z') return c - 'a';
        if (c >= '0' && c <= '9') return 26 + (c - '0');
        if (c == ' ') return 36;
        if (c == '-') return 37;
        return -1;
    }

    private static char charAt(int index) {
        if (index < 26) return (char) ('a' + index);
        if (index < 36) return (char) ('0' + index - 26);
        return index == 36 ? ' ' : '-';
    }

    /** Inserts a name for one animal ID. O(L) for a name of L characters. */
    void insert(String name, String id) {
        String word = clean(name);
        if (word.isEmpty()) throw new IllegalArgumentException("Name must contain at least one letter or number.");
        Node node = root;
        for (int i = 0; i < word.length(); i++) {
            int k = index(word.charAt(i));
            if (node.children[k] == null) { node.children[k] = new Node(); node.childCount++; nodeCount++; }
            node = node.children[k];
        }
        if (node.ids.indexOf(id) < 0) { node.ids.add(id); wordCount++; }
    }

    /** Removes one (name, id) pair and deletes nodes that are no longer used. O(L). */
    boolean remove(String name, String id) {
        String word = clean(name);
        if (word.isEmpty()) return false;
        Node[] path = new Node[word.length() + 1];
        path[0] = root;
        for (int i = 0; i < word.length(); i++) {
            path[i + 1] = path[i].children[index(word.charAt(i))];
            if (path[i + 1] == null) return false;
        }
        Node end = path[word.length()];
        int at = end.ids.indexOf(id);
        if (at < 0) return false;
        end.ids.removeAt(at);
        wordCount--;
        for (int i = word.length(); i > 0; i--) {                // prune empty branches from the bottom up
            Node n = path[i];
            if (!n.ids.isEmpty() || n.childCount > 0) break;
            path[i - 1].children[index(word.charAt(i - 1))] = null;
            path[i - 1].childCount--;
            nodeCount--;
        }
        return true;
    }

    /** True when the exact name is stored. O(L). */
    boolean containsWord(String name) {
        Node n = find(clean(name));
        return n != null && !n.ids.isEmpty();
    }

    private Node find(String word) {
        Node node = root;
        for (int i = 0; i < word.length() && node != null; i++) node = node.children[index(word.charAt(i))];
        return node;
    }

    /** IDs of every name that starts with the prefix, in alphabetical order of the names. O(L + size of the subtree). */
    DynamicArray<String> idsWithPrefix(String prefix) {
        String p = clean(prefix);
        if (p.isEmpty()) throw new IllegalArgumentException("Enter at least one letter or number for a prefix search.");
        DynamicArray<String> out = new DynamicArray<>();
        Node start = find(p);
        if (start != null) collectIds(start, out);
        return out;
    }

    private void collectIds(Node node, DynamicArray<String> out) {
        for (String id : node.ids) out.add(id);
        for (int k = 0; k < ALPHABET; k++) if (node.children[k] != null) collectIds(node.children[k], out);
    }

    /** Up to "limit" distinct stored names that start with the prefix (autocomplete). */
    DynamicArray<String> suggestions(String prefix, int limit) {
        DynamicArray<String> out = new DynamicArray<>();
        String p = clean(prefix);
        if (p.isEmpty() || limit < 1) return out;
        Node start = find(p);
        if (start != null) collectWords(start, new StringBuilder(p), out, limit);
        return out;
    }

    private void collectWords(Node node, StringBuilder word, DynamicArray<String> out, int limit) {
        if (out.size() >= limit) return;
        if (!node.ids.isEmpty()) out.add(word.toString());
        for (int k = 0; k < ALPHABET && out.size() < limit; k++) {
            if (node.children[k] == null) continue;
            word.append(charAt(k));
            collectWords(node.children[k], word, out, limit);
            word.setLength(word.length() - 1);
        }
    }
}

// =====================================================================================
// SECTION 2: DATA MODELS
// =====================================================================================

enum Role { ADMIN, COMMUNITY_USER;
    String label() { return this == ADMIN ? "Shelter Administrator" : "Community User"; } }

class Account {
    final String email, fullName, salt, passwordHash;
    final Role role;
    Account(String email, String fullName, String salt, String passwordHash, Role role) {
        this.email = email; this.fullName = fullName; this.salt = salt; this.passwordHash = passwordHash; this.role = role;
    }
    boolean isAdmin() { return role == Role.ADMIN; }
    @Override public String toString() { return fullName + " <" + email + "> (" + role.label() + ")"; }
}

class Animal {
    final String id;
    String name, species, breed, area, description, status, photoPath;
    int age;
    final String postedBy;
    Animal(String id, String name, String species, int age, String breed, String area,
           String description, String status, String photoPath, String postedBy) {
        this.id = id; this.name = name; this.species = species; this.age = age; this.breed = breed; this.area = area;
        this.description = description; this.status = status; this.photoPath = photoPath; this.postedBy = postedBy;
    }
    @Override public String toString() { return id + " | " + name + " | " + species + " | age " + age + " | " + area + " | " + status; }
}

class RescueReport {
    final String id, reportedBy;
    final LocalDateTime createdAt;
    String description, species, condition, area, imagePath, status;
    RescueReport(String id, String description, String species, String condition, String area,
                 String imagePath, String reportedBy) {
        this.id = id; this.description = description; this.species = species; this.condition = condition;
        this.area = area; this.imagePath = imagePath; this.reportedBy = reportedBy;
        this.status = "Reported"; this.createdAt = LocalDateTime.now();
    }
    @Override public String toString() { return id + " | " + description + " | " + species + " | " + condition + " | " + area + " | " + status; }
}

class AdoptionRequest {
    final String id, animalId, requesterEmail, requesterName, contact;
    final long submissionNumber;
    String status = "Pending";      // Pending, Approved, Declined, Cancelled, Closed
    String note = "";
    AdoptionRequest(String id, String animalId, String requesterEmail, String requesterName, String contact, long submissionNumber) {
        this.id = id; this.animalId = animalId; this.requesterEmail = requesterEmail;
        this.requesterName = requesterName; this.contact = contact; this.submissionNumber = submissionNumber;
    }
    @Override public String toString() { return id + " | animal " + animalId + " | " + requesterName + " | #" + submissionNumber + " | " + status; }
}

class ServiceProvider {
    final String id, name, type, area, contact;
    ServiceProvider(String id, String name, String type, String area, String contact) {
        this.id = id; this.name = name; this.type = type; this.area = area; this.contact = contact;
    }
    @Override public String toString() { return id + " | " + name + " | " + type + " | " + area + " | " + contact; }
}

class LostFoundReport {
    final String id, kind, species, color, area, size, features, reportedBy;
    LostFoundReport(String id, String kind, String species, String color, String area, String size, String features, String reportedBy) {
        this.id = id; this.kind = kind; this.species = species; this.color = color; this.area = area;
        this.size = size; this.features = features; this.reportedBy = reportedBy;
    }
    @Override public String toString() { return id + " | " + kind + " | " + species + " | " + color + " | " + area + " | " + size + " | " + features; }
}

class Comment {
    final String author, text; final LocalDateTime time = LocalDateTime.now();
    Comment(String author, String text) { this.author = author; this.text = text; }
    @Override public String toString() { return text + " (" + author + ")"; }
}

class Post {
    final String id, author, text;
    final DoublyLinkedList<Comment> comments = new DoublyLinkedList<>();
    Post(String id, String author, String text) { this.id = id; this.author = author; this.text = text; }
    @Override public String toString() { return id + " | " + author + ": " + text + " (" + comments.size() + " comments)"; }
}

class Notification {
    final String message, type; final LocalDateTime time = LocalDateTime.now(); boolean read;
    Notification(String message, String type) { this.message = message; this.type = type; }
    @Override public String toString() {
        return (read ? "[Read] " : "[NEW] ") + time.format(DateTimeFormatter.ofPattern("MM-dd HH:mm")) + " | " + type + " | " + message;
    }
}

/** Result of the "Find Nearest Help" graph search. */
class HelpResult {
    final DynamicArray<String> path, visitedOrder;
    final DynamicArray<ServiceProvider> providers;
    HelpResult(DynamicArray<String> path, DynamicArray<String> visitedOrder, DynamicArray<ServiceProvider> providers) {
        this.path = path; this.visitedOrder = visitedOrder; this.providers = providers;
    }
    boolean found() { return path != null; }
    int hops() { return path == null ? -1 : path.size() - 1; }
}

// =====================================================================================
// SECTION 3: VALIDATION AND APPLICATION LOGIC
// =====================================================================================

final class Validator {
    private Validator() { }
    static final String[] SPECIES = {"Dog", "Cat", "Other"};
    static final String[] ANIMAL_STATUS = {"Available", "Not Available", "Adopted"};
    static final String[] REPORT_STATUS = {"Reported", "Being Helped", "Resolved"};
    static final String[] PROVIDER_TYPES = {"Veterinary Clinic", "Animal Shelter", "Pet Supply Store"};
    static final String[] SIZES = {"Small", "Medium", "Large"};
    static final int MIN_AGE = 0, MAX_AGE = 30;

    static String required(String text, String field, int maxLength) {
        String s = text == null ? "" : text.trim();
        if (s.isEmpty()) throw new IllegalArgumentException(field + " is required.");
        if (s.length() > maxLength) throw new IllegalArgumentException(field + " must be " + maxLength + " characters or fewer.");
        return s;
    }

    static String optional(String text, int maxLength, String field) {
        String s = text == null ? "" : text.trim();
        if (s.length() > maxLength) throw new IllegalArgumentException(field + " must be " + maxLength + " characters or fewer.");
        return s;
    }

    static String email(String text) {
        String s = required(text, "Email", 60).toLowerCase();
        if (!s.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new IllegalArgumentException("Enter a valid email address.");
        return s;
    }

    static int age(String text) {
        try {
            int n = Integer.parseInt(required(text, "Age", 3));
            if (n < MIN_AGE || n > MAX_AGE) throw new NumberFormatException();
            return n;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Age must be a whole number from " + MIN_AGE + " to " + MAX_AGE + ".");
        }
    }

    static String oneOf(String value, String[] allowed, String field) {
        if (value != null) for (String a : allowed) if (a.equals(value)) return a;
        throw new IllegalArgumentException(field + " must be one of the listed choices.");
    }

    static String photoPath(String text) {
        String path = optional(text, 260, "Photo path");
        if (!path.isEmpty() && !new File(path).isFile()) throw new IllegalArgumentException("The selected photo file does not exist.");
        return path;
    }
}

final class Passwords {
    private Passwords() { }
    private static final SecureRandom RANDOM = new SecureRandom();

    static String newSalt() {
        byte[] b = new byte[16];
        RANDOM.nextBytes(b);
        return toHex(b);
    }

    /** SHA-256 of salt + password. Only the hash and salt are stored, never the password itself. */
    static String hash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return toHex(md.digest((salt + password).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Password hashing is not available.", ex);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}

/**
 * Application logic. The GUI calls only these methods. Every method validates its input
 * and throws IllegalArgumentException with a clear message when something is wrong.
 */
class PawLinkService {
    final HashTable<Account> accounts = new HashTable<>();
    final DynamicArray<Animal> animals = new DynamicArray<>();      // always kept in ascending ID order
    final PrefixTree animalNames = new PrefixTree();                 // name index for prefix search
    final HashTable<RescueReport> reports = new HashTable<>();
    final LinkedQueue<AdoptionRequest> adoptionQueue = new LinkedQueue<>();
    final DynamicArray<AdoptionRequest> processedRequests = new DynamicArray<>();
    final DynamicArray<ServiceProvider> providers = new DynamicArray<>();
    final DynamicArray<LostFoundReport> lostFound = new DynamicArray<>();
    final DoublyLinkedList<Post> posts = new DoublyLinkedList<>();
    final DoublyLinkedList<Notification> notifications = new DoublyLinkedList<>();
    final AreaGraph areas = new AreaGraph();
    final LinkedStack<String> viewHistory = new LinkedStack<>();
    String currentViewedAnimalId;

    private int nextAnimal = 1, nextReport = 1, nextRequest = 1, nextProvider = 1, nextLostFound = 1, nextPost = 1;
    private long submissionCounter = 0;

    // ---------------- IDs ----------------
    String newAnimalId() { return String.format("A%04d", nextAnimal++); }
    String newReportId() { return String.format("R%04d", nextReport++); }

    // ---------------- Accounts ----------------
    Account register(String fullName, String email, String password, String confirm, Role role) {
        String name = Validator.required(fullName, "Full name", 60);
        String mail = Validator.email(email);
        if (password == null || password.length() < 6) throw new IllegalArgumentException("Password must have at least 6 characters.");
        if (!password.equals(confirm)) throw new IllegalArgumentException("Passwords do not match.");
        if (accounts.containsKey(mail)) throw new IllegalArgumentException("An account with this email already exists.");
        String salt = Passwords.newSalt();
        Account account = new Account(mail, name, salt, Passwords.hash(salt, password), role);
        accounts.put(mail, account);
        notify("New account registered: " + mail, "Account");
        return account;
    }

    Account login(String email, String password) {
        String mail = Validator.email(email);
        if (password == null || password.isEmpty()) throw new IllegalArgumentException("Password is required.");
        Account account = accounts.get(mail);
        if (account == null || !account.passwordHash.equals(Passwords.hash(account.salt, password)))
            throw new IllegalArgumentException("Incorrect email or password.");
        return account;
    }

    void logout() { viewHistory.clear(); currentViewedAnimalId = null; }

    private static void requireAdmin(Account actor) {
        if (actor == null || !actor.isAdmin()) throw new IllegalArgumentException("Only a shelter administrator can do this.");
    }

    private static void requireUser(Account actor) {
        if (actor == null) throw new IllegalArgumentException("Please log in first.");
    }

    private String requireArea(String area) {
        String found = areas.canonical(area);
        if (found == null) throw new IllegalArgumentException("Please choose an area from the list.");
        return found;
    }

    // ---------------- Animals (DynamicArray) ----------------
    Animal addAnimal(Account actor, String name, String species, String ageText, String breed, String area,
                     String description, String status, String photoPath) {
        requireAdmin(actor);
        String n = Validator.required(name, "Animal name", 40);
        String s = Validator.oneOf(species, Validator.SPECIES, "Species");
        int age = Validator.age(ageText);
        String a = requireArea(area);
        String st = Validator.oneOf(status, Validator.ANIMAL_STATUS, "Status");
        if (st.equals("Adopted")) throw new IllegalArgumentException("A new animal profile cannot start as Adopted.");
        Animal animal = new Animal(newAnimalId(), n, s, age, Validator.optional(breed, 40, "Breed"), a,
                Validator.optional(description, 200, "Description"), st, Validator.photoPath(photoPath), actor.email);
        insertAnimal(animal);
        return animal;
    }

    static final Searching.KeyCompare<Animal> BY_ID = (a, key) -> a.id.compareTo(key);

    /**
     * Stores an animal at its sorted position by ID after checking that the ID is not used yet.
     * Keeping the array sorted by ID is what allows findAnimal() to use binary search.
     */
    void insertAnimal(Animal animal) {
        int at = Searching.lowerBound(animals, animal.id, BY_ID);
        if (at < animals.size() && animals.get(at).id.equals(animal.id))
            throw new IllegalArgumentException("Duplicate animal ID: " + animal.id);
        animals.insertAt(at, animal);          // new IDs are always the largest, so this is normally an append
        animalNames.insert(animal.name, animal.id);
        notify("Animal added: " + animal.id + " (" + animal.name + ")", "Animal");
    }

    void updateAnimal(Account actor, String id, String name, String species, String ageText, String breed,
                      String area, String description, String status, String photoPath) {
        requireAdmin(actor);
        Animal animal = findAnimal(id);
        if (animal == null) throw new IllegalArgumentException("Animal ID not found.");
        String n = Validator.required(name, "Animal name", 40);
        String s = Validator.oneOf(species, Validator.SPECIES, "Species");
        int age = Validator.age(ageText);
        String a = requireArea(area);
        String st = Validator.oneOf(status, Validator.ANIMAL_STATUS, "Status");
        String photo = Validator.photoPath(photoPath);
        if (animal.status.equals("Adopted") && !st.equals("Adopted"))
            throw new IllegalArgumentException("An adopted animal cannot be changed back to " + st + ".");
        if (!animal.status.equals("Adopted") && st.equals("Adopted"))
            throw new IllegalArgumentException("Use the Adoption Queue to approve a request before marking an animal as Adopted.");
        if (!PrefixTree.clean(animal.name).equals(PrefixTree.clean(n))) {   // keep the prefix tree in step with the new name
            animalNames.remove(animal.name, animal.id);
            animalNames.insert(n, animal.id);
        }
        animal.name = n; animal.species = s; animal.age = age; animal.breed = Validator.optional(breed, 40, "Breed");
        animal.area = a; animal.description = Validator.optional(description, 200, "Description");
        animal.status = st; animal.photoPath = photo;
        if (!st.equals("Available")) closePendingRequests(animal.id, "Animal is no longer available.");
        notify("Animal updated: " + id, "Animal");
    }

    void removeAnimal(Account actor, String id) {
        requireAdmin(actor);
        Animal animal = findAnimal(id);
        if (animal == null) throw new IllegalArgumentException("Animal ID not found.");
        animals.removeIf(x -> x == animal);       // removing keeps the remaining IDs in sorted order
        animalNames.remove(animal.name, animal.id);
        closePendingRequests(animal.id, "Animal profile was deleted.");
        viewHistory.removeIf(x -> x.equals(animal.id));
        if (animal.id.equals(currentViewedAnimalId)) currentViewedAnimalId = null;
        notify("Animal removed: " + id, "Animal");
    }

    /** Binary search by ID over the sorted dynamic array. O(log n). Returns null when the ID is not found. */
    Animal findAnimal(String id) {
        if (id == null) return null;
        int at = Searching.binarySearch(animals, id.trim().toUpperCase(), BY_ID);
        return at < 0 ? null : animals.get(at);
    }

    /** Sorting choices offered on the Search Animals screen. Every comparator breaks ties by ID. */
    static final String[] SORT_CHOICES = {"ID", "Name (A-Z)", "Age (youngest first)", "Area (A-Z)"};

    static Comparator<Animal> animalOrder(String choice) {
        Comparator<Animal> byId = (a, b) -> a.id.compareTo(b.id);
        if ("Name (A-Z)".equals(choice)) return (a, b) -> { int c = a.name.compareToIgnoreCase(b.name); return c != 0 ? c : byId.compare(a, b); };
        if ("Age (youngest first)".equals(choice)) return (a, b) -> { int c = Integer.compare(a.age, b.age); return c != 0 ? c : byId.compare(a, b); };
        if ("Area (A-Z)".equals(choice)) return (a, b) -> { int c = a.area.compareToIgnoreCase(b.area); return c != 0 ? c : byId.compare(a, b); };
        if ("ID".equals(choice) || choice == null) return byId;
        throw new IllegalArgumentException("Sort order must be one of the listed choices.");
    }

    /** Sorts a copy of the results with the group's merge sort. The stored array is never reordered. */
    DynamicArray<Animal> sortAnimals(DynamicArray<Animal> list, String choice) {
        DynamicArray<Animal> copy = list.copy();
        Sorting.mergeSort(copy, animalOrder(choice));
        return copy;
    }

    /** Prefix search through the name prefix tree. Results come out in alphabetical order of names. */
    DynamicArray<Animal> searchAnimalsByPrefix(String prefix, boolean availableOnly) {
        DynamicArray<Animal> result = new DynamicArray<>();
        for (String id : animalNames.idsWithPrefix(prefix)) {
            Animal a = findAnimal(id);
            if (a != null && (!availableOnly || a.status.equals("Available"))) result.add(a);
        }
        return result;
    }

    DynamicArray<String> nameSuggestions(String prefix) { return animalNames.suggestions(prefix, 5); }

    /** An exact animal ID uses binary search (O(log n)); any other word uses linear search (O(n)). */
    DynamicArray<Animal> searchAnimals(String query, boolean availableOnly) {
        String q = query == null ? "" : query.trim().toLowerCase();
        DynamicArray<Animal> result = new DynamicArray<>();
        if (q.matches("a\\d{4}")) {
            Animal exact = findAnimal(q);
            if (exact != null && (!availableOnly || exact.status.equals("Available"))) result.add(exact);
            if (exact != null) return result;
        }
        for (Animal a : animals) {
            if (availableOnly && !a.status.equals("Available")) continue;
            String text = (a.toString() + " " + a.breed + " " + a.description).toLowerCase();
            if (text.contains(q)) result.add(a);
        }
        return result;
    }

    // ---------------- Recently viewed (LinkedStack) ----------------
    /** Opens an animal profile. The previously opened animal is pushed on the history stack. */
    Animal viewAnimal(String id) {
        Animal animal = findAnimal(id);
        if (animal == null) throw new IllegalArgumentException("Animal ID not found.");
        if (currentViewedAnimalId != null && !currentViewedAnimalId.equals(animal.id)) viewHistory.push(currentViewedAnimalId);
        currentViewedAnimalId = animal.id;
        return animal;
    }

    /** Pops the history stack and returns the previous animal, skipping deleted ones; null when empty. */
    Animal previousAnimal() {
        while (!viewHistory.isEmpty()) {
            Animal animal = findAnimal(viewHistory.pop());
            if (animal != null) { currentViewedAnimalId = animal.id; return animal; }
        }
        return null;
    }

    // ---------------- Rescue reports (HashTable) ----------------
    RescueReport submitReport(Account actor, String description, String species, String condition, String area, String imagePath) {
        requireUser(actor);
        RescueReport r = new RescueReport(newReportId(), Validator.required(description, "Animal description", 80),
                Validator.oneOf(species, Validator.SPECIES, "Species"), Validator.required(condition, "Condition", 80),
                requireArea(area), Validator.photoPath(imagePath), actor.email);
        insertReport(r);
        return r;
    }

    void insertReport(RescueReport r) {
        if (!reports.put(r.id, r)) throw new IllegalArgumentException("Duplicate rescue report ID: " + r.id);
        notify("Rescue report submitted: " + r.id + " in " + r.area, "Rescue");
    }

    private RescueReport reportForChange(Account actor, String id) {
        requireUser(actor);
        RescueReport r = reports.get(id == null ? "" : id.trim().toUpperCase());
        if (r == null) throw new IllegalArgumentException("Report ID not found.");
        if (!actor.isAdmin() && !r.reportedBy.equals(actor.email))
            throw new IllegalArgumentException("You can only change reports that you submitted.");
        return r;
    }

    void updateReport(Account actor, String id, String description, String species, String condition, String area, String imagePath) {
        RescueReport r = reportForChange(actor, id);
        String d = Validator.required(description, "Animal description", 80);
        String s = Validator.oneOf(species, Validator.SPECIES, "Species");
        String c = Validator.required(condition, "Condition", 80);
        String a = requireArea(area);
        String img = Validator.photoPath(imagePath);
        r.description = d; r.species = s; r.condition = c; r.area = a; r.imagePath = img;
        notify("Rescue report updated: " + r.id, "Rescue");
    }

    void updateReportStatus(Account actor, String id, String status) {
        RescueReport r = reportForChange(actor, id);
        r.status = Validator.oneOf(status, Validator.REPORT_STATUS, "Report status");
        notify("Rescue report " + r.id + " is now " + r.status, "Rescue");
    }

    void removeReport(Account actor, String id) {
        RescueReport r = reportForChange(actor, id);
        reports.remove(r.id);
        notify("Rescue report deleted: " + r.id, "Rescue");
    }

    RescueReport findReport(String id) { return id == null ? null : reports.get(id.trim().toUpperCase()); }

    /** Exact report ID -> hash-table lookup (expected O(1)); other words -> linear scan of the stored values. */
    DynamicArray<RescueReport> searchReports(String query) {
        String q = query == null ? "" : query.trim();
        DynamicArray<RescueReport> result = new DynamicArray<>();
        RescueReport exact = findReport(q);
        if (exact != null) { result.add(exact); return result; }
        String lower = q.toLowerCase();
        for (RescueReport r : reports.values()) if (r.toString().toLowerCase().contains(lower)) result.add(r);
        Sorting.mergeSort(result, (a, b) -> a.id.compareTo(b.id));   // hash tables keep no order, so sort for display
        return result;
    }

    // ---------------- Adoption requests (LinkedQueue, FIFO) ----------------
    AdoptionRequest requestAdoption(Account actor, String animalId, String contact) {
        requireUser(actor);
        Animal animal = findAnimal(animalId);
        if (animal == null || !animal.status.equals("Available")) throw new IllegalArgumentException("This animal is not available for adoption.");
        String c = Validator.required(contact, "Contact information", 40);
        if (c.length() < 7) throw new IllegalArgumentException("Contact information must have at least 7 characters.");
        for (AdoptionRequest r : adoptionQueue) {
            if (r.animalId.equals(animal.id) && r.requesterEmail.equals(actor.email))
                throw new IllegalArgumentException("You already have a pending request for this animal.");
        }
        AdoptionRequest request = new AdoptionRequest(String.format("Q%04d", nextRequest++), animal.id, actor.email,
                actor.fullName, c, ++submissionCounter);
        adoptionQueue.enqueue(request);
        notify("Adoption request received: " + request.id + " for " + animal.name, "Adoption");
        return request;
    }

    /** Position of a request in the queue (1 = front), or -1 when it is not pending. */
    int queuePosition(String requestId) {
        int position = 1;
        for (AdoptionRequest r : adoptionQueue) { if (r.id.equals(requestId)) return position; position++; }
        return -1;
    }

    /** Approves the request at the front of the queue. The animal becomes Adopted. */
    AdoptionRequest approveNext(Account actor) {
        requireAdmin(actor);
        if (adoptionQueue.isEmpty()) throw new IllegalArgumentException("There are no pending adoption requests.");
        AdoptionRequest request = adoptionQueue.dequeue();
        Animal animal = findAnimal(request.animalId);
        if (animal == null || !animal.status.equals("Available")) {
            request.status = "Closed"; request.note = "Animal was no longer available.";
            processedRequests.add(request);
            notify("Request " + request.id + " closed because the animal is no longer available.", "Adoption");
            return request;
        }
        request.status = "Approved";
        processedRequests.add(request);
        animal.status = "Adopted";
        closePendingRequests(animal.id, "Another request for this animal was approved first.");
        notify("Adoption approved for " + animal.name + " (" + request.id + ")", "Adoption");
        return request;
    }

    /** Declines the request at the front of the queue. The animal stays Available. */
    AdoptionRequest declineNext(Account actor) {
        requireAdmin(actor);
        if (adoptionQueue.isEmpty()) throw new IllegalArgumentException("There are no pending adoption requests.");
        AdoptionRequest request = adoptionQueue.dequeue();
        request.status = "Declined";
        processedRequests.add(request);
        notify("Adoption request declined: " + request.id, "Adoption");
        return request;
    }

    void cancelRequest(Account actor, String requestId) {
        requireUser(actor);
        AdoptionRequest[] found = new AdoptionRequest[1];
        int removed = adoptionQueue.removeIf(r -> {
            boolean match = r.id.equals(requestId) && (actor.isAdmin() || r.requesterEmail.equals(actor.email));
            if (match) found[0] = r;
            return match;
        });
        if (removed == 0) throw new IllegalArgumentException("Pending request not found.");
        found[0].status = "Cancelled";
        processedRequests.add(found[0]);
        notify("Adoption request cancelled: " + requestId, "Adoption");
    }

    /** Removes pending requests for one animal and keeps every other request in the same order. */
    private void closePendingRequests(String animalId, String reason) {
        adoptionQueue.removeIf(r -> {
            if (!r.animalId.equals(animalId)) return false;
            r.status = "Closed"; r.note = reason;
            processedRequests.add(r);
            return true;
        });
    }

    DynamicArray<AdoptionRequest> requestsOf(String email) {
        DynamicArray<AdoptionRequest> result = new DynamicArray<>();
        for (AdoptionRequest r : adoptionQueue) if (r.requesterEmail.equals(email)) result.add(r);
        for (AdoptionRequest r : processedRequests) if (r.requesterEmail.equals(email)) result.add(r);
        return result;
    }

    // ---------------- Areas, providers, and graph search ----------------
    void addArea(Account actor, String name) { requireAdmin(actor); areas.addArea(name); notify("Area added: " + name.trim(), "Area"); }

    void linkAreas(Account actor, String a, String b) { requireAdmin(actor); areas.addLink(a, b); notify("Areas linked: " + a + " - " + b, "Area"); }

    void unlinkAreas(Account actor, String a, String b) { requireAdmin(actor); areas.removeLink(a, b); notify("Areas unlinked: " + a + " - " + b, "Area"); }

    /** An area can be removed only when no record uses it, so no record points to a missing vertex. */
    void removeArea(Account actor, String name) {
        requireAdmin(actor);
        String area = areas.canonical(name);
        if (area == null) throw new IllegalArgumentException("Area \"" + name + "\" does not exist.");
        int uses = 0;
        for (Animal x : animals) if (x.area.equals(area)) uses++;
        for (RescueReport x : reports.values()) if (x.area.equals(area)) uses++;
        for (ServiceProvider x : providers) if (x.area.equals(area)) uses++;
        for (LostFoundReport x : lostFound) if (x.area.equals(area)) uses++;
        if (uses > 0) throw new IllegalArgumentException("Cannot remove " + area + ": " + uses + " record(s) still use this area.");
        areas.removeArea(area);
        notify("Area removed: " + area, "Area");
    }

    ServiceProvider addProvider(Account actor, String name, String type, String area, String contact) {
        requireAdmin(actor);
        ServiceProvider p = new ServiceProvider(String.format("S%04d", nextProvider++), Validator.required(name, "Provider name", 60),
                Validator.oneOf(type, Validator.PROVIDER_TYPES, "Provider type"), requireArea(area),
                Validator.required(contact, "Contact", 40));
        providers.add(p);
        notify("Service provider added: " + p.name, "Provider");
        return p;
    }

    DynamicArray<ServiceProvider> providersIn(String area, String type) {
        DynamicArray<ServiceProvider> result = new DynamicArray<>();
        for (ServiceProvider p : providers) if (p.area.equals(area) && (type == null || p.type.equals(type))) result.add(p);
        return result;
    }

    /** BFS from the report's area to the closest area (fewest links) that has a provider of the chosen type. */
    HelpResult findNearestHelp(String reportId, String providerType) {
        RescueReport report = findReport(reportId);
        if (report == null) throw new IllegalArgumentException("Report ID not found.");
        String type = Validator.oneOf(providerType, Validator.PROVIDER_TYPES, "Provider type");
        DynamicArray<String> visited = new DynamicArray<>();
        DynamicArray<String> path = areas.pathToNearest(report.area, area -> !providersIn(area, type).isEmpty(), visited);
        DynamicArray<ServiceProvider> found = path == null ? new DynamicArray<>() : providersIn(path.get(path.size() - 1), type);
        return new HelpResult(path, visited, found);
    }

    // ---------------- Lost and found ----------------
    LostFoundReport addLostFound(Account actor, String kind, String species, String color, String area, String size, String features) {
        requireUser(actor);
        if (!"Lost".equals(kind) && !"Found".equals(kind)) throw new IllegalArgumentException("Report type must be Lost or Found.");
        LostFoundReport r = new LostFoundReport(String.format("L%04d", nextLostFound++), kind,
                Validator.oneOf(species, Validator.SPECIES, "Species"), Validator.required(color, "Color", 30),
                requireArea(area), Validator.oneOf(size, Validator.SIZES, "Size"),
                Validator.required(features, "Distinguishing characteristics", 100), actor.email);
        lostFound.add(r);
        notify("Lost/found report: " + r.id, "Lost & Found");
        return r;
    }

    /**
     * Possible matches: opposite type (Lost vs Found), same species, and at least two of
     * these four details equal (ignoring letter case): color, size, area, characteristics.
     */
    DynamicArray<LostFoundReport> matches(LostFoundReport target) {
        DynamicArray<LostFoundReport> result = new DynamicArray<>();
        for (LostFoundReport p : lostFound) {
            if (p == target || p.kind.equals(target.kind) || !p.species.equalsIgnoreCase(target.species)) continue;
            int score = 0;
            if (p.color.equalsIgnoreCase(target.color)) score++;
            if (p.size.equalsIgnoreCase(target.size)) score++;
            if (p.area.equalsIgnoreCase(target.area)) score++;
            if (p.features.equalsIgnoreCase(target.features)) score++;
            if (score >= 2) result.add(p);
        }
        return result;
    }

    // ---------------- Community (DoublyLinkedList) ----------------
    Post addPost(Account actor, String text) {
        requireUser(actor);
        Post p = new Post(String.format("P%04d", nextPost++), actor.fullName, Validator.required(text, "Post", 300));
        posts.addFirst(p);                       // newest post appears first
        notify("New community post: " + p.id, "Community");
        return p;
    }

    void addComment(Account actor, Post post, String text) {
        requireUser(actor);
        if (post == null) throw new IllegalArgumentException("Select a post first.");
        post.comments.addLast(new Comment(actor.fullName, Validator.required(text, "Comment", 200)));   // oldest comment first
        notify("Comment added to " + post.id, "Community");
    }

    // ---------------- Notifications (DoublyLinkedList, newest first) ----------------
    void notify(String message, String type) { notifications.addFirst(new Notification(message, type)); }

    int unreadCount() { int c = 0; for (Notification n : notifications) if (!n.read) c++; return c; }

    void markRead(Notification n) { if (n == null) throw new IllegalArgumentException("Select a notification."); n.read = true; }

    void markAllRead() { for (Notification n : notifications) n.read = true; }

    // ---------------- Sample data ----------------
    /** Demonstration data. Provider names are fictional samples, not real verified businesses. */
    void loadSampleData() {
        register("PawLink Shelter Admin", "admin@pawlink.local", "admin123", "admin123", Role.ADMIN);
        register("Sample Community User", "user01@pawlink.local", "user123", "user123", Role.COMMUNITY_USER);
        String[] areaNames = {"Alijis", "Taculing", "Villamonte", "Mandalagan", "Bata", "Singcang-Airport", "Tangub", "Granada"};
        for (String a : areaNames) areas.addArea(a);
        String[][] links = {{"Alijis", "Taculing"}, {"Taculing", "Villamonte"}, {"Villamonte", "Mandalagan"},
                {"Mandalagan", "Bata"}, {"Taculing", "Singcang-Airport"}, {"Singcang-Airport", "Tangub"}, {"Alijis", "Tangub"}};
        for (String[] l : links) areas.addLink(l[0], l[1]);          // Granada has no links on purpose (disconnected area)
        Account admin = accounts.get("admin@pawlink.local");
        addProvider(admin, "Sample Veterinary Clinic A", "Veterinary Clinic", "Mandalagan", "0917-000-0001");
        addProvider(admin, "Sample Animal Shelter A", "Animal Shelter", "Bata", "0917-000-0002");
        addProvider(admin, "Sample Veterinary Clinic B", "Veterinary Clinic", "Tangub", "0917-000-0003");
        addProvider(admin, "Sample Pet Supply Store", "Pet Supply Store", "Villamonte", "0917-000-0004");
        addAnimal(admin, "Max", "Dog", "2", "Aspin", "Alijis", "Friendly dog who likes walks", "Available", "");
        addAnimal(admin, "Milo", "Cat", "1", "Domestic Shorthair", "Taculing", "Playful cat", "Available", "");
        addAnimal(admin, "Bantay", "Dog", "4", "Aspin", "Mandalagan", "Calm guard dog", "Available", "");
        submitReport(accounts.get("user01@pawlink.local"), "Brown puppy near the market", "Dog", "Thin, limping", "Alijis", "");
        notifications.clear();
    }
}

// =====================================================================================
// SECTION 4: GRAPHICAL USER INTERFACE
// =====================================================================================

/** Message boxes used by the GUI. Tests replace this with a recording version. */
interface Ui {
    void info(Component parent, String message);
    void error(Component parent, String message);
    boolean confirm(Component parent, String message);
}

class SwingUi implements Ui {
    public void info(Component p, String m) { JOptionPane.showMessageDialog(p, m); }
    public void error(Component p, String m) { JOptionPane.showMessageDialog(p, m, "Input error", JOptionPane.ERROR_MESSAGE); }
    public boolean confirm(Component p, String m) {
        return JOptionPane.showConfirmDialog(p, m, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
}

public class PawLink extends JFrame {
    static final Color RED = new Color(204, 39, 43), WHITE = Color.WHITE, BLACK = Color.BLACK, NAVY = new Color(18, 27, 45);

    final PawLinkService service;
    Ui ui;
    Account currentUser;
    final CardLayout cards = new CardLayout();
    final JPanel screens = new JPanel(cards);
    JPanel content;
    JLabel pageTitle;
    JButton bell;
    String currentPage = "Login";

    public PawLink(PawLinkService service, Ui ui) {
        this.service = service;
        this.ui = ui;
        setTitle("PawLink");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(430, 800);
        setMinimumSize(new Dimension(390, 700));
        setLocationRelativeTo(null);
        screens.add(loginScreen(), "LOGIN");
        screens.add(registerScreen(), "REGISTER");
        screens.add(mainScreen(), "MAIN");
        add(screens);
        cards.show(screens, "LOGIN");
    }

    // ---------------- small GUI helpers ----------------

    JPanel phonePanel() { JPanel p = new JPanel(new BorderLayout()); p.setBackground(RED); return p; }

    JLabel label(String s, Color color) { JLabel l = new JLabel(s); l.setForeground(color); l.setFont(new Font("Arial", Font.PLAIN, 12)); return l; }

    JTextField field(String name) {
        JTextField f = new JTextField();
        f.setName(name); f.setBackground(WHITE); f.setForeground(BLACK); f.setFont(new Font("Arial", Font.PLAIN, 12));
        f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(WHITE), new EmptyBorder(6, 9, 6, 9)));
        return f;
    }

    JTextArea area(int rows) {
        JTextArea a = new JTextArea(rows, 20);
        a.setLineWrap(true); a.setWrapStyleWord(true); a.setBorder(new EmptyBorder(7, 7, 7, 7));
        a.setFont(new Font("Monospaced", Font.PLAIN, 12));
        return a;
    }

    JButton button(String text, Color bg, Color fg, String name) {
        JButton b = new JButton(text);
        b.setName(name); b.setBackground(bg); b.setForeground(fg); b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(9, 12, 9, 12));
        return b;
    }

    JButton white(String text, String name) { return button(text, WHITE, BLACK, name); }

    <T> JComboBox<T> combo(T[] items, String name) { JComboBox<T> c = new JComboBox<>(items); c.setName(name); return c; }

    JComboBox<String> areaCombo(String name) {
        DynamicArray<String> list = service.areas.areas();
        String[] items = new String[list.size()];
        for (int i = 0; i < items.length; i++) items[i] = list.get(i);
        return combo(items, name);
    }

    void error(Exception ex) { ui.error(this, ex.getMessage()); }
    void message(String text) { ui.info(this, text); }
    boolean confirm(String text) { return ui.confirm(this, text); }

    boolean isAdmin() { return currentUser != null && currentUser.isAdmin(); }

    boolean adminOnly(String action) {
        if (isAdmin()) return true;
        message("Only a shelter administrator can " + action + ".");
        return false;
    }

    void header(String title, String subtitle) {
        currentPage = title;
        pageTitle.setText(title);
        content.removeAll();
        if (!subtitle.isEmpty()) content.add(label(subtitle, BLACK), BorderLayout.NORTH);
        if (bell != null) bell.setText("Alerts (" + service.unreadCount() + ")");
    }

    void refresh() { content.revalidate(); content.repaint(); }

    /** Vertical form panel. Every child is left-aligned so labels, fields, and buttons line up. */
    JPanel column() {
        JPanel p = new JPanel() {
            @Override protected void addImpl(Component c, Object constraints, int index) {
                if (c instanceof JComponent) ((JComponent) c).setAlignmentX(LEFT_ALIGNMENT);
                super.addImpl(c, constraints, index);
            }
        };
        p.setBackground(RED); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    void addField(JPanel panel, String title, JComponent component) {
        JLabel l = label(title, BLACK); l.setAlignmentX(LEFT_ALIGNMENT); panel.add(l);
        component.setAlignmentX(LEFT_ALIGNMENT);
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component instanceof JScrollPane ? 80 : 34));
        panel.add(component); panel.add(Box.createVerticalStrut(7));
    }

    JPanel scroll(JPanel form) {
        JPanel wrapper = new JPanel(new BorderLayout()); wrapper.setBackground(RED);
        JScrollPane sp = new JScrollPane(form); sp.setBorder(null); sp.getVerticalScrollBar().setUnitIncrement(16);
        wrapper.add(sp); return wrapper;
    }

    JPanel buttons(JComponent... bs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 5)); p.setBackground(RED);
        for (JComponent b : bs) p.add(b);
        return p;
    }

    static String html(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    static String join(DynamicArray<String> list, String separator) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) { if (i > 0) sb.append(separator); sb.append(list.get(i)); }
        return sb.toString();
    }

    JLabel photoLabel(String path, int width, int height) {
        JLabel l = new JLabel("No photo", SwingConstants.CENTER);
        l.setPreferredSize(new Dimension(width, height)); l.setMinimumSize(new Dimension(width, height));
        l.setOpaque(true); l.setBackground(new Color(245, 245, 245)); l.setFont(new Font("Arial", Font.PLAIN, 13));
        if (path != null && !path.trim().isEmpty() && new File(path).isFile()) {
            Image scaled = new ImageIcon(path).getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
            l.setIcon(new ImageIcon(scaled)); l.setText("");
        }
        return l;
    }

    // ---------------- Login and registration ----------------
    JPanel loginScreen() {
        JPanel p = phonePanel(), box = column();
        box.setBorder(new EmptyBorder(35, 28, 35, 28));
        JLabel logo = label("PawLink", WHITE); logo.setFont(new Font("Arial", Font.BOLD, 28)); logo.setAlignmentX(CENTER_ALIGNMENT);
        box.add(Box.createVerticalStrut(20)); box.add(logo); box.add(Box.createVerticalGlue());
        JTextField email = field("login.email");
        JPasswordField password = new JPasswordField(); password.setName("login.password");
        email.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38)); password.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        box.add(label("Email Address", WHITE)); box.add(email); box.add(Box.createVerticalStrut(14));
        box.add(label("Password", WHITE)); box.add(password); box.add(Box.createVerticalStrut(10));
        box.add(label("<html>Accounts are kept only while this program is open.<br>Demo admin: admin@pawlink.local / admin123</html>", WHITE));
        box.add(Box.createVerticalStrut(16));
        JButton login = button("Login", NAVY, WHITE, "login.button"); login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JButton register = button("Create an account", WHITE, BLACK, "login.register"); register.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        box.add(login); box.add(Box.createVerticalStrut(8)); box.add(register);
        login.addActionListener(e -> {
            try {
                currentUser = service.login(email.getText(), new String(password.getPassword()));
                password.setText("");
                cards.show(screens, "MAIN");
                dashboard();
            } catch (Exception ex) { error(ex); }
        });
        register.addActionListener(e -> cards.show(screens, "REGISTER"));
        box.add(Box.createVerticalGlue());
        p.add(box);
        return p;
    }

    JPanel registerScreen() {
        JPanel p = phonePanel(), box = column();
        box.setBorder(new EmptyBorder(35, 28, 35, 28));
        JLabel title = label("Create a PawLink account", WHITE); title.setFont(new Font("Arial", Font.BOLD, 20));
        box.add(title); box.add(Box.createVerticalStrut(18));
        JTextField name = field("register.name"), email = field("register.email");
        JPasswordField pass = new JPasswordField(), confirm = new JPasswordField();
        pass.setName("register.password"); confirm.setName("register.confirm");
        addField(box, "Full name", name); addField(box, "Email address", email);
        addField(box, "Password (at least 6 characters)", pass); addField(box, "Confirm password", confirm);
        box.add(label("New accounts are Community User accounts.", WHITE));
        JButton save = button("Register", NAVY, WHITE, "register.button"), back = white("Back to Login", "register.back");
        box.add(Box.createVerticalStrut(10)); box.add(buttons(save, back));
        save.addActionListener(e -> {
            try {
                service.register(name.getText(), email.getText(), new String(pass.getPassword()), new String(confirm.getPassword()), Role.COMMUNITY_USER);
                message("Account created. You can now log in.");
                name.setText(""); email.setText(""); pass.setText(""); confirm.setText("");
                cards.show(screens, "LOGIN");
            } catch (Exception ex) { error(ex); }
        });
        back.addActionListener(e -> cards.show(screens, "LOGIN"));
        p.add(box);
        return p;
    }

    // ---------------- Main frame ----------------
    JPanel mainScreen() {
        JPanel main = phonePanel(), headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(RED); headerPanel.setBorder(new EmptyBorder(15, 15, 0, 15));
        JButton menu = button("Menu", WHITE, BLACK, "nav.menu");
        bell = button("Alerts (0)", WHITE, BLACK, "nav.alerts");
        pageTitle = label("PawLink", BLACK); pageTitle.setFont(new Font("Arial", Font.PLAIN, 22));
        headerPanel.add(menu, BorderLayout.WEST); headerPanel.add(bell, BorderLayout.EAST); headerPanel.add(pageTitle, BorderLayout.SOUTH);
        content = new JPanel(new BorderLayout(10, 10)); content.setBackground(RED); content.setBorder(new EmptyBorder(12, 18, 12, 18));
        JPanel nav = new JPanel(new GridLayout(1, 4)); nav.setBackground(WHITE);
        nav.add(nav("Home", "nav.home", this::dashboard));
        nav.add(nav("Adopt", "nav.adopt", () -> adoption("")));
        nav.add(nav("Report Stray", "nav.report", () -> reportForm(null)));
        nav.add(nav("Find Help", "nav.help", this::findHelp));
        JPopupMenu popup = new JPopupMenu();
        addMenu(popup, "Search Animals", () -> animalsList(""));
        addMenu(popup, "Add Animal (admin)", () -> animalForm(null));
        addMenu(popup, "Rescue Reports", () -> reportsList(""));
        addMenu(popup, "Find Nearest Help", this::findHelp);
        addMenu(popup, "Area Network", this::areaNetwork);
        addMenu(popup, "Service Providers", this::providersPage);
        addMenu(popup, "Adoption Queue", this::queuePage);
        addMenu(popup, "Lost & Found", this::lostFound);
        addMenu(popup, "Community", this::community);
        addMenu(popup, "Recent Pets", this::recent);
        addMenu(popup, "Notifications", this::notifications);
        addMenu(popup, "Log Out", this::logout);
        menu.addActionListener(e -> popup.show(menu, 0, menu.getHeight()));
        bell.addActionListener(e -> notifications());
        main.add(headerPanel, BorderLayout.NORTH); main.add(content, BorderLayout.CENTER); main.add(nav, BorderLayout.SOUTH);
        return main;
    }

    JButton nav(String title, String name, Runnable action) {
        JButton b = button("<html><center><small>" + title + "</small></center></html>", WHITE, BLACK, name);
        b.addActionListener(e -> action.run());
        return b;
    }

    void addMenu(JPopupMenu p, String text, Runnable action) { JMenuItem i = new JMenuItem(text); i.addActionListener(e -> action.run()); p.add(i); }

    void logout() { service.logout(); currentUser = null; currentPage = "Login"; cards.show(screens, "LOGIN"); }

    // ---------------- Home ----------------
    void dashboard() {
        header("PawLink", "");
        JPanel feed = column(); feed.setBorder(new EmptyBorder(4, 2, 4, 2));
        JLabel user = label(currentUser.fullName + "  -  " + currentUser.role.label(), WHITE);
        user.setFont(new Font("Arial", Font.BOLD, 13)); feed.add(user); feed.add(Box.createVerticalStrut(8));
        for (Animal a : service.animals) {
            JPanel post = new JPanel(new BorderLayout(0, 5)); post.setBackground(WHITE);
            post.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)), new EmptyBorder(6, 6, 6, 6)));
            JLabel author = new JLabel(a.id + "   -   " + a.area); author.setFont(new Font("Arial", Font.PLAIN, 11));
            post.add(author, BorderLayout.NORTH);
            post.add(photoLabel(a.photoPath, 280, 150), BorderLayout.CENTER);
            JPanel caption = new JPanel(); caption.setBackground(WHITE); caption.setLayout(new BoxLayout(caption, BoxLayout.Y_AXIS));
            JLabel name = label(a.name + "  |  " + a.species + "  -  " + a.status, BLACK); name.setFont(new Font("Arial", Font.BOLD, 12));
            caption.add(name); caption.add(label(a.description, BLACK));
            JButton view = button("View pet / Adopt", RED, WHITE, "home.view." + a.id); view.setAlignmentX(LEFT_ALIGNMENT);
            view.addActionListener(e -> animalDetails(a.id));
            caption.add(view);
            post.add(caption, BorderLayout.SOUTH); post.setMaximumSize(new Dimension(Integer.MAX_VALUE, 270));
            feed.add(post); feed.add(Box.createVerticalStrut(10));
        }
        if (service.animals.isEmpty()) feed.add(label("No animals posted yet.", WHITE));
        JButton report = white("Report Stray", "home.report"), help = white("Find Help", "home.help");
        report.addActionListener(e -> reportForm(null)); help.addActionListener(e -> findHelp());
        feed.add(buttons(report, help));
        JScrollPane sp = new JScrollPane(feed); sp.setBorder(null); sp.getVerticalScrollBar().setUnitIncrement(16);
        content.add(sp); refresh();
    }

    // ---------------- Animals ----------------
    void animalForm(Animal editing) {
        if (!adminOnly(editing == null ? "add animal profiles" : "edit animal profiles")) return;
        header(editing == null ? "Add Animal" : "Edit Animal", editing == null ? "Create an animal profile" : "Editing " + editing.id);
        JPanel form = column(); form.setBorder(new EmptyBorder(8, 8, 8, 8));
        JTextField name = field("animal.name"), age = field("animal.age"), breed = field("animal.breed"), photo = field("animal.photo");
        JComboBox<String> species = combo(Validator.SPECIES, "animal.species"), status = combo(Validator.ANIMAL_STATUS, "animal.status");
        JComboBox<String> areaBox = areaCombo("animal.area");
        JTextArea description = area(3); description.setName("animal.description");
        if (editing != null) {
            name.setText(editing.name); species.setSelectedItem(editing.species); age.setText("" + editing.age);
            breed.setText(editing.breed); areaBox.setSelectedItem(editing.area); description.setText(editing.description);
            status.setSelectedItem(editing.status); photo.setText(editing.photoPath);
        }
        addField(form, "Animal name", name); addField(form, "Species", species); addField(form, "Age in years (0 to 30)", age);
        addField(form, "Breed (optional)", breed); addField(form, "Area", areaBox);
        addField(form, "Description", new JScrollPane(description)); addField(form, "Status", status);
        addField(form, "Photo file path (optional; only the path is stored)", photo);
        JButton browse = white("Choose Photo", "animal.browse");
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) photo.setText(chooser.getSelectedFile().getAbsolutePath());
        });
        JButton save = white(editing == null ? "Save Animal" : "Save Changes", "animal.save");
        save.addActionListener(e -> {
            try {
                if (editing == null) {
                    Animal a = service.addAnimal(currentUser, name.getText(), (String) species.getSelectedItem(), age.getText(), breed.getText(),
                            (String) areaBox.getSelectedItem(), description.getText(), (String) status.getSelectedItem(), photo.getText());
                    message("Animal added: " + a.id);
                } else {
                    service.updateAnimal(currentUser, editing.id, name.getText(), (String) species.getSelectedItem(), age.getText(), breed.getText(),
                            (String) areaBox.getSelectedItem(), description.getText(), (String) status.getSelectedItem(), photo.getText());
                    message("Animal updated: " + editing.id);
                }
                animalsList("");
            } catch (Exception ex) { error(ex); }
        });
        form.add(buttons(browse, save));
        content.add(scroll(form)); refresh();
    }

    void animalsList(String query) {
        header("Search Animals", "Find, sort, and manage animal profiles");
        JPanel top = column();
        JPanel row = new JPanel(new BorderLayout(5, 5)); row.setBackground(RED);
        JTextField key = field("search.field"); key.setText(query);
        JButton search = white("Search", "search.button");
        row.add(key); row.add(search, BorderLayout.EAST);
        row.setAlignmentX(LEFT_ALIGNMENT); row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        JComboBox<String> mode = combo(new String[]{"Any word or exact ID", "Name prefix (prefix tree)"}, "search.mode");
        JComboBox<String> sort = combo(PawLinkService.SORT_CHOICES, "search.sort");
        JPanel options = new JPanel(new GridLayout(1, 2, 6, 0)); options.setBackground(RED);
        options.add(mode); options.add(sort);
        options.setAlignmentX(LEFT_ALIGNMENT); options.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        JLabel suggest = label(" ", WHITE); suggest.setName("search.suggestions"); suggest.setAlignmentX(LEFT_ALIGNMENT);
        top.add(row); top.add(Box.createVerticalStrut(5)); top.add(options); top.add(Box.createVerticalStrut(4)); top.add(suggest);
        DefaultListModel<Animal> model = new DefaultListModel<>();
        JList<Animal> list = new JList<>(model); list.setName("search.list");
        JLabel info = label("", BLACK); info.setName("search.info");
        Runnable filter = () -> {
            model.clear();
            try {
                boolean prefix = mode.getSelectedIndex() == 1;
                String text = key.getText().trim();
                DynamicArray<Animal> found;
                String how;
                if (prefix) {
                    found = service.searchAnimalsByPrefix(text, false);
                    how = "Prefix tree search";
                } else {
                    found = service.searchAnimals(text, false);
                    how = text.toLowerCase().matches("a\\d{4}") && found.size() == 1 ? "Binary search by ID (" + Searching.steps + " step(s))" : "Linear search";
                }
                DynamicArray<Animal> sorted = service.sortAnimals(found, (String) sort.getSelectedItem());
                for (Animal a : sorted) model.addElement(a);
                info.setText("<html>" + (model.isEmpty() ? "No matching animal found." : how + ": " + model.size() + " result(s), sorted by "
                        + sort.getSelectedItem() + " with merge sort.") + "<br>Array size " + service.animals.size() + ", capacity "
                        + service.animals.capacity() + "; names in prefix tree: " + service.animalNames.size() + ".</html>");
            } catch (Exception ex) { info.setText(ex.getMessage()); error(ex); }
        };
        key.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            void update() {
                DynamicArray<String> names = service.nameSuggestions(key.getText());
                suggest.setText(names.isEmpty() ? " " : "Suggestions: " + join(names, ", "));
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { update(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { update(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { update(); }
        });
        search.addActionListener(e -> filter.run()); key.addActionListener(e -> filter.run());
        sort.addActionListener(e -> filter.run());
        filter.run();
        JButton view = white("View", "search.view"), edit = white("Edit", "search.edit"), delete = white("Delete", "search.delete");
        view.addActionListener(e -> { Animal a = list.getSelectedValue(); if (a == null) message("Select an animal."); else animalDetails(a.id); });
        edit.addActionListener(e -> { Animal a = list.getSelectedValue(); if (a == null) message("Select an animal."); else animalForm(a); });
        delete.addActionListener(e -> {
            Animal a = list.getSelectedValue();
            if (a == null) { message("Select an animal."); return; }
            if (!adminOnly("delete animal profiles")) return;
            if (confirm("Delete " + a.name + " (" + a.id + ")? Pending adoption requests for this animal will be closed.")) {
                try { service.removeAnimal(currentUser, a.id); message("Animal deleted: " + a.id); animalsList(key.getText()); }
                catch (Exception ex) { error(ex); }
            } else message("Deletion cancelled.");
        });
        JPanel south = new JPanel(new BorderLayout()); south.setBackground(RED);
        south.add(info, BorderLayout.NORTH); south.add(buttons(view, edit, delete), BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH); content.add(new JScrollPane(list)); content.add(south, BorderLayout.SOUTH); refresh();
    }

    void animalDetails(String id) {
        Animal a;
        try { a = service.viewAnimal(id); } catch (Exception ex) { error(ex); return; }
        showAnimal(a);
    }

    void showAnimal(Animal a) {
        header("Animal Details", a.id);
        JTextArea details = area(9); details.setEditable(false); details.setName("details.text");
        details.setText("Name: " + a.name + "\nSpecies: " + a.species + "\nAge: " + a.age + "\nBreed: " + a.breed
                + "\nArea: " + a.area + "\nStatus: " + a.status + "\nDescription: " + a.description
                + "\nPhoto: " + (a.photoPath.isEmpty() ? "None" : a.photoPath));
        JPanel south = column();
        JTextField contact = field("details.contact");
        JButton adopt = white("Request Adoption", "details.request"), back = white("Previous Viewed", "details.previous");
        if (a.status.equals("Available")) {
            addField(south, "Your contact number or email (for the shelter)", contact);
        } else {
            south.add(label("This animal is " + a.status + " and cannot receive requests.", BLACK));
        }
        adopt.setEnabled(a.status.equals("Available"));
        adopt.addActionListener(e -> {
            try {
                AdoptionRequest r = service.requestAdoption(currentUser, a.id, contact.getText());
                message("Request submitted: " + r.id + ". Your place in the queue: " + service.queuePosition(r.id) + ".");
                showAnimal(a);
            } catch (Exception ex) { error(ex); }
        });
        back.addActionListener(e -> previousAnimal());
        south.add(buttons(adopt, back));
        content.add(new JScrollPane(details)); content.add(south, BorderLayout.SOUTH); refresh();
    }

    void previousAnimal() {
        Animal a = service.previousAnimal();
        if (a == null) message("No previously viewed animal.");
        else showAnimal(a);
    }

    void recent() {
        header("Recent Pets", "Recently viewed animals (stack: newest on top)");
        JTextArea display = area(10); display.setEditable(false); display.setName("recent.text");
        StringBuilder sb = new StringBuilder("Current: " + (service.currentViewedAnimalId == null ? "None" : service.currentViewedAnimalId)
                + "\n\nHistory stack (top first):\n");
        if (service.viewHistory.isEmpty()) sb.append("(empty)\n");
        for (String id : service.viewHistory) { Animal a = service.findAnimal(id); if (a != null) sb.append(a).append('\n'); }
        display.setText(sb.toString());
        JButton previous = white("Pop Previous", "recent.pop");
        previous.addActionListener(e -> previousAnimal());
        content.add(new JScrollPane(display)); content.add(buttons(previous), BorderLayout.SOUTH); refresh();
    }

    void adoption(String query) {
        header("Adopt a Pet", "Animals with status Available");
        JPanel wrapper = new JPanel(new BorderLayout(0, 10)); wrapper.setBackground(RED);
        JTextField key = field("adopt.search"); key.setText(query); wrapper.add(key, BorderLayout.NORTH);
        JPanel grid = new JPanel(new GridLayout(0, 2, 10, 12)); grid.setBackground(RED);
        Runnable update = () -> {
            grid.removeAll();
            DynamicArray<Animal> found = service.searchAnimals(key.getText(), true);
            for (Animal a : found) {
                JPanel tile = new JPanel(new BorderLayout(0, 5)); tile.setBackground(WHITE); tile.setBorder(new EmptyBorder(10, 8, 8, 8));
                tile.add(photoLabel(a.photoPath, 145, 95), BorderLayout.CENTER);
                JButton open = button("<html><center>" + html(a.name) + "<br>" + html(a.id) + "</center></html>", NAVY, WHITE, "adopt.open." + a.id);
                open.addActionListener(e -> animalDetails(a.id));
                tile.add(open, BorderLayout.SOUTH); grid.add(tile);
            }
            if (found.isEmpty()) grid.add(label("No available animals found.", BLACK));
            grid.revalidate(); grid.repaint();
        };
        key.addActionListener(e -> update.run()); update.run();
        wrapper.add(new JScrollPane(grid)); content.add(wrapper); refresh();
    }

    // ---------------- Adoption queue ----------------
    void queuePage() {
        header("Adoption Queue", isAdmin() ? "First come, first served (FIFO queue)" : "My adoption requests");
        DefaultListModel<String> model = new DefaultListModel<>();
        JList<String> list = new JList<>(model); list.setName("queue.list");
        JPanel south = column();
        if (isAdmin()) {
            int position = 1;
            for (AdoptionRequest r : service.adoptionQueue) model.addElement(position++ + ". " + r);
            if (model.isEmpty()) model.addElement("(queue is empty)");
            JButton approve = white("Approve Front", "queue.approve"), decline = white("Decline Front", "queue.decline");
            approve.addActionListener(e -> processFront(true));
            decline.addActionListener(e -> processFront(false));
            south.add(label("Queue size: " + service.adoptionQueue.size(), BLACK));
            south.add(buttons(approve, decline));
        } else {
            DynamicArray<AdoptionRequest> mine = service.requestsOf(currentUser.email);
            String[] ids = new String[mine.size()];
            for (int i = 0; i < mine.size(); i++) {
                AdoptionRequest r = mine.get(i); ids[i] = r.id;
                int pos = service.queuePosition(r.id);
                model.addElement(r + (pos > 0 ? " | queue position " + pos : "") + (r.note.isEmpty() ? "" : " | " + r.note));
            }
            if (model.isEmpty()) model.addElement("(you have no adoption requests)");
            JButton cancel = white("Cancel Selected", "queue.cancel");
            cancel.addActionListener(e -> {
                int index = list.getSelectedIndex();
                if (index < 0 || index >= ids.length) { message("Select one of your requests."); return; }
                if (!confirm("Cancel request " + ids[index] + "?")) return;
                try { service.cancelRequest(currentUser, ids[index]); message("Request cancelled."); queuePage(); } catch (Exception ex) { error(ex); }
            });
            south.add(buttons(cancel));
        }
        content.add(new JScrollPane(list)); content.add(south, BorderLayout.SOUTH); refresh();
    }

    void processFront(boolean approve) {
        AdoptionRequest front = service.adoptionQueue.peek();
        if (front == null) { message("There are no pending adoption requests."); return; }
        if (!confirm((approve ? "Approve" : "Decline") + " the request at the front of the queue?\n" + front)) return;
        try {
            AdoptionRequest done = approve ? service.approveNext(currentUser) : service.declineNext(currentUser);
            message(done.id + " is now " + done.status + (done.note.isEmpty() ? "." : ": " + done.note));
            queuePage();
        } catch (Exception ex) { error(ex); }
    }

    // ---------------- Rescue reports ----------------
    void reportForm(RescueReport editing) {
        header(editing == null ? "Report Stray" : "Edit Rescue Report", "Information report only; PawLink does not send rescuers");
        JPanel form = column();
        JTextField description = field("report.description"), condition = field("report.condition"), image = field("report.image");
        JComboBox<String> species = combo(Validator.SPECIES, "report.species");
        JComboBox<String> areaBox = areaCombo("report.area");
        if (editing != null) {
            description.setText(editing.description); species.setSelectedItem(editing.species); condition.setText(editing.condition);
            areaBox.setSelectedItem(editing.area); image.setText(editing.imagePath);
        }
        addField(form, "Animal name or short description", description); addField(form, "Species", species);
        addField(form, "Condition (e.g., thin, injured)", condition);
        addField(form, "Area where the animal was last seen", areaBox);
        addField(form, "Photo file path (optional)", image);
        JButton browse = white("Choose Photo", "report.browse");
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) image.setText(chooser.getSelectedFile().getAbsolutePath());
        });
        JButton save = white(editing == null ? "Submit Report" : "Save Changes", "report.save");
        save.addActionListener(e -> {
            try {
                if (editing == null) {
                    RescueReport r = service.submitReport(currentUser, description.getText(), (String) species.getSelectedItem(),
                            condition.getText(), (String) areaBox.getSelectedItem(), image.getText());
                    message("Report submitted: " + r.id + ". It is stored in the report hash table.");
                } else {
                    service.updateReport(currentUser, editing.id, description.getText(), (String) species.getSelectedItem(),
                            condition.getText(), (String) areaBox.getSelectedItem(), image.getText());
                    message("Report updated: " + editing.id);
                }
                reportsList("");
            } catch (Exception ex) { error(ex); }
        });
        form.add(label("<html>For emergencies, contact a veterinarian<br>or local authority directly.</html>", WHITE));
        form.add(buttons(browse, save));
        content.add(scroll(form)); refresh();
    }

    String hashInfo() {
        HashTable<RescueReport> t = service.reports;
        return String.format("Hash table: %d reports | capacity %d | load factor %.2f | rehashes %d | buckets with collisions %d",
                t.size(), t.capacity(), t.loadFactor(), t.rehashCount(), t.collidedBuckets());
    }

    void reportsList(String query) {
        header("Rescue Reports", "Exact report ID uses hash-table lookup; other words use a scan");
        JPanel top = new JPanel(new BorderLayout(5, 5)); top.setBackground(RED);
        JTextField key = field("reports.search"); key.setText(query);
        JButton search = white("Search", "reports.searchButton");
        top.add(key); top.add(search, BorderLayout.EAST);
        DefaultListModel<RescueReport> model = new DefaultListModel<>();
        JList<RescueReport> list = new JList<>(model); list.setName("reports.list");
        JLabel info = label(hashInfo(), BLACK); info.setName("reports.info");
        Runnable filter = () -> {
            model.clear();
            for (RescueReport r : service.searchReports(key.getText())) model.addElement(r);
            info.setText("<html>" + hashInfo() + (model.isEmpty() ? "<br>No matching report found." : "") + "</html>");
        };
        filter.run(); search.addActionListener(e -> filter.run()); key.addActionListener(e -> filter.run());
        JButton add = white("New", "reports.new"), view = white("View", "reports.view"), edit = white("Edit", "reports.edit"),
                delete = white("Delete", "reports.delete"), bucketsButton = white("Show Buckets", "reports.buckets");
        JComboBox<String> status = combo(Validator.REPORT_STATUS, "reports.status");
        JButton setStatus = white("Set Status", "reports.setStatus");
        add.addActionListener(e -> reportForm(null));
        view.addActionListener(e -> {
            RescueReport r = list.getSelectedValue();
            if (r == null) { message("Select a report."); return; }
            message(r + "\nReported by: " + r.reportedBy + "\nPhoto: " + (r.imagePath.isEmpty() ? "None" : r.imagePath)
                    + "\nBucket index: " + service.reports.indexFor(r.id));
        });
        edit.addActionListener(e -> { RescueReport r = list.getSelectedValue(); if (r == null) message("Select a report."); else reportForm(r); });
        delete.addActionListener(e -> {
            RescueReport r = list.getSelectedValue();
            if (r == null) { message("Select a report."); return; }
            if (!confirm("Delete report " + r.id + "?")) { message("Deletion cancelled."); return; }
            try { service.removeReport(currentUser, r.id); message("Report deleted: " + r.id); reportsList(key.getText()); } catch (Exception ex) { error(ex); }
        });
        setStatus.addActionListener(e -> {
            RescueReport r = list.getSelectedValue();
            if (r == null) { message("Select a report."); return; }
            try { service.updateReportStatus(currentUser, r.id, (String) status.getSelectedItem()); reportsList(key.getText()); } catch (Exception ex) { error(ex); }
        });
        bucketsButton.addActionListener(e -> message(hashInfo().replace(" | ", "\n") + "\n\n" + service.reports.bucketView()));
        JPanel south = column();
        south.add(info); south.add(buttons(add, view, edit, delete)); south.add(buttons(status, setStatus, bucketsButton));
        content.add(top, BorderLayout.NORTH); content.add(new JScrollPane(list)); content.add(south, BorderLayout.SOUTH); refresh();
    }

    // ---------------- Graph features ----------------
    void findHelp() {
        header("Find Nearest Help", "Breadth-first search over neighboring areas");
        JPanel form = column();
        DynamicArray<RescueReport> all = service.searchReports("");
        String[] ids = new String[all.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = all.get(i).id + " - " + all.get(i).area;
        JComboBox<String> reportBox = combo(ids, "help.report");
        JComboBox<String> typeBox = combo(Validator.PROVIDER_TYPES, "help.type");
        addField(form, "Rescue report", reportBox); addField(form, "Type of help", typeBox);
        JTextArea result = area(12); result.setEditable(false); result.setName("help.result");
        result.setText(ids.length == 0 ? "There are no rescue reports yet. Submit a report first." : "Choose a report and press Find.");
        JButton find = white("Find", "help.find");
        find.addActionListener(e -> {
            if (reportBox.getSelectedItem() == null) { message("There are no rescue reports to search from."); return; }
            String reportId = ((String) reportBox.getSelectedItem()).split(" - ")[0];
            try {
                HelpResult r = service.findNearestHelp(reportId, (String) typeBox.getSelectedItem());
                StringBuilder sb = new StringBuilder();
                sb.append("Start area: ").append(service.findReport(reportId).area).append('\n');
                sb.append("BFS visited order: ").append(join(r.visitedOrder, ", ")).append("\n\n");
                if (!r.found()) {
                    sb.append("No ").append(typeBox.getSelectedItem()).append(" can be reached from this area through the area links.\n");
                } else {
                    sb.append("Path (").append(r.hops()).append(" link").append(r.hops() == 1 ? "" : "s").append("): ")
                      .append(join(r.path, " -> ")).append("\n\nProviders in ").append(r.path.get(r.path.size() - 1)).append(":\n");
                    for (ServiceProvider p : r.providers) sb.append(" - ").append(p.name).append(" (").append(p.contact).append(")\n");
                }
                sb.append("\nNote: links mean neighboring areas, not road distance or travel time.\nProvider entries are sample data and are not verified.");
                result.setText(sb.toString());
            } catch (Exception ex) { error(ex); }
        });
        form.add(buttons(find));
        content.add(form, BorderLayout.NORTH); content.add(new JScrollPane(result)); refresh();
    }

    void areaNetwork() {
        header("Area Network", "Graph: areas are vertices, neighboring areas are edges");
        JTextArea view = area(9); view.setEditable(false); view.setName("areas.view");
        view.setText(service.areas.adjacencyView() + "\nAreas: " + service.areas.areaCount() + " | Links: " + service.areas.linkCount());
        JPanel form = column();
        JTextField newArea = field("areas.new");
        JComboBox<String> first = areaCombo("areas.first"), second = areaCombo("areas.second");
        JButton add = white("Add Area", "areas.add"), link = white("Link", "areas.link"), unlink = white("Unlink", "areas.unlink"),
                remove = white("Remove First Area", "areas.remove"), bfs = white("BFS from First", "areas.bfs"), path = white("Path First to Second", "areas.path");
        addField(form, "New area name", newArea);
        form.add(buttons(add));
        addField(form, "First area", first); addField(form, "Second area", second);
        form.add(buttons(link, unlink, remove)); form.add(buttons(bfs, path));
        add.addActionListener(e -> { if (!adminOnly("change the area network")) return;
            try { service.addArea(currentUser, newArea.getText()); areaNetwork(); } catch (Exception ex) { error(ex); } });
        link.addActionListener(e -> { if (!adminOnly("change the area network")) return;
            try { service.linkAreas(currentUser, (String) first.getSelectedItem(), (String) second.getSelectedItem()); areaNetwork(); } catch (Exception ex) { error(ex); } });
        unlink.addActionListener(e -> { if (!adminOnly("change the area network")) return;
            try { service.unlinkAreas(currentUser, (String) first.getSelectedItem(), (String) second.getSelectedItem()); areaNetwork(); } catch (Exception ex) { error(ex); } });
        remove.addActionListener(e -> { if (!adminOnly("change the area network")) return;
            if (!confirm("Remove area " + first.getSelectedItem() + " and all its links?")) return;
            try { service.removeArea(currentUser, (String) first.getSelectedItem()); areaNetwork(); } catch (Exception ex) { error(ex); } });
        bfs.addActionListener(e -> {
            try { message("BFS order from " + first.getSelectedItem() + ":\n" + join(service.areas.bfsOrder((String) first.getSelectedItem()), " -> ")); }
            catch (Exception ex) { error(ex); } });
        path.addActionListener(e -> {
            try {
                DynamicArray<String> p = service.areas.shortestPath((String) first.getSelectedItem(), (String) second.getSelectedItem());
                message(p == null ? "No path: these areas are not connected." : "Fewest links (" + (p.size() - 1) + "): " + join(p, " -> "));
            } catch (Exception ex) { error(ex); } });
        content.add(new JScrollPane(view), BorderLayout.NORTH); content.add(scroll(form)); refresh();
    }

    void providersPage() {
        header("Service Providers", "Sample clinics, shelters, and stores (not verified)");
        DefaultListModel<ServiceProvider> model = new DefaultListModel<>();
        for (ServiceProvider p : service.providers) model.addElement(p);
        JList<ServiceProvider> list = new JList<>(model); list.setName("providers.list");
        JPanel form = column();
        JTextField name = field("providers.name"), contact = field("providers.contact");
        JComboBox<String> type = combo(Validator.PROVIDER_TYPES, "providers.type");
        JComboBox<String> areaBox = areaCombo("providers.area");
        addField(form, "Name", name); addField(form, "Type", type); addField(form, "Area", areaBox); addField(form, "Contact", contact);
        JButton add = white("Add Provider", "providers.add");
        add.addActionListener(e -> {
            if (!adminOnly("add service providers")) return;
            try { service.addProvider(currentUser, name.getText(), (String) type.getSelectedItem(), (String) areaBox.getSelectedItem(), contact.getText()); providersPage(); }
            catch (Exception ex) { error(ex); }
        });
        form.add(buttons(add));
        content.add(new JScrollPane(list)); content.add(form, BorderLayout.SOUTH); refresh();
    }

    // ---------------- Lost and found ----------------
    void lostFound() {
        header("Lost & Found", "Matches are suggestions, not confirmed identities");
        DefaultListModel<LostFoundReport> model = new DefaultListModel<>();
        for (LostFoundReport p : service.lostFound) model.addElement(p);
        JList<LostFoundReport> list = new JList<>(model); list.setName("lost.list");
        JButton add = white("New Report", "lost.new"), match = white("Possible Matches", "lost.match");
        add.addActionListener(e -> lostFoundForm());
        match.addActionListener(e -> {
            LostFoundReport p = list.getSelectedValue();
            if (p == null) { message("Select a lost or found report."); return; }
            DynamicArray<LostFoundReport> found = service.matches(p);
            StringBuilder s = new StringBuilder("Possible matches for " + p.id + ":\n");
            if (found.isEmpty()) s.append("No possible matches found.\n");
            for (LostFoundReport other : found) s.append(other).append('\n');
            message(s + "\nPlease check the animal in person before concluding a match.");
        });
        content.add(new JScrollPane(list)); content.add(buttons(add, match), BorderLayout.SOUTH); refresh();
    }

    void lostFoundForm() {
        header("Lost / Found Pet", "Submit details to compare possible matches");
        JPanel form = column();
        JComboBox<String> kind = combo(new String[]{"Lost", "Found"}, "lost.kind");
        JComboBox<String> species = combo(Validator.SPECIES, "lost.species"), size = combo(Validator.SIZES, "lost.size");
        JComboBox<String> areaBox = areaCombo("lost.area");
        JTextField color = field("lost.color"), features = field("lost.features");
        addField(form, "Report type", kind); addField(form, "Species", species); addField(form, "Color", color);
        addField(form, "Area", areaBox); addField(form, "Size", size); addField(form, "Distinguishing characteristics", features);
        JButton submit = white("Submit", "lost.submit");
        submit.addActionListener(e -> {
            try {
                LostFoundReport p = service.addLostFound(currentUser, (String) kind.getSelectedItem(), (String) species.getSelectedItem(),
                        color.getText(), (String) areaBox.getSelectedItem(), (String) size.getSelectedItem(), features.getText());
                message("Report created: " + p.id); lostFound();
            } catch (Exception ex) { error(ex); }
        });
        form.add(buttons(submit));
        content.add(scroll(form)); refresh();
    }

    // ---------------- Community ----------------
    void community() {
        header("Community Feed", "Newest posts first (doubly linked list)");
        DefaultListModel<Post> model = new DefaultListModel<>();
        for (Post p : service.posts) model.addElement(p);
        JList<Post> list = new JList<>(model); list.setName("community.list");
        JTextArea text = area(3); text.setName("community.text");
        JButton add = white("Post", "community.post"), open = white("View / Comment", "community.open");
        add.addActionListener(e -> {
            try { service.addPost(currentUser, text.getText()); community(); } catch (Exception ex) { error(ex); }
        });
        open.addActionListener(e -> { Post p = list.getSelectedValue(); if (p == null) message("Select a post."); else postDetails(p); });
        JPanel south = column();
        addField(south, "Write a post", new JScrollPane(text));
        south.add(buttons(add, open));
        content.add(new JScrollPane(list)); content.add(south, BorderLayout.SOUTH); refresh();
    }

    void postDetails(Post p) {
        header("Community Post", p.id);
        JTextArea text = area(12); text.setEditable(false); text.setName("post.text");
        StringBuilder sb = new StringBuilder(p.author + ": " + p.text + "\n\nComments (oldest first):\n");
        if (p.comments.isEmpty()) sb.append("(no comments yet)\n");
        for (Comment c : p.comments) sb.append("- ").append(c).append('\n');
        text.setText(sb.toString());
        JTextField comment = field("post.comment");
        JButton add = white("Add Comment", "post.addComment"), back = white("Back to Feed", "post.back");
        add.addActionListener(e -> { try { service.addComment(currentUser, p, comment.getText()); postDetails(p); } catch (Exception ex) { error(ex); } });
        back.addActionListener(e -> community());
        JPanel south = column();
        addField(south, "Your comment", comment);
        south.add(buttons(add, back));
        content.add(new JScrollPane(text)); content.add(south, BorderLayout.SOUTH); refresh();
    }

    // ---------------- Notifications ----------------
    void notifications() {
        header("Notifications", "Newest first; " + service.unreadCount() + " unread");
        DefaultListModel<Notification> model = new DefaultListModel<>();
        for (Notification n : service.notifications) model.addElement(n);
        JList<Notification> list = new JList<>(model); list.setName("notifications.list");
        JButton read = white("Mark Selected Read", "notifications.read"), all = white("Mark All Read", "notifications.all");
        read.addActionListener(e -> { try { service.markRead(list.getSelectedValue()); notifications(); } catch (Exception ex) { error(ex); } });
        all.addActionListener(e -> { service.markAllRead(); notifications(); });
        content.add(new JScrollPane(list)); content.add(buttons(read, all), BorderLayout.SOUTH); refresh();
    }

    // ---------------- Program entry point ----------------
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--test")) { System.exit(PawLinkTests.run(args.length > 1 ? args[1] : null)); }
        if (args.length > 0 && args[0].equals("--bench")) { PawLinkBenchmark.run(args.length > 1 ? args[1] : null); return; }
        if (args.length > 1 && args[0].equals("--screens")) { PawLinkTests.screenshots(args[1]); System.exit(0); }
        SwingUtilities.invokeLater(() -> {
            PawLinkService service = new PawLinkService();
            service.loadSampleData();
            new PawLink(service, new SwingUi()).setVisible(true);
        });
    }
}

// =====================================================================================
// SECTION 5: AUTOMATED TESTS AND BENCHMARKS
// =====================================================================================

/** Message recorder used by GUI tests instead of real pop-up windows. */
class RecordingUi implements Ui {
    String lastInfo = "", lastError = "";
    boolean confirmAnswer = true;
    public void info(Component p, String m) { lastInfo = m; }
    public void error(Component p, String m) { lastError = m; }
    public boolean confirm(Component p, String m) { return confirmAnswer; }
    void clear() { lastInfo = ""; lastError = ""; }
}

class PawLinkTests {
    interface Body { String run() throws Exception; }

    private static final DynamicArray<String[]> results = new DynamicArray<>();
    private static int passed, failed, notExecuted;

    static void check(boolean condition, String messageIfFalse) { if (!condition) throw new AssertionError(messageIfFalse); }

    static void test(String id, String type, String level, String feature, String input, String expected, Body body) {
        String actual, status;
        try {
            actual = body.run();
            status = "Passed"; passed++;
        } catch (Throwable t) {
            actual = "FAILED: " + t.getMessage();
            status = "Failed"; failed++;
        }
        results.add(new String[]{id, type, level, feature, input, expected, actual, status});
        System.out.printf("%-6s %-8s %-38s %s%n", id, status, feature, actual);
    }

    static void notRun(String id, String type, String level, String feature, String input, String expected, String reason) {
        notExecuted++;
        results.add(new String[]{id, type, level, feature, input, expected, reason, "Not Executed"});
        System.out.printf("%-6s %-8s %-38s %s%n", id, "NotRun", feature, reason);
    }

    static String expectError(Runnable action) {
        try { action.run(); } catch (IllegalArgumentException | IllegalStateException ex) { return ex.getMessage(); }
        throw new AssertionError("No error was raised.");
    }

    static String names(DynamicArray<Animal> list) { StringBuilder sb = new StringBuilder(); for (Animal a : list) { if (sb.length() > 0) sb.append(", "); sb.append(a.name); } return sb.toString(); }

    static PawLinkService fresh() { PawLinkService s = new PawLinkService(); s.loadSampleData(); return s; }

    static Account admin(PawLinkService s) { return s.accounts.get("admin@pawlink.local"); }
    static Account user(PawLinkService s) { return s.accounts.get("user01@pawlink.local"); }

    static int run(String csvPath) throws Exception {
        System.out.println("PawLink automated tests - Java " + System.getProperty("java.version") + " on " + System.getProperty("os.name"));
        serviceAndUnitTests();
        if (GraphicsEnvironment.isHeadless()) guiNotRun(); else guiTests();
        System.out.printf("%nSUMMARY: %d passed, %d failed, %d not executed, %d total%n", passed, failed, notExecuted, results.size());
        if (csvPath != null) {
            try (PrintWriter w = new PrintWriter(new FileWriter(csvPath, StandardCharsets.UTF_8))) {
                w.println("id\ttype\tlevel\tfeature\tinput\texpected\tactual\tstatus");
                for (String[] r : results) w.println(String.join("\t", r));
            }
        }
        return failed == 0 ? 0 : 1;
    }

    // ---------------- Service-level and unit tests ----------------
    static void serviceAndUnitTests() {
        // ---- Accounts ----
        test("TC-01", "Normal", "Service", "Register a new account", "Name Ana Cruz, ana@test.com, password secret1 twice",
                "Account is stored in the account hash table", () -> {
            PawLinkService s = fresh(); int before = s.accounts.size();
            Account a = s.register("Ana Cruz", "ana@test.com", "secret1", "secret1", Role.COMMUNITY_USER);
            check(s.accounts.size() == before + 1 && s.accounts.get("ana@test.com") == a, "account not stored");
            check(!a.passwordHash.contains("secret1"), "password stored as plain text");
            return "Account stored (accounts " + before + " -> " + s.accounts.size() + "); only a salted SHA-256 hash is kept";
        });
        test("TC-02", "Invalid", "Service", "Duplicate registration", "Register user01@pawlink.local again",
                "Error: account already exists; count unchanged", () -> {
            PawLinkService s = fresh(); int before = s.accounts.size();
            String msg = expectError(() -> s.register("Copy", "USER01@pawlink.local", "abcdef", "abcdef", Role.COMMUNITY_USER));
            check(s.accounts.size() == before, "count changed");
            return "Rejected: \"" + msg + "\"; accounts stayed " + before;
        });
        test("TC-03", "Normal", "Service", "Log in with correct password", "admin@pawlink.local / admin123",
                "Login succeeds and returns the admin account", () -> {
            PawLinkService s = fresh(); Account a = s.login("admin@pawlink.local", "admin123");
            check(a.isAdmin(), "not admin");
            return "Login succeeded as " + a.role.label();
        });
        test("TC-04", "Invalid", "Service", "Log in with wrong password or unknown email", "admin@pawlink.local / wrong1; nobody@test.com / admin123",
                "Error: incorrect email or password (both cases)", () -> {
            PawLinkService s = fresh();
            String m1 = expectError(() -> s.login("admin@pawlink.local", "wrong1"));
            String m2 = expectError(() -> s.login("nobody@test.com", "admin123"));
            check(m1.equals(m2), "different messages");
            return "Both rejected with \"" + m1 + "\"";
        });
        test("TC-05", "Invalid", "Service", "Invalid email and short password", "email \"ana.test.com\"; password \"12345\"",
                "Error messages for email format and password length", () -> {
            PawLinkService s = fresh();
            String m1 = expectError(() -> s.register("Ana", "ana.test.com", "secret1", "secret1", Role.COMMUNITY_USER));
            String m2 = expectError(() -> s.register("Ana", "ana@test.com", "12345", "12345", Role.COMMUNITY_USER));
            return "\"" + m1 + "\" / \"" + m2 + "\"";
        });
        // ---- Animals ----
        test("TC-06", "Normal", "Service", "Add animal profile (admin)", "Name Luna, Cat, age 3, area Bata, Available",
                "Animal stored with a new ID and can be found by search", () -> {
            PawLinkService s = fresh(); int before = s.animals.size();
            Animal a = s.addAnimal(admin(s), "Luna", "Cat", "3", "Puspin", "Bata", "Shy", "Available", "");
            check(s.animals.size() == before + 1 && s.searchAnimals("luna", false).size() == 1, "not stored");
            return "Stored as " + a.id + "; animals " + before + " -> " + s.animals.size() + "; search found 1";
        });
        test("TC-07", "Invalid", "Service", "Community user tries to add an animal", "user01 adds Luna",
                "Error: only an administrator can do this", () -> {
            PawLinkService s = fresh(); int before = s.animals.size();
            String m = expectError(() -> s.addAnimal(user(s), "Luna", "Cat", "3", "", "Bata", "", "Available", ""));
            check(s.animals.size() == before, "added anyway");
            return "Rejected: \"" + m + "\"";
        });
        test("TC-08", "Invalid", "Service", "Missing animal name", "Name blank",
                "Error: Animal name is required; nothing added", () -> {
            PawLinkService s = fresh(); int before = s.animals.size();
            String m = expectError(() -> s.addAnimal(admin(s), "  ", "Cat", "3", "", "Bata", "", "Available", ""));
            check(s.animals.size() == before, "added anyway");
            return "Rejected: \"" + m + "\"";
        });
        test("TC-09", "Boundary", "Service", "Minimum and maximum age", "Age 0 and age 30",
                "Both accepted", () -> {
            PawLinkService s = fresh();
            Animal a = s.addAnimal(admin(s), "Pup", "Dog", "0", "", "Bata", "", "Available", "");
            Animal b = s.addAnimal(admin(s), "Senior", "Dog", "30", "", "Bata", "", "Available", "");
            return "Accepted ages " + a.age + " and " + b.age;
        });
        test("TC-10", "Boundary", "Service", "Out-of-range and non-numeric age", "Age -1, 31, \"two\"",
                "All three rejected", () -> {
            PawLinkService s = fresh();
            String m = expectError(() -> s.addAnimal(admin(s), "X", "Dog", "-1", "", "Bata", "", "Available", ""));
            expectError(() -> s.addAnimal(admin(s), "X", "Dog", "31", "", "Bata", "", "Available", ""));
            expectError(() -> s.addAnimal(admin(s), "X", "Dog", "two", "", "Bata", "", "Available", ""));
            return "All rejected: \"" + m + "\"";
        });
        test("TC-11", "Invalid", "Service", "Duplicate animal ID", "Insert a second animal with ID A0001",
                "Error: duplicate ID; count unchanged", () -> {
            PawLinkService s = fresh(); int before = s.animals.size();
            String m = expectError(() -> s.insertAnimal(new Animal("A0001", "Max", "Dog", 2, "", "Alijis", "", "Available", "", "x")));
            check(s.animals.size() == before, "count changed");
            Animal twin = s.addAnimal(admin(s), "Max", "Dog", "2", "Aspin", "Alijis", "Same name, different dog", "Available", "");
            return "Rejected: \"" + m + "\". A different dog also named Max was accepted as " + twin.id;
        });
        test("TC-12", "Normal", "Service", "Search existing and missing animal", "Search \"milo\" and \"zebra\"",
                "1 result for milo, 0 for zebra", () -> {
            PawLinkService s = fresh();
            int a = s.searchAnimals("milo", false).size(), b = s.searchAnimals("zebra", false).size();
            check(a == 1 && b == 0, a + "/" + b);
            return "milo: " + a + " result; zebra: " + b + " results";
        });
        test("TC-13", "Normal", "Service", "Delete animal removes its pending requests only", "2 requests for Max, 1 for Milo; delete Max",
                "Max removed; its 2 requests closed; Milo's request stays in the queue", () -> {
            PawLinkService s = fresh();
            Account other = s.register("Ben", "ben@test.com", "secret1", "secret1", Role.COMMUNITY_USER);
            s.requestAdoption(user(s), "A0001", "0917-111-1111");
            s.requestAdoption(other, "A0001", "0917-222-2222");
            AdoptionRequest milo = s.requestAdoption(user(s), "A0002", "0917-111-1111");
            s.removeAnimal(admin(s), "A0001");
            check(s.findAnimal("A0001") == null && s.adoptionQueue.size() == 1 && s.adoptionQueue.peek() == milo, "wrong queue state");
            return "Max deleted; queue 3 -> 1; remaining request " + milo.id + " (Milo)";
        });
        test("TC-14", "Normal", "Service", "Adopted status cannot be reversed", "Approve Max, then edit Max to Available",
                "Error; status stays Adopted", () -> {
            PawLinkService s = fresh();
            s.requestAdoption(user(s), "A0001", "0917-111-1111"); s.approveNext(admin(s));
            String m = expectError(() -> s.updateAnimal(admin(s), "A0001", "Max", "Dog", "2", "Aspin", "Alijis", "", "Available", ""));
            check(s.findAnimal("A0001").status.equals("Adopted"), "status changed");
            return "Rejected: \"" + m + "\"";
        });
        // ---- Dynamic array ----
        test("TC-15", "Boundary", "Unit", "Dynamic array resizing", "Add 1,000 items to a DynamicArray (start capacity 4)",
                "Capacity doubles 4->8->...->1024; all items readable in order", () -> {
            DynamicArray<Integer> d = new DynamicArray<>();
            int[] caps = new int[12]; int c = 0; caps[c++] = d.capacity();
            for (int i = 0; i < 1000; i++) { int before = d.capacity(); d.add(i); if (d.capacity() != before) caps[c++] = d.capacity(); }
            for (int i = 0; i < 1000; i++) check(d.get(i) == i, "wrong item at " + i);
            StringBuilder sb = new StringBuilder(); for (int i = 0; i < c; i++) { if (i > 0) sb.append("->"); sb.append(caps[i]); }
            return "size " + d.size() + ", " + d.resizeCount() + " resizes (" + sb + "); all 1,000 items correct";
        });
        test("TC-16", "Operation", "Unit", "Dynamic array remove and bad index", "Remove index 0 of [a,b,c]; get(5)",
                "[b,c] remains; get(5) raises an index error", () -> {
            DynamicArray<String> d = new DynamicArray<>(); d.add("a"); d.add("b"); d.add("c");
            d.removeAt(0);
            check(d.size() == 2 && d.get(0).equals("b") && d.get(1).equals("c"), "shift failed");
            try { d.get(5); throw new AssertionError("no error"); } catch (IndexOutOfBoundsException ex) { return "[b, c] after removal; get(5): " + ex.getMessage(); }
        });
        // ---- Doubly linked list ----
        test("TC-17", "Operation", "Unit", "Doubly linked list insert/remove at front, middle, end", "addLast 1,2,3; addFirst 0; remove 2; removeFirst",
                "Forward [1,3], backward [3,1]", () -> {
            DoublyLinkedList<Integer> l = new DoublyLinkedList<>();
            l.addLast(1); l.addLast(2); l.addLast(3); l.addFirst(0); l.remove(2); l.removeFirst();
            StringBuilder f = new StringBuilder(), b = new StringBuilder();
            for (int x : l) f.append(x); for (int x : l.backward()) b.append(x);
            check(f.toString().equals("13") && b.toString().equals("31"), f + "/" + b);
            return "Forward [1,3], backward [3,1], size " + l.size();
        });
        // ---- Rescue reports and hash table ----
        test("TC-18", "Normal", "Service", "Submit rescue report", "Description \"Black cat\", Cat, condition \"Injured leg\", area Bata",
                "Report stored in the hash table and found by its ID", () -> {
            PawLinkService s = fresh(); int before = s.reports.size();
            RescueReport r = s.submitReport(user(s), "Black cat", "Cat", "Injured leg", "Bata", "");
            check(s.findReport(r.id) == r && s.reports.size() == before + 1, "not stored");
            return "Stored as " + r.id + " in bucket " + s.reports.indexFor(r.id) + "; hash-table size " + s.reports.size();
        });
        test("TC-19", "Invalid", "Service", "Missing rescue report details", "Condition blank; area not in list",
                "Error messages; nothing stored", () -> {
            PawLinkService s = fresh(); int before = s.reports.size();
            String m1 = expectError(() -> s.submitReport(user(s), "Dog", "Dog", " ", "Bata", ""));
            String m2 = expectError(() -> s.submitReport(user(s), "Dog", "Dog", "Thin", "Mars", ""));
            check(s.reports.size() == before, "stored anyway");
            return "\"" + m1 + "\" / \"" + m2 + "\"";
        });
        test("TC-20", "Invalid", "Service", "Duplicate rescue report ID", "Insert another report with ID R0001",
                "Error; original R0001 kept", () -> {
            PawLinkService s = fresh(); RescueReport original = s.findReport("R0001");
            String m = expectError(() -> s.insertReport(new RescueReport("R0001", "Fake", "Dog", "x", "Bata", "", "x")));
            check(s.findReport("R0001") == original, "replaced");
            return "Rejected: \"" + m + "\"; original kept";
        });
        test("TC-21", "Normal", "Service", "Search reports by ID and by word", "Search \"r0001\" and \"market\" and \"zzz\"",
                "ID uses hash lookup (1 result); word scan finds 1; zzz finds 0", () -> {
            PawLinkService s = fresh();
            int a = s.searchReports("r0001").size(), b = s.searchReports("market").size(), c = s.searchReports("zzz").size();
            check(a == 1 && b == 1 && c == 0, a + "/" + b + "/" + c);
            return "r0001: " + a + ", market: " + b + ", zzz: " + c;
        });
        test("TC-22", "Invalid", "Service", "Change someone else's report", "Ben edits R0001 owned by user01",
                "Error: you can only change your own reports; admin can", () -> {
            PawLinkService s = fresh();
            Account ben = s.register("Ben", "ben@test.com", "secret1", "secret1", Role.COMMUNITY_USER);
            String m = expectError(() -> s.removeReport(ben, "R0001"));
            s.updateReportStatus(admin(s), "R0001", "Being Helped");
            return "Ben rejected: \"" + m + "\"; admin set status to " + s.findReport("R0001").status;
        });
        test("TC-23", "Operation", "Unit", "Hash collisions (separate chaining)", "Find two keys with the same bucket index at capacity 10; insert both",
                "Both stored in one chain and both retrievable", () -> {
            HashTable<String> t = new HashTable<>();
            String first = "R0001", second = null;
            for (int i = 2; i < 500 && second == null; i++) {
                String k = String.format("R%04d", i);
                if (t.indexFor(k) == t.indexFor(first)) second = k;
            }
            check(second != null, "no collision found");
            t.put(first, "one"); t.put(second, "two");
            check(t.chainLength(t.indexFor(first)) == 2 && t.get(first).equals("one") && t.get(second).equals("two"), "chain wrong");
            return first + " and " + second + " both map to bucket " + t.indexFor(first) + "; chain length 2; both found";
        });
        test("TC-24", "Boundary", "Unit", "Load factor and rehashing", "Insert R0001..R0016 into a new table (capacity 10, limit 0.75)",
                "Rehash before the 8th key (10->20) and before the 16th key (20->40); all keys still found", () -> {
            HashTable<Integer> t = new HashTable<>();
            StringBuilder log = new StringBuilder();
            for (int i = 1; i <= 16; i++) {
                int capBefore = t.capacity();
                t.put(String.format("R%04d", i), i);
                if (t.capacity() != capBefore) log.append("key ").append(i).append(": ").append(capBefore).append("->").append(t.capacity()).append("; ");
            }
            for (int i = 1; i <= 16; i++) check(t.get(String.format("R%04d", i)) == i, "lost key " + i);
            check(t.size() == 16 && t.rehashCount() == 2 && t.capacity() == 40, "size/cap " + t.size() + "/" + t.capacity());
            return log + "size 16, load factor " + String.format("%.2f", t.loadFactor()) + ", all 16 keys found";
        });
        test("TC-25", "Operation", "Unit", "Delete first, middle, and last node of a chain", "Three colliding keys in one bucket; delete each position",
                "Correct key removed each time; size decreases by 1; others still found", () -> {
            HashTable<String> t = new HashTable<>(1000);   // large table so only the chosen keys share a bucket
            DynamicArray<String> same = new DynamicArray<>();
            String base = "K0"; int target = t.indexFor(base); same.add(base);
            for (int i = 1; same.size() < 3 && i < 200000; i++) { String k = "K" + i; if (t.indexFor(k) == target) same.add(k); }
            check(same.size() == 3, "could not build chain");
            for (String k : same) t.put(k, k);
            // chain order is newest first: same[2] (head) -> same[1] (middle) -> same[0] (last)
            check(t.remove(same.get(1)).equals(same.get(1)) && t.size() == 2, "middle");
            check(t.remove(same.get(0)).equals(same.get(0)) && t.size() == 1, "last");
            check(t.remove(same.get(2)).equals(same.get(2)) && t.size() == 0, "first");
            check(t.remove("missing") == null && t.size() == 0, "missing");
            return "Chain " + same.get(2) + "->" + same.get(1) + "->" + same.get(0) + ": middle, last, first removed; size 3->0; missing key changed nothing";
        });
        test("TC-26", "Boundary", "Unit", "Duplicate key after rehash; update", "Insert 10 keys (forces rehash), insert R0003 again, update R0005",
                "Duplicate rejected; only R0005 changed; size stays 10", () -> {
            HashTable<String> t = new HashTable<>();
            for (int i = 1; i <= 10; i++) t.put(String.format("R%04d", i), "v" + i);
            boolean dup = t.put("R0003", "new");
            t.update("R0005", "changed");
            check(!dup && t.size() == 10 && t.get("R0003").equals("v3") && t.get("R0005").equals("changed") && t.get("R0004").equals("v4"), "wrong");
            return "Duplicate rejected after " + t.rehashCount() + " rehash(es); R0005 updated; size 10";
        });
        // ---- Adoption queue ----
        test("TC-27", "Normal", "Service", "Submit adoption request", "user01 requests Milo with contact 0917-111-1111",
                "Request added to the rear of the FIFO queue", () -> {
            PawLinkService s = fresh();
            AdoptionRequest r = s.requestAdoption(user(s), "A0002", "0917-111-1111");
            check(s.adoptionQueue.size() == 1 && s.queuePosition(r.id) == 1, "not queued");
            return r.id + " queued at position 1";
        });
        test("TC-28", "Invalid", "Service", "Duplicate and invalid adoption requests", "Same user requests Milo twice; contact \"123\"",
                "Second request rejected; short contact rejected", () -> {
            PawLinkService s = fresh();
            s.requestAdoption(user(s), "A0002", "0917-111-1111");
            String m1 = expectError(() -> s.requestAdoption(user(s), "A0002", "0917-111-1111"));
            String m2 = expectError(() -> s.requestAdoption(user(s), "A0001", "123"));
            check(s.adoptionQueue.size() == 1, "size " + s.adoptionQueue.size());
            return "\"" + m1 + "\" / \"" + m2 + "\"; queue size 1";
        });
        test("TC-29", "Operation", "Service", "First come, first served order", "Requests submitted in order: Ben-Max, user01-Milo, Cara-Bantay; approve 3 times",
                "Processed in the same order Ben, user01, Cara", () -> {
            PawLinkService s = fresh();
            Account ben = s.register("Ben", "ben@test.com", "secret1", "secret1", Role.COMMUNITY_USER);
            Account cara = s.register("Cara", "cara@test.com", "secret1", "secret1", Role.COMMUNITY_USER);
            s.requestAdoption(ben, "A0001", "0917-222-2222");
            s.requestAdoption(user(s), "A0002", "0917-111-1111");
            s.requestAdoption(cara, "A0003", "0917-333-3333");
            String order = s.approveNext(admin(s)).requesterName + ", " + s.approveNext(admin(s)).requesterName + ", " + s.approveNext(admin(s)).requesterName;
            check(order.equals("Ben, Sample Community User, Cara"), order);
            return "Processing order: " + order;
        });
        test("TC-30", "Boundary", "Service", "Process an empty queue", "Approve front when no request is pending",
                "Error: there are no pending adoption requests", () -> {
            PawLinkService s = fresh();
            return "\"" + expectError(() -> s.approveNext(admin(s))) + "\"";
        });
        test("TC-31", "Operation", "Service", "Approval closes other requests for the same animal", "Queue: Ben-Max, user01-Milo, Cara-Max; approve front",
                "Max becomes Adopted; Cara's request closed; user01-Milo stays", () -> {
            PawLinkService s = fresh();
            Account ben = s.register("Ben", "ben@test.com", "secret1", "secret1", Role.COMMUNITY_USER);
            Account cara = s.register("Cara", "cara@test.com", "secret1", "secret1", Role.COMMUNITY_USER);
            s.requestAdoption(ben, "A0001", "0917-222-2222");
            AdoptionRequest milo = s.requestAdoption(user(s), "A0002", "0917-111-1111");
            AdoptionRequest caraMax = s.requestAdoption(cara, "A0001", "0917-333-3333");
            s.approveNext(admin(s));
            check(s.findAnimal("A0001").status.equals("Adopted") && s.adoptionQueue.size() == 1 && s.adoptionQueue.peek() == milo
                    && caraMax.status.equals("Closed"), "state wrong");
            return "Before: queue 3, Max Available. After: Max Adopted, queue 1 (" + milo.id + "), " + caraMax.id + " Closed";
        });
        test("TC-32", "Operation", "Unit", "Queue empty removal and removeIf order", "dequeue on empty; enqueue 1..5, remove even numbers",
                "Empty dequeue raises error; remaining order 1,3,5", () -> {
            LinkedQueue<Integer> q = new LinkedQueue<>();
            String m = expectError(q::dequeue);
            for (int i = 1; i <= 5; i++) q.enqueue(i);
            q.removeIf(x -> x % 2 == 0); q.enqueue(6);
            StringBuilder sb = new StringBuilder(); while (!q.isEmpty()) sb.append(q.dequeue());
            check(sb.toString().equals("1356"), sb.toString());
            return "\"" + m + "\"; after removal and enqueue 6: " + sb;
        });
        test("TC-33", "Normal", "Service", "Cancel own adoption request", "user01 cancels a pending request",
                "Request removed from queue; status Cancelled", () -> {
            PawLinkService s = fresh();
            AdoptionRequest r = s.requestAdoption(user(s), "A0002", "0917-111-1111");
            s.cancelRequest(user(s), r.id);
            check(s.adoptionQueue.isEmpty() && r.status.equals("Cancelled"), "not cancelled");
            return r.id + " cancelled; queue empty";
        });
        // ---- Stack ----
        test("TC-34", "Operation", "Service", "Recently viewed stack navigation", "View Max, Milo, Milo again, Bantay; pop twice; pop again",
                "Pop gives Milo then Max; repeated view not pushed twice; then empty (null)", () -> {
            PawLinkService s = fresh();
            s.viewAnimal("A0001"); s.viewAnimal("A0002"); s.viewAnimal("A0002"); s.viewAnimal("A0003");
            int size = s.viewHistory.size();
            String a = s.previousAnimal().name, b = s.previousAnimal().name;
            Animal c = s.previousAnimal();
            check(size == 2 && a.equals("Milo") && b.equals("Max") && c == null, size + a + b);
            return "Stack size " + size + "; pops: " + a + ", " + b + ", then empty";
        });
        test("TC-35", "Operation", "Service", "Deleted animal removed from history", "View Max then Milo; delete Max; pop",
                "Pop returns null (Max is not shown)", () -> {
            PawLinkService s = fresh();
            s.viewAnimal("A0001"); s.viewAnimal("A0002"); s.removeAnimal(admin(s), "A0001");
            check(s.viewHistory.isEmpty() && s.previousAnimal() == null, "stale history");
            return "History emptied after delete; pop returned nothing";
        });
        // ---- Graph ----
        test("TC-36", "Operation", "Unit", "Add areas and links with validation", "Add \"Bata\" again; link Bata-Bata; link Alijis-Taculing again; link to \"Mars\"",
                "All four rejected with clear messages", () -> {
            AreaGraph g = fresh().areas;
            String m1 = expectError(() -> g.addArea("bata"));
            String m2 = expectError(() -> g.addLink("Bata", "Bata"));
            String m3 = expectError(() -> g.addLink("Alijis", "Taculing"));
            String m4 = expectError(() -> g.addLink("Alijis", "Mars"));
            expectError(() -> g.addArea("  "));
            return "\"" + m1 + "\" / \"" + m2 + "\" / \"" + m3 + "\" / \"" + m4 + "\"";
        });
        test("TC-37", "Operation", "Unit", "Undirected link stored both ways; unlink", "Link Bata-Granada; check both lists; unlink",
                "Both neighbor lists contain each other, then neither does", () -> {
            AreaGraph g = fresh().areas; int before = g.linkCount();
            g.addLink("Bata", "Granada");
            boolean both = g.isLinked("Bata", "Granada") && g.isLinked("Granada", "Bata");
            g.removeLink("Granada", "Bata");
            check(both && !g.isLinked("Bata", "Granada") && !g.isLinked("Granada", "Bata") && g.linkCount() == before, "inconsistent");
            return "Linked both ways, then unlinked both ways; links " + before + " -> " + (before + 1) + " -> " + g.linkCount();
        });
        test("TC-38", "Operation", "Unit", "Breadth-first traversal order", "BFS from Alijis on the sample network",
                "Alijis, Taculing, Tangub, Villamonte, Singcang-Airport, Mandalagan, Bata (Granada not reached)", () -> {
            String order = PawLink.join(fresh().areas.bfsOrder("Alijis"), ", ");
            check(order.equals("Alijis, Taculing, Tangub, Villamonte, Singcang-Airport, Mandalagan, Bata"), order);
            return order;
        });
        test("TC-39", "Operation", "Unit", "Fewest-links path and disconnected area", "Path Alijis->Bata; path Alijis->Granada; path from \"Mars\"",
                "Alijis->Taculing->Villamonte->Mandalagan->Bata (4 links); Granada: no path; Mars: error", () -> {
            AreaGraph g = fresh().areas;
            String p = PawLink.join(g.shortestPath("Alijis", "Bata"), "->");
            DynamicArray<String> none = g.shortestPath("Alijis", "Granada");
            String m = expectError(() -> g.shortestPath("Mars", "Bata"));
            check(p.equals("Alijis->Taculing->Villamonte->Mandalagan->Bata") && none == null, p);
            return p + "; Granada: no path; \"" + m + "\"";
        });
        test("TC-40", "Normal", "Service", "Find nearest veterinary clinic for a real report", "Report R0001 (area Alijis), type Veterinary Clinic",
                "Path Alijis->Tangub (1 link); Sample Veterinary Clinic B", () -> {
            PawLinkService s = fresh();
            HelpResult r = s.findNearestHelp("R0001", "Veterinary Clinic");
            check(r.found() && r.hops() == 1 && r.providers.get(0).name.equals("Sample Veterinary Clinic B"), "wrong");
            return PawLink.join(r.path, "->") + " (" + r.hops() + " link); " + r.providers.get(0).name;
        });
        test("TC-41", "Boundary", "Service", "No help reachable from a disconnected area", "New report in Granada; find Animal Shelter",
                "Not found message; visited only Granada", () -> {
            PawLinkService s = fresh();
            RescueReport r = s.submitReport(user(s), "Cat", "Cat", "Healthy", "Granada", "");
            HelpResult h = s.findNearestHelp(r.id, "Animal Shelter");
            check(!h.found() && h.visitedOrder.size() == 1, "found");
            return "Not found; visited: " + PawLink.join(h.visitedOrder, ", ");
        });
        test("TC-42", "Invalid", "Service", "Remove an area that records still use", "Admin removes Alijis (used by Max and R0001); removes new empty area",
                "Alijis refused; empty area removed with its links", () -> {
            PawLinkService s = fresh();
            String m = expectError(() -> s.removeArea(admin(s), "Alijis"));
            s.addArea(admin(s), "Bago"); s.linkAreas(admin(s), "Bago", "Bata");
            s.removeArea(admin(s), "Bago");
            check(!s.areas.hasArea("Bago") && !PawLink.join(s.areas.neighbors("Bata"), ",").contains("Bago"), "stale link");
            return "\"" + m + "\"; Bago removed and Bata's list no longer has it";
        });
        // ---- Lost & found, community, notifications ----
        test("TC-43", "Normal", "Service", "Lost and found possible match", "Lost: Dog, brown, Bata, Medium, \"white spot\"; Found: Dog, Brown, Bata, Large, \"collar\"",
                "Found report listed as possible match (color + area = 2 details)", () -> {
            PawLinkService s = fresh();
            LostFoundReport lost = s.addLostFound(user(s), "Lost", "Dog", "brown", "Bata", "Medium", "white spot");
            LostFoundReport found = s.addLostFound(user(s), "Found", "Dog", "Brown", "Bata", "Large", "collar");
            s.addLostFound(user(s), "Found", "Cat", "Brown", "Bata", "Medium", "white spot");
            DynamicArray<LostFoundReport> m = s.matches(lost);
            check(m.size() == 1 && m.get(0) == found, "matches " + m.size());
            return "1 possible match: " + found.id + " (the cat report was skipped because species differ)";
        });
        test("TC-44", "Normal", "Service", "Community posts and comments order", "Post A, then Post B; comment 1 and 2 on A",
                "Feed shows B before A; A's comments in order 1, 2", () -> {
            PawLinkService s = fresh();
            Post a = s.addPost(user(s), "Post A"); Post b = s.addPost(user(s), "Post B");
            s.addComment(admin(s), a, "first"); s.addComment(user(s), a, "second");
            check(s.posts.getFirst() == b && s.posts.getLast() == a && a.comments.getFirst().text.equals("first")
                    && a.comments.getLast().text.equals("second") && b.comments.isEmpty(), "order");
            return "Feed: " + s.posts.getFirst().text + ", " + s.posts.getLast().text + "; comments on A: first, second; B has 0";
        });
        test("TC-45", "Normal", "Service", "Notifications generated, ordered, and marked read", "Add animal, then submit report; mark first read; mark all read",
                "Newest first; unread 2 -> 1 -> 0", () -> {
            PawLinkService s = fresh();
            s.addAnimal(admin(s), "Luna", "Cat", "3", "", "Bata", "", "Available", "");
            s.submitReport(user(s), "Dog", "Dog", "Thin", "Bata", "");
            String newest = s.notifications.getFirst().type;
            int u1 = s.unreadCount(); s.markRead(s.notifications.getFirst()); int u2 = s.unreadCount(); s.markAllRead();
            check(newest.equals("Rescue") && u1 == 2 && u2 == 1 && s.unreadCount() == 0, "wrong");
            return "Newest type " + newest + "; unread " + u1 + " -> " + u2 + " -> " + s.unreadCount();
        });
        test("TC-46", "Invalid", "Service", "Photo path that does not exist", "Photo path C:/nothing/here.jpg",
                "Error: the selected photo file does not exist", () -> {
            PawLinkService s = fresh();
            return "\"" + expectError(() -> s.addAnimal(admin(s), "Luna", "Cat", "3", "", "Bata", "", "Available", "C:/nothing/here.jpg")) + "\"";
        });

        // ---- Final Term: sorting, binary search, prefix tree ----
        test("TC-66", "Operation", "Unit", "Merge sort on random, sorted, reversed, duplicate, empty, and one-item inputs", "Sort integer lists of 1,000 items in each order; sort [] and [7]",
                "Every list ends in ascending order; empty and one-item lists unchanged", () -> {
            Random r = new Random(3);
            String[] kinds = {"random", "sorted", "reversed", "duplicates"};
            StringBuilder sb = new StringBuilder();
            for (String kind : kinds) {
                DynamicArray<Integer> d = new DynamicArray<>();
                for (int i = 0; i < 1000; i++) d.add(kind.equals("random") ? r.nextInt(100000) : kind.equals("sorted") ? i : kind.equals("reversed") ? 1000 - i : r.nextInt(5));
                Sorting.mergeSort(d, Integer::compare);
                for (int i = 1; i < d.size(); i++) check(d.get(i - 1) <= d.get(i), kind + " not sorted at " + i);
                sb.append(kind).append(' ').append(Sorting.comparisons).append(" comparisons; ");
            }
            DynamicArray<Integer> empty = new DynamicArray<>(); Sorting.mergeSort(empty, Integer::compare);
            DynamicArray<Integer> one = new DynamicArray<>(); one.add(7); Sorting.mergeSort(one, Integer::compare);
            check(empty.size() == 0 && one.get(0) == 7, "small cases");
            return "All sorted. " + sb + "[] and [7] unchanged";
        });
        test("TC-67", "Operation", "Unit", "Merge sort is stable", "Sort (Bantay,4) (Max,2) (Luna,4) (Milo,2) by age only",
                "Equal ages keep their original order: Max, Milo, Bantay, Luna", () -> {
            DynamicArray<String[]> d = new DynamicArray<>();
            d.add(new String[]{"Bantay", "4"}); d.add(new String[]{"Max", "2"}); d.add(new String[]{"Luna", "4"}); d.add(new String[]{"Milo", "2"});
            Sorting.mergeSort(d, (a, b) -> Integer.compare(Integer.parseInt(a[1]), Integer.parseInt(b[1])));
            String order = d.get(0)[0] + ", " + d.get(1)[0] + ", " + d.get(2)[0] + ", " + d.get(3)[0];
            check(order.equals("Max, Milo, Bantay, Luna"), order);
            return order;
        });
        test("TC-68", "Operation", "Unit", "Binary search: first, middle, last, missing, and empty", "Sorted IDs A0001..A0099 (odd numbers); search A0001, A0049, A0099, A0050; search in empty list",
                "Indexes 0, 24, 49; missing ID and empty list return -1", () -> {
            DynamicArray<String> d = new DynamicArray<>();
            for (int i = 1; i < 100; i += 2) d.add(String.format("A%04d", i));
            Searching.KeyCompare<String> c = (x, k) -> x.compareTo(k);
            int a = Searching.binarySearch(d, "A0001", c), b = Searching.binarySearch(d, "A0049", c), e = Searching.binarySearch(d, "A0099", c);
            int m = Searching.binarySearch(d, "A0050", c); int steps = Searching.steps;
            int z = Searching.binarySearch(new DynamicArray<String>(), "A0001", c);
            check(a == 0 && b == 24 && e == 49 && m == -1 && z == -1, a + "/" + b + "/" + e + "/" + m + "/" + z);
            return "0, 24, 49; A0050 -> -1 after " + steps + " steps (50 items); empty -> -1";
        });
        test("TC-69", "Operation", "Service", "Animal array stays sorted by ID for binary search", "Insert A0010 then A0005 directly; delete A0002; find each ID",
                "Array order A0001, A0003, A0005, A0010; every stored ID found; A0002 not found", () -> {
            PawLinkService s = fresh();
            s.insertAnimal(new Animal("A0010", "Ten", "Dog", 1, "", "Bata", "", "Available", "", "x"));
            s.insertAnimal(new Animal("A0005", "Five", "Cat", 1, "", "Bata", "", "Available", "", "x"));
            s.removeAnimal(admin(s), "A0002");
            StringBuilder order = new StringBuilder();
            for (Animal a : s.animals) { if (order.length() > 0) order.append(", "); order.append(a.id); check(s.findAnimal(a.id) == a, "not found " + a.id); }
            check(order.toString().equals("A0001, A0003, A0005, A0010") && s.findAnimal("A0002") == null && s.findAnimal("a0005") != null, order.toString());
            return "Order " + order + "; all found by binary search; A0002 -> not found";
        });
        test("TC-70", "Operation", "Unit", "Prefix tree insert, search, prefix, remove, duplicates, character rule", "Insert Max(A1), Maxi(A2), Milo(A3), Max(A4), Ñora(A5), Bantay-2(A6); queries",
                "prefix \"ma\" -> A1, A4, A2; word \"max\" found; \"mo\" none; \"nora\" found; remove A1 keeps A4; \"!!\" rejected", () -> {
            PrefixTree t = new PrefixTree();
            t.insert("Max", "A1"); t.insert("Maxi", "A2"); t.insert("Milo", "A3"); t.insert("Max", "A4"); t.insert("Ñora", "A5"); t.insert("Bantay-2", "A6");
            String ma = PawLink.join(t.idsWithPrefix("ma"), ", ");
            boolean word = t.containsWord("MAX"), none = t.idsWithPrefix("mo").isEmpty(), nora = t.containsWord("nora"), dash = t.containsWord("bantay-2");
            int nodesBefore = t.nodeCount();
            t.remove("Max", "A1"); boolean stillMax = t.containsWord("max");
            t.remove("Maxi", "A2"); int nodesAfter = t.nodeCount();
            String m = expectError(() -> t.idsWithPrefix("!!"));
            check(ma.equals("A1, A4, A2") && word && none && nora && dash && stillMax && nodesAfter == nodesBefore - 1, ma);
            return "\"ma\" -> " + ma + "; max, nora, bantay-2 found; \"mo\" empty; after removals Max(A4) kept, nodes " + nodesBefore + " -> " + nodesAfter + "; \"!!\": \"" + m + "\"";
        });
        test("TC-71", "Operation", "Service", "Prefix tree follows add, rename, and delete", "Add Maxine; rename Max to Rex; delete Milo; prefix \"m\" and \"re\"",
                "\"m\" -> Maxine only; \"re\" -> Rex", () -> {
            PawLinkService s = fresh();
            s.addAnimal(admin(s), "Maxine", "Cat", "1", "", "Bata", "", "Available", "");
            s.updateAnimal(admin(s), "A0001", "Rex", "Dog", "2", "Aspin", "Alijis", "", "Available", "");
            s.removeAnimal(admin(s), "A0002");
            DynamicArray<Animal> m = s.searchAnimalsByPrefix("m", false), re = s.searchAnimalsByPrefix("re", false);
            check(m.size() == 1 && m.get(0).name.equals("Maxine") && re.size() == 1 && re.get(0).name.equals("Rex"), m.size() + "/" + re.size());
            return "\"m\" -> " + m.get(0).name + "; \"re\" -> " + re.get(0).name + "; names stored " + s.animalNames.size();
        });
        test("TC-72", "Normal", "Service", "Sort animals by name, age, and area", "Sample animals plus Luna (Cat, 2, Bata); sort by each choice",
                "Name: Bantay, Luna, Max, Milo; Age: Milo(1), Max(2), Luna(2), Bantay(4); Area: Alijis first", () -> {
            PawLinkService s = fresh();
            s.addAnimal(admin(s), "Luna", "Cat", "2", "", "Bata", "", "Available", "");
            DynamicArray<Animal> all = s.searchAnimals("", false);
            String byName = names(s.sortAnimals(all, "Name (A-Z)")), byAge = names(s.sortAnimals(all, "Age (youngest first)")), byArea = names(s.sortAnimals(all, "Area (A-Z)"));
            String idOrder = names(all);
            check(byName.equals("Bantay, Luna, Max, Milo") && byAge.equals("Milo, Max, Luna, Bantay") && byArea.startsWith("Max") && names(s.animals).equals(idOrder), byAge);
            return "Name: " + byName + " | Age: " + byAge + " (Max before Luna: same age, smaller ID) | Area: " + byArea + " | stored order unchanged";
        });
    }

    // ---------------- GUI integration tests ----------------
    static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) return c;
            if (c instanceof Container) { Component f = find((Container) c, name); if (f != null) return f; }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    static <T extends Component> T get(PawLink f, String name) {
        Component c = find(f.getContentPane(), name);
        if (c == null) throw new AssertionError("Component not found on screen: " + name);
        return (T) c;
    }

    static void onEdt(Runnable r) throws Exception { SwingUtilities.invokeAndWait(r); }

    static PawLink[] frame = new PawLink[1];
    static RecordingUi ui = new RecordingUi();

    static PawLink openApp() throws Exception {
        onEdt(() -> {
            if (frame[0] != null) frame[0].dispose();
            PawLinkService s = new PawLinkService(); s.loadSampleData();
            ui = new RecordingUi();
            frame[0] = new PawLink(s, ui);
            frame[0].setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame[0].setVisible(true);
        });
        return frame[0];
    }

    static void type(PawLink f, String name, String text) throws Exception { onEdt(() -> ((javax.swing.text.JTextComponent) get(f, name)).setText(text)); }
    static void click(PawLink f, String name) throws Exception { onEdt(() -> ((AbstractButton) get(f, name)).doClick()); }
    static void select(PawLink f, String name, Object item) throws Exception { onEdt(() -> ((JComboBox<?>) get(f, name)).setSelectedItem(item)); }
    static void selectIndex(PawLink f, String name, int i) throws Exception { onEdt(() -> ((JList<?>) get(f, name)).setSelectedIndex(i)); }

    static void loginAs(PawLink f, String email, String pass) throws Exception {
        type(f, "login.email", email); type(f, "login.password", pass); click(f, "login.button");
    }

    static void guiTests() throws Exception {
        test("TC-47", "Integration", "GUI", "Login through the login screen", "Type admin@pawlink.local / admin123, click Login",
                "Main screen opens on the PawLink home feed", () -> {
            PawLink f = openApp(); loginAs(f, "admin@pawlink.local", "admin123");
            check(f.currentUser != null && f.currentPage.equals("PawLink") && ui.lastError.isEmpty(), "page " + f.currentPage);
            return "Login button clicked; home feed shown for " + f.currentUser.email;
        });
        test("TC-48", "Invalid", "GUI", "Wrong password and blank email on the login screen", "Click Login with wrong password, then with blank email",
                "Error dialog text shown; stays on login screen", () -> {
            PawLink f = openApp();
            loginAs(f, "admin@pawlink.local", "nope12"); String m1 = ui.lastError;
            loginAs(f, "", "admin123"); String m2 = ui.lastError;
            check(f.currentUser == null && !m1.isEmpty() && !m2.isEmpty(), "logged in");
            return "Dialogs: \"" + m1 + "\" / \"" + m2 + "\"";
        });
        test("TC-49", "Integration", "GUI", "Register, then log in with the new account", "Fill Register form (Dana, dana@test.com, pass123), click Register, log in",
                "Account created message; login succeeds as Community User", () -> {
            PawLink f = openApp();
            click(f, "login.register");
            type(f, "register.name", "Dana Reyes"); type(f, "register.email", "dana@test.com");
            type(f, "register.password", "pass123"); type(f, "register.confirm", "pass123"); click(f, "register.button");
            String msg = ui.lastInfo;
            loginAs(f, "dana@test.com", "pass123");
            check(f.currentUser != null && !f.currentUser.isAdmin(), "login failed: " + ui.lastError);
            return "\"" + msg + "\"; logged in as " + f.currentUser.role.label();
        });
        test("TC-50", "Integration", "GUI", "Add an animal through the form, then search for it", "Admin fills Add Animal form (Luna, Cat, 3, Bata), Save, search \"luna\"",
                "Success message; Luna appears in the search list", () -> {
            PawLink f = openApp(); loginAs(f, "admin@pawlink.local", "admin123");
            onEdt(() -> f.animalForm(null));
            type(f, "animal.name", "Luna"); select(f, "animal.species", "Cat"); type(f, "animal.age", "3"); select(f, "animal.area", "Bata");
            click(f, "animal.save");
            String msg = ui.lastInfo;
            type(f, "search.field", "luna"); click(f, "search.button");
            JList<?> list = get(f, "search.list");
            check(list.getModel().getSize() == 1 && list.getModel().getElementAt(0).toString().contains("Luna"), "not listed");
            return "\"" + msg + "\"; search list shows: " + list.getModel().getElementAt(0);
        });
        test("TC-51", "Invalid", "GUI", "Add animal form with an invalid age", "Age \"abc\", click Save",
                "Error dialog; animal count unchanged", () -> {
            PawLink f = openApp(); loginAs(f, "admin@pawlink.local", "admin123");
            int before = f.service.animals.size();
            onEdt(() -> f.animalForm(null));
            type(f, "animal.name", "Luna"); type(f, "animal.age", "abc"); click(f, "animal.save");
            check(f.service.animals.size() == before && !ui.lastError.isEmpty(), "added");
            return "Dialog: \"" + ui.lastError + "\"; animals stayed " + before;
        });
        test("TC-52", "Integration", "GUI", "Search for a missing animal", "Type \"zebra\" in Search Animals, click Search",
                "List empty; message \"No matching animal found.\"", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            onEdt(() -> f.animalsList(""));
            type(f, "search.field", "zebra"); click(f, "search.button");
            JList<?> list = get(f, "search.list"); JLabel info = get(f, "search.info");
            check(list.getModel().getSize() == 0 && info.getText().contains("No matching"), "results found");
            return "0 rows; label: \"" + info.getText() + "\"";
        });
        test("TC-53", "Integration", "GUI", "Cancel and confirm animal deletion", "Select Max, click Delete, answer No; then answer Yes",
                "No: Max stays and \"Deletion cancelled.\"; Yes: Max removed", () -> {
            PawLink f = openApp(); loginAs(f, "admin@pawlink.local", "admin123");
            onEdt(() -> f.animalsList(""));
            selectIndex(f, "search.list", 0); ui.confirmAnswer = false; click(f, "search.delete");
            boolean stayed = f.service.findAnimal("A0001") != null; String m = ui.lastInfo;
            selectIndex(f, "search.list", 0); ui.confirmAnswer = true; click(f, "search.delete");
            check(stayed && m.equals("Deletion cancelled.") && f.service.findAnimal("A0001") == null, "wrong");
            return "No -> \"" + m + "\" (Max kept); Yes -> Max deleted (" + f.service.animals.size() + " animals left)";
        });
        test("TC-54", "Integration", "GUI", "Submit a rescue report through the form and find it", "Fill Report Stray form (Black cat, Cat, Injured, Bata), Submit; search the new ID",
                "Report message; report list shows it via hash lookup", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            click(f, "nav.report");
            type(f, "report.description", "Black cat"); select(f, "report.species", "Cat"); type(f, "report.condition", "Injured");
            select(f, "report.area", "Bata"); click(f, "report.save");
            String msg = ui.lastInfo;
            type(f, "reports.search", "R0002"); click(f, "reports.searchButton");
            JList<?> list = get(f, "reports.list");
            check(list.getModel().getSize() == 1 && list.getModel().getElementAt(0).toString().startsWith("R0002"), "not found");
            return "\"" + msg + "\"; list row: " + list.getModel().getElementAt(0);
        });
        test("TC-55", "Invalid", "GUI", "Rescue report form with missing condition", "Leave Condition blank, click Submit",
                "Error dialog; report count unchanged", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            int before = f.service.reports.size();
            click(f, "nav.report"); type(f, "report.description", "Dog"); click(f, "report.save");
            check(f.service.reports.size() == before && ui.lastError.contains("Condition"), "stored");
            return "Dialog: \"" + ui.lastError + "\"";
        });
        test("TC-56", "Integration", "GUI", "Hash table information shown on Rescue Reports screen", "Open Rescue Reports, click Show Buckets",
                "Label shows size, capacity, load factor; bucket view lists R0001", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            onEdt(() -> f.reportsList("")); click(f, "reports.buckets");
            JLabel info = get(f, "reports.info");
            check(info.getText().contains("capacity 10") && ui.lastInfo.contains("R0001"), info.getText());
            return "Label: " + info.getText().replaceAll("<[^>]+>", " ").trim() + "; buckets dialog lists R0001";
        });
        test("TC-57", "Integration", "GUI", "Request adoption from Animal Details", "Open Milo, type contact 0917-111-1111, click Request Adoption",
                "Message with request ID and queue position 1", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            click(f, "home.view.A0002"); type(f, "details.contact", "0917-111-1111"); click(f, "details.request");
            check(f.service.adoptionQueue.size() == 1 && ui.lastInfo.contains("Q0001"), "not queued");
            return "\"" + ui.lastInfo + "\"";
        });
        test("TC-58", "Integration", "GUI", "Admin approves the front request; empty queue message", "Queue has 1 request; Approve Front (Yes); Approve Front again",
                "Request Approved and Milo Adopted; then \"There are no pending adoption requests.\"", () -> {
            PawLink f = openApp();
            f.service.requestAdoption(user(f.service), "A0002", "0917-111-1111");
            loginAs(f, "admin@pawlink.local", "admin123");
            onEdt(f::queuePage); ui.confirmAnswer = true; click(f, "queue.approve");
            String m1 = ui.lastInfo; String status = f.service.findAnimal("A0002").status;
            click(f, "queue.approve"); String m2 = ui.lastInfo;
            check(status.equals("Adopted") && m2.equals("There are no pending adoption requests."), m1 + "/" + m2);
            return "\"" + m1 + "\" -> Milo " + status + "; second click: \"" + m2 + "\"";
        });
        test("TC-59", "Integration", "GUI", "Previous Viewed with an empty stack, then with history", "Open Max, click Previous Viewed; open Milo, click Previous Viewed",
                "First: \"No previously viewed animal.\"; second: Max details shown", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            click(f, "home.view.A0001"); click(f, "details.previous"); String m = ui.lastInfo;
            onEdt(f::dashboard); click(f, "home.view.A0002"); click(f, "details.previous");
            JTextArea t = get(f, "details.text");
            check(m.equals("No previously viewed animal.") && t.getText().startsWith("Name: Max"), "wrong");
            return "\"" + m + "\"; then details show Max";
        });
        test("TC-60", "Integration", "GUI", "Find Nearest Help screen uses the graph", "Choose R0001, Veterinary Clinic, click Find",
                "Result shows path Alijis -> Tangub and Sample Veterinary Clinic B", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            click(f, "nav.help"); select(f, "help.type", "Veterinary Clinic"); click(f, "help.find");
            JTextArea t = get(f, "help.result");
            check(t.getText().contains("Alijis -> Tangub") && t.getText().contains("Sample Veterinary Clinic B"), t.getText());
            return "Result text contains \"Path (1 link): Alijis -> Tangub\" and the clinic name";
        });
        test("TC-61", "Integration", "GUI", "Area Network: link areas and run BFS", "Admin links Bata and Granada, then clicks BFS from Granada",
                "Adjacency view shows the new link; BFS order starts Granada -> Bata", () -> {
            PawLink f = openApp(); loginAs(f, "admin@pawlink.local", "admin123");
            onEdt(f::areaNetwork); select(f, "areas.first", "Bata"); select(f, "areas.second", "Granada"); click(f, "areas.link");
            JTextArea v = get(f, "areas.view");
            select(f, "areas.first", "Granada"); click(f, "areas.bfs");
            check(v.getText().contains("Granada -> Bata") && ui.lastInfo.contains("Granada -> Bata"), ui.lastInfo);
            return "Link added; BFS dialog: " + ui.lastInfo.replace("\n", " ");
        });
        test("TC-62", "Invalid", "GUI", "Community user tries to change the area network", "user01 clicks Link on Area Network",
                "Message: only a shelter administrator can change the area network; links unchanged", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            int before = f.service.areas.linkCount();
            onEdt(f::areaNetwork); select(f, "areas.first", "Bata"); select(f, "areas.second", "Granada"); click(f, "areas.link");
            check(f.service.areas.linkCount() == before && ui.lastInfo.contains("administrator"), "changed");
            return "\"" + ui.lastInfo + "\"";
        });
        test("TC-63", "Integration", "GUI", "Community post and comment through the screens", "Type a post, click Post; open it; add comment",
                "Post at top of feed; comment shown in post details", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            onEdt(f::community); type(f, "community.text", "Found a kitten near the plaza"); click(f, "community.post");
            selectIndex(f, "community.list", 0); click(f, "community.open");
            type(f, "post.comment", "I can help feed it"); click(f, "post.addComment");
            JTextArea t = get(f, "post.text");
            check(t.getText().contains("Found a kitten") && t.getText().contains("I can help feed it"), t.getText());
            return "Post P0001 shown first; details show the comment";
        });
        test("TC-64", "Integration", "GUI", "Mark notification read through the screen", "Add a report, open Notifications, select first, click Mark Selected Read",
                "Selected notification changes from [NEW] to [Read]", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            f.service.submitReport(f.currentUser, "Dog", "Dog", "Thin", "Bata", "");
            onEdt(f::notifications); selectIndex(f, "notifications.list", 0); click(f, "notifications.read");
            JList<?> list = get(f, "notifications.list");
            String row = list.getModel().getElementAt(0).toString();
            check(row.startsWith("[Read]"), row);
            return "First row now: " + row;
        });
        test("TC-65", "Integration", "GUI", "Lost & Found form and match check", "Submit Lost (Dog, brown, Bata, Medium, white spot) and Found (Dog, brown, Bata, Large, collar); check matches",
                "Dialog lists the Found report as a possible match", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            onEdt(f::lostFoundForm); type(f, "lost.color", "brown"); select(f, "lost.area", "Bata"); select(f, "lost.size", "Medium");
            type(f, "lost.features", "white spot"); click(f, "lost.submit");
            onEdt(f::lostFoundForm); select(f, "lost.kind", "Found"); type(f, "lost.color", "brown"); select(f, "lost.area", "Bata");
            select(f, "lost.size", "Large"); type(f, "lost.features", "collar"); click(f, "lost.submit");
            selectIndex(f, "lost.list", 0); click(f, "lost.match");
            check(ui.lastInfo.contains("L0002"), ui.lastInfo);
            return "Match dialog lists L0002";
        });

        test("TC-73", "Integration", "GUI", "Prefix search and autocomplete on Search Animals", "Choose Name prefix mode, type \"m\", click Search",
                "Suggestions label shows max, milo; list shows Max and Milo", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            onEdt(() -> f.animalsList(""));
            onEdt(() -> ((JComboBox<?>) get(f, "search.mode")).setSelectedIndex(1));
            type(f, "search.field", "m"); click(f, "search.button");
            JLabel sug = get(f, "search.suggestions"); JList<?> list = get(f, "search.list"); JLabel info = get(f, "search.info");
            check(sug.getText().contains("max") && sug.getText().contains("milo") && list.getModel().getSize() == 2 && info.getText().contains("Prefix tree"), sug.getText());
            return "\"" + sug.getText() + "\"; list: " + list.getModel().getElementAt(0) + " / " + list.getModel().getElementAt(1);
        });
        test("TC-74", "Integration", "GUI", "Sort search results by age through the screen", "Search Animals, choose Sort: Age (youngest first)",
                "List order Milo (1), Max (2), Bantay (4); label says merge sort", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            onEdt(() -> f.animalsList("")); select(f, "search.sort", "Age (youngest first)");
            JList<?> list = get(f, "search.list"); JLabel info = get(f, "search.info");
            String first = list.getModel().getElementAt(0).toString(), last = list.getModel().getElementAt(2).toString();
            check(first.contains("Milo") && last.contains("Bantay") && info.getText().contains("merge sort"), first);
            return "First row " + first + "; last row " + last;
        });
        test("TC-75", "Integration", "GUI", "Exact ID search uses binary search", "Type \"A0003\" in Search Animals, click Search",
                "One result (Bantay); label shows Binary search by ID", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            onEdt(() -> f.animalsList("")); type(f, "search.field", "A0003"); click(f, "search.button");
            JList<?> list = get(f, "search.list"); JLabel info = get(f, "search.info");
            check(list.getModel().getSize() == 1 && info.getText().contains("Binary search"), info.getText());
            return info.getText().replaceAll("<[^>]+>", " ").trim().split("  ")[0];
        });
        test("TC-76", "Invalid", "GUI", "Prefix search with no usable characters", "Name prefix mode, type \"!!\", click Search",
                "Error dialog; list empty; window still usable", () -> {
            PawLink f = openApp(); loginAs(f, "user01@pawlink.local", "user123");
            onEdt(() -> f.animalsList(""));
            onEdt(() -> ((JComboBox<?>) get(f, "search.mode")).setSelectedIndex(1));
            type(f, "search.field", "!!"); click(f, "search.button");
            JList<?> list = get(f, "search.list");
            check(ui.lastError.contains("letter or number") && list.getModel().getSize() == 0, ui.lastError);
            return "Dialog: \"" + ui.lastError + "\"";
        });
        test("TC-77", "Integration", "GUI", "Recovery after repeated invalid actions", "Click Delete with no selection twice, submit a blank report, then search \"milo\"",
                "Each invalid action shows a message; the valid search still returns Milo", () -> {
            PawLink f = openApp(); loginAs(f, "admin@pawlink.local", "admin123");
            onEdt(() -> f.animalsList("")); click(f, "search.delete"); click(f, "search.delete"); String m1 = ui.lastInfo;
            click(f, "nav.report"); click(f, "report.save"); String m2 = ui.lastError;
            onEdt(() -> f.animalsList("")); type(f, "search.field", "milo"); click(f, "search.button");
            JList<?> list = get(f, "search.list");
            check(m1.equals("Select an animal.") && !m2.isEmpty() && list.getModel().getSize() == 1, m1 + "/" + m2);
            return "\"" + m1 + "\" (twice), \"" + m2 + "\", then search found " + list.getModel().getElementAt(0);
        });
        onEdt(() -> { if (frame[0] != null) frame[0].dispose(); });
    }

    static void guiNotRun() {
        String reason = "Not executed: no display available (headless). Run with a desktop or virtual display.";
        for (int i = 47; i <= 77; i++) if (i <= 65 || i >= 73) notRun("TC-" + i, "Integration", "GUI", "GUI integration test", "-", "-", reason);
    }

    // ---------------- Screenshots for the paper ----------------
    static void screenshots(String folder) throws Exception {
        new File(folder).mkdirs();
        PawLink f = openApp();
        f.service.requestAdoption(user(f.service), "A0002", "0917-111-1111");
        f.service.addPost(user(f.service), "Found a kitten near the plaza. Anyone missing one?");
        f.service.addLostFound(user(f.service), "Lost", "Dog", "brown", "Bata", "Medium", "white spot");
        f.service.addLostFound(user(f.service), "Found", "Dog", "Brown", "Bata", "Large", "collar");
        snap(f, folder, "01_login");
        click(f, "login.register"); snap(f, folder, "02_register");
        click(f, "register.back");
        loginAs(f, "admin@pawlink.local", "admin123"); snap(f, folder, "03_home");
        onEdt(() -> f.animalForm(null)); snap(f, folder, "04_add_animal");
        onEdt(() -> f.animalsList("")); select(f, "search.sort", "Name (A-Z)"); type(f, "search.field", "m"); snap(f, folder, "05_search");
        onEdt(() -> ((JComboBox<?>) get(f, "search.mode")).setSelectedIndex(1)); click(f, "search.button"); snap(f, folder, "18_prefix_search");
        onEdt(() -> f.animalsList("")); select(f, "search.sort", "Age (youngest first)"); snap(f, folder, "19_sorted_age");
        click(f, "nav.adopt"); snap(f, folder, "06_adopt");
        onEdt(() -> f.animalDetails("A0002")); snap(f, folder, "07_details");
        onEdt(f::queuePage); snap(f, folder, "08_queue");
        click(f, "nav.report"); snap(f, folder, "09_report_form");
        onEdt(() -> f.reportsList("")); snap(f, folder, "10_reports");
        click(f, "nav.help"); select(f, "help.type", "Veterinary Clinic"); click(f, "help.find"); snap(f, folder, "11_find_help");
        onEdt(f::areaNetwork); snap(f, folder, "12_area_network");
        onEdt(f::providersPage); snap(f, folder, "13_providers");
        onEdt(f::lostFound); snap(f, folder, "14_lost_found");
        onEdt(f::community); snap(f, folder, "15_community");
        onEdt(() -> f.animalDetails("A0001")); onEdt(() -> f.animalDetails("A0003")); onEdt(f::recent); snap(f, folder, "16_recent");
        onEdt(f::notifications); snap(f, folder, "17_notifications");
        onEdt(f::dispose);
    }

    static void snap(PawLink f, String folder, String name) throws Exception {
        BufferedImage[] img = new BufferedImage[1];
        onEdt(() -> {
            f.validate();
            Container c = f.getContentPane();
            img[0] = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img[0].createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            c.paint(g); g.dispose();
        });
        javax.imageio.ImageIO.write(img[0], "png", new File(folder, name + ".png"));
    }
}

/** Performance measurements for the custom structures (pilot benchmark). */
class PawLinkBenchmark {
    static final int WARMUP = 5, TRIALS = 15;

    interface Work { long run(); }   // returns elapsed nanoseconds for one trial

    static double median(Work w) {
        for (int i = 0; i < WARMUP; i++) w.run();
        long[] t = new long[TRIALS];
        for (int i = 0; i < TRIALS; i++) t[i] = w.run();
        for (int i = 1; i < t.length; i++) { long v = t[i]; int j = i - 1; while (j >= 0 && t[j] > v) { t[j + 1] = t[j]; j--; } t[j + 1] = v; }
        return TRIALS % 2 == 1 ? t[TRIALS / 2] : (t[TRIALS / 2 - 1] + t[TRIALS / 2]) / 2.0;
    }

    static DynamicArray<Integer> fill(Integer[] data) { DynamicArray<Integer> d = new DynamicArray<>(data.length); for (Integer x : data) d.add(x); return d; }

    /** Runs every measurement once as a warm-up pass (not recorded), then again for the reported results. */
    static void run(String csvPath) throws IOException {
        System.out.println("Warm-up pass (not recorded)...");
        measure(null, false);
        measure(csvPath, true);
    }

    static void measure(String csvPath, boolean print) throws IOException {
        int[] sizes = {1000, 2000, 4000, 8000, 16000, 32000};
        StringBuilder csv = new StringBuilder("benchmark\tn\tmedian_ns\tper_op_ns\textra\n");
        if (print) System.out.println("Java " + System.getProperty("java.version") + ", " + System.getProperty("os.name") + " " + System.getProperty("os.version")
                + ", processors " + Runtime.getRuntime().availableProcessors() + "; warm-up " + WARMUP + ", trials " + TRIALS + " (median)");
        final int lookups = 1000;
        for (int n : sizes) {
            HashTable<Integer> table = new HashTable<>();
            DynamicArray<String> array = new DynamicArray<>();
            for (int i = 0; i < n; i++) { String k = String.format("R%06d", i); table.put(k, i); array.add(k); }
            Random rnd = new Random(42);
            String[] keys = new String[lookups];
            for (int i = 0; i < lookups; i++) keys[i] = String.format("R%06d", rnd.nextInt(n));
            int[] sink = new int[1];
            double hash = median(() -> { long s = System.nanoTime(); for (String k : keys) sink[0] += table.get(k); return System.nanoTime() - s; });
            double linear = median(() -> { long s = System.nanoTime(); for (String k : keys) sink[0] += array.indexOf(k); return System.nanoTime() - s; });
            csv.append(String.format("hash_lookup\t%d\t%.0f\t%.1f\tcapacity=%d;load=%.2f;longest_chain=%d%n", n, hash, hash / lookups, table.capacity(), table.loadFactor(), table.longestChain()));
            csv.append(String.format("linear_search\t%d\t%.0f\t%.1f\t-%n", n, linear, linear / lookups));
            double append = median(() -> { long s = System.nanoTime(); DynamicArray<Integer> d = new DynamicArray<>(); for (int i = 0; i < n; i++) d.add(i); return System.nanoTime() - s; });
            csv.append(String.format("array_append\t%d\t%.0f\t%.1f\t-%n", n, append, append / n));
            double queue = median(() -> { long s = System.nanoTime(); LinkedQueue<Integer> q = new LinkedQueue<>(); for (int i = 0; i < n; i++) q.enqueue(i); while (!q.isEmpty()) q.dequeue(); return System.nanoTime() - s; });
            csv.append(String.format("queue_enqueue_dequeue\t%d\t%.0f\t%.1f\t-%n", n, queue, queue / (2.0 * n)));
            AreaGraph g = new AreaGraph();
            for (int i = 0; i < n; i++) g.addArea("V" + i);
            Random r2 = new Random(7);
            int edges = 0;
            for (int i = 1; i < n; i++) { g.addLink("V" + i, "V" + r2.nextInt(i)); edges++; }   // spanning tree keeps the graph connected
            while (edges < 2 * n) { int a = r2.nextInt(n), b = r2.nextInt(n); if (a != b && !g.isLinked("V" + a, "V" + b)) { g.addLink("V" + a, "V" + b); edges++; } }
            int finalEdges = edges;
            double bfs = median(() -> { long s = System.nanoTime(); sink[0] += g.bfsOrder("V0").size(); return System.nanoTime() - s; });
            csv.append(String.format("bfs_traversal\t%d\t%.0f\t%.1f\tV=%d;E=%d%n", n, bfs, bfs / (n + finalEdges), n, finalEdges));
            if (print) System.out.printf("n=%6d  hash %.1f ns/lookup | linear %.1f ns/lookup | append %.1f ns/op | queue %.1f ns/op | BFS %.2f ms%n",
                    n, hash / lookups, linear / lookups, append / n, queue / (2.0 * n), bfs / 1e6);
        }

        // ---------------- Final Term algorithms ----------------
        if (print) System.out.println("Final Term algorithms:");
        for (int n : sizes) {
            Random rnd = new Random(11);
            Integer[] random = new Integer[n];
            for (int i = 0; i < n; i++) random[i] = rnd.nextInt(1_000_000);
            double merge = median(() -> { DynamicArray<Integer> d = fill(random); long s = System.nanoTime(); Sorting.mergeSort(d, Integer::compare); return System.nanoTime() - s; });
            long mergeCmp = Sorting.comparisons;
            double insertion = median(() -> { DynamicArray<Integer> d = fill(random); long s = System.nanoTime(); Sorting.insertionSort(d, Integer::compare); return System.nanoTime() - s; });
            long insCmp = Sorting.comparisons;
            csv.append(String.format("merge_sort_random\t%d\t%.0f\t%.1f\tcomparisons=%d%n", n, merge, merge / n, mergeCmp));
            csv.append(String.format("insertion_sort_random\t%d\t%.0f\t%.1f\tcomparisons=%d%n", n, insertion, insertion / n, insCmp));
            String[] orders = {"sorted", "reversed", "duplicates"};
            for (String kind : orders) {
                Integer[] data = new Integer[n];
                Random r3 = new Random(5);
                for (int i = 0; i < n; i++) data[i] = kind.equals("sorted") ? i : kind.equals("reversed") ? n - i : r3.nextInt(10);
                double t = median(() -> { DynamicArray<Integer> d = fill(data); long s = System.nanoTime(); Sorting.mergeSort(d, Integer::compare); return System.nanoTime() - s; });
                csv.append(String.format("merge_sort_%s\t%d\t%.0f\t%.1f\tcomparisons=%d%n", kind, n, t, t / n, Sorting.comparisons));
            }
            // binary search vs linear search on sorted IDs
            DynamicArray<String> ids = new DynamicArray<>();
            for (int i = 0; i < n; i++) ids.add(String.format("A%06d", i));
            String[] keys = new String[1000];
            for (int i = 0; i < keys.length; i++) keys[i] = String.format("A%06d", rnd.nextInt(n));
            Searching.KeyCompare<String> cmp = (x, k) -> x.compareTo(k);
            int[] sink = new int[1];
            double bin = median(() -> { long s = System.nanoTime(); for (String k : keys) sink[0] += Searching.binarySearch(ids, k, cmp); return System.nanoTime() - s; });
            double lin = median(() -> { long s = System.nanoTime(); for (String k : keys) sink[0] += ids.indexOf(k); return System.nanoTime() - s; });
            csv.append(String.format("binary_search\t%d\t%.0f\t%.1f\t-%n", n, bin, bin / keys.length));
            csv.append(String.format("linear_search_sorted\t%d\t%.0f\t%.1f\t-%n", n, lin, lin / keys.length));
            // prefix tree vs linear prefix scan over random 6-letter names
            PrefixTree tree = new PrefixTree();
            DynamicArray<String> names = new DynamicArray<>();
            Random r4 = new Random(9);
            for (int i = 0; i < n; i++) {
                StringBuilder w = new StringBuilder();
                for (int j = 0; j < 6; j++) w.append((char) ('a' + r4.nextInt(26)));
                names.add(w.toString()); tree.insert(w.toString(), "A" + i);
            }
            String[] prefixes = new String[200];
            for (int i = 0; i < prefixes.length; i++) prefixes[i] = names.get(r4.nextInt(n)).substring(0, 3);
            double trie = median(() -> { long s = System.nanoTime(); for (String p : prefixes) sink[0] += tree.idsWithPrefix(p).size(); return System.nanoTime() - s; });
            double scan = median(() -> { long s = System.nanoTime(); for (String p : prefixes) { int c = 0; for (String w : names) if (w.startsWith(p)) c++; sink[0] += c; } return System.nanoTime() - s; });
            csv.append(String.format("trie_prefix\t%d\t%.0f\t%.1f\tnodes=%d%n", n, trie, trie / prefixes.length, tree.nodeCount()));
            csv.append(String.format("linear_prefix_scan\t%d\t%.0f\t%.1f\t-%n", n, scan, scan / prefixes.length));
            if (print) System.out.printf("n=%6d  merge %.2f ms | insertion %.2f ms | binary %.1f ns | linear %.1f ns | trie %.1f ns | scan %.1f ns%n",
                    n, merge / 1e6, insertion / 1e6, bin / keys.length, lin / keys.length, trie / prefixes.length, scan / prefixes.length);
        }
        if (csvPath != null) try (PrintWriter w = new PrintWriter(new FileWriter(csvPath, StandardCharsets.UTF_8))) { w.print(csv); }
    }
}
