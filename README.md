# threads-examples

Educational Java examples for **concurrency** (threads, synchronization, locks, pools, deadlock) and **networking** (TCP servers with per-client threads, a minimal HTTP server, echo, and object serialization). The project uses **Maven** and **Java 17**.

## Requirements

- [JDK 17](https://openjdk.org/) or newer
- [Apache Maven](https://maven.apache.org/) 3.6+ (for `mvn` commands)

Optional:

- [curl](https://curl.se/) or a browser for `SimpleWebServer`
- [jconsole](https://docs.oracle.com/en/java/javase/17/docs/specs/man/jconsole.html) or `jstack` for the deadlock demo (included with the JDK)

## Project layout

```
threads-examples/
├── pom.xml
├── README.md
└── src/
    ├── main/java/
    │   ├── com/example/threading/   # thread demos
    │   └── com/example/sockets/     # socket demos
    └── test/java/
        ├── com/example/threading/   # JUnit tests for demos
        └── com/example/sockets/
```

## Build

From the project root:

```bash
mvn compile
```

To produce a JAR you can run with `java -cp`:

```bash
mvn -q package
# classes are under target/classes
```

Run any `main` class with:

```bash
mvn exec:java -Dexec.mainClass=FULLY.QUALIFIED.ClassName
```

Or, after `mvn compile`:

```bash
java -cp target/classes com.example.threading.FirstThread
```

## Tests

Automated checks use **JUnit 5** (`mvn test`). They cover:

- Threading demos via `main` (stdout assertions) and in-memory audio format for `MusicThread`
- `Deadlock` as a **subprocess** (still alive after ~800ms, then forcibly destroyed)
- Socket servers on **ephemeral ports** (`ServerSocket(0)`): text protocol, HTTP 200, echo, serialization ACK flow, and **broadcast relay** between two clients

```bash
mvn test
```

---

## Threading examples

All classes live in package `com.example.threading` and define `public static void main`.

| Class | What it demonstrates |
|--------|----------------------|
| **FirstThread** | Starting a worker thread, printing from both threads, `join()`. |
| **MusicThread** | Background audio with `javax.sound.sampled`; stopping via **Enter** interrupts the player thread. |
| **Account** | Classic shared bank account: `synchronized` `deposit` / `withdraw` from two threads. |
| **Synchronization** | Multiple accounts and `transfer` guarded by one lock; total wealth stays constant. |
| **Locks** | Same concurrent account pattern using `java.util.concurrent.locks.ReentrantLock`. |
| **ThreadsShareData** | Several threads sharing a `SharedCounter` with `synchronized` instance methods. |
| **ThreadPool** | `Executors.newFixedThreadPool`, task submission, orderly `shutdown` / `awaitTermination`. |
| **Deadlock** | Two threads lock two monitors in opposite order; the program **hangs by design**. |

### MusicThread and WAV files

- If a readable file named `sample.wav` exists in the **current working directory**, it is played.
- Otherwise a short in-memory tone is generated so the demo runs without extra files.

### Deadlock: inspecting threads

1. Run `com.example.threading.Deadlock`; it will not exit.
2. In another terminal, find the process and capture a thread dump:

   ```bash
   jps -l
   jstack <PID>
   ```

   You should see both worker threads **BLOCKED**, each waiting for a lock held by the other.

3. Alternatively, run `jconsole`, choose the local Java process, open the **Threads** tab, and inspect the two named threads.

---

## Socket examples

Sources are in package `com.example.sockets` under `src/main/java/com/example/sockets/`.

Default ports are chosen to avoid clashing with common services; every server accepts an **optional port** as the first program argument.

| Program | Default port | Description |
|---------|--------------|-------------|
| **JavaThreadSockServer** | 19700 | Text line protocol; **one new thread per accepted client**. |
| **JavaThreadSockClient** | (connects to 19700) | Sends a few lines and `BYE`. |
| **SimpleWebServer** | 18080 | Minimal HTTP/1.0 response; use a browser or HTTP client. |
| **SimpleInteropServer** | 19100 | UTF-8 **echo** server; one thread per connection. |
| **SimpleInteropClient** | (connects to 19100) | Interactive echo; type **`QUIT`** to exit. |
| **GroupSerializeSocketServer** | 19200 | Serialized Java objects; multithreaded clients; relays broadcasts. |
| **GroupSerializeSocketClient** | (connects to 19200) | Sends `Envelope` messages; background thread reads all replies. |

Supporting type: **GroupSerializeSocketProtocol** (`Envelope`, `Kind`) — shared serializable messages.

### JavaThreadSock (per-client thread)

Terminal 1 — server:

```bash
mvn exec:java -Dexec.mainClass=com.example.sockets.JavaThreadSockServer
# optional: mvn exec:java -Dexec.mainClass=com.example.sockets.JavaThreadSockServer -Dexec.args="19700"
```

Terminal 2 — client:

```bash
mvn exec:java -Dexec.mainClass=com.example.sockets.JavaThreadSockClient
# optional: mvn exec:java -Dexec.mainClass=com.example.sockets.JavaThreadSockClient -Dexec.args="localhost 19700"
```

### SimpleWebServer

Terminal 1:

```bash
mvn exec:java -Dexec.mainClass=com.example.sockets.SimpleWebServer
```

Terminal 2:

```bash
curl -v http://localhost:18080/
```

### SimpleInterop (threaded echo)

Terminal 1:

```bash
mvn exec:java -Dexec.mainClass=com.example.sockets.SimpleInteropServer
```

Terminal 2:

```bash
mvn exec:java -Dexec.mainClass=com.example.sockets.SimpleInteropClient
```

Type lines; the server echoes them. Send **`QUIT`** to stop your client session.

### GroupSerializeSocket (serialization + threads)

1. Start the server:

   ```bash
   mvn exec:java -Dexec.mainClass=com.example.sockets.GroupSerializeSocketServer
   ```

2. Run **two** clients (different terminals) with **different user ids** (third argument):

   ```bash
   mvn exec:java -Dexec.mainClass=com.example.sockets.GroupSerializeSocketClient -Dexec.args="localhost 19200 alice"
   mvn exec:java -Dexec.mainClass=com.example.sockets.GroupSerializeSocketClient -Dexec.args="localhost 19200 bob"
   ```

Protocol sketch:

- First message from client must be `Envelope` with `Kind.HELLO` and a non-blank `userId`.
- Server replies with an `ACK`.
- Client may send `BROADCAST` envelopes; the server relays the payload to **other** connected clients and sends an `ACK` to the sender.

---

## Quick copy-paste: run all threading mains

```bash
mvn -q compile
for c in FirstThread MusicThread Account Synchronization Locks ThreadsShareData ThreadPool; do
  echo "=== $c ==="
  mvn -q exec:java -Dexec.mainClass=com.example.threading.$c
done
```

Do **not** include `Deadlock` in a loop (it never finishes). Run it alone when you want to practice `jstack` / `jconsole`.

---

## Troubleshooting

- **Address already in use**: Another process is using that port. Stop the other program or pass a different port as the first argument to the server.
- **MusicThread silent / LineUnavailableException**: Depends on OS audio and mixer availability; try another machine or ensure speakers are available.
- **Maven cannot download dependencies**: Check network and Maven settings; the examples use only the JDK standard library.

## License

Examples are provided as-is for learning. Add a license file if you redistribute the project.
