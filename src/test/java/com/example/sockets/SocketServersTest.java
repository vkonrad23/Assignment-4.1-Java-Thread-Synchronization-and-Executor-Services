package com.example.sockets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Execution(ExecutionMode.SAME_THREAD)
class SocketServersTest {

    @Test
    void javaThreadSock_echoesLines() throws Exception {
        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            Thread server = startDaemonAcceptLoop(ss, JavaThreadSockServer::runAcceptLoop);
            try (Socket s = new Socket("127.0.0.1", port);
                 var in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                 var out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
                assertTrue(in.readLine().startsWith("HELLO"));
                out.println("ping");
                assertEquals("ECHO ping", in.readLine());
                out.println("BYE");
                assertEquals("OK bye", in.readLine());
            } finally {
                ss.close();
                server.join(10_000);
            }
        }
    }

    @Test
    void simpleWebServer_returns200Html() throws Exception {
        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            Thread server = startDaemonAcceptLoop(ss, SimpleWebServer::runAcceptLoop);
            try {
                var url = URI.create("http://127.0.0.1:" + port + "/test").toURL();
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(5_000);
                c.setReadTimeout(5_000);
                assertEquals(200, c.getResponseCode());
                String body = new String(c.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(body.contains("SimpleWebServer"));
                assertTrue(body.contains("GET /test"));
            } finally {
                ss.close();
                server.join(10_000);
            }
        }
    }

    @Test
    void simpleInterop_echoesUntilQuit() throws Exception {
        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            Thread server = startDaemonAcceptLoop(ss, SimpleInteropServer::runAcceptLoop);
            try (Socket s = new Socket("127.0.0.1", port);
                 var in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                 var out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
                out.println("hello");
                assertEquals("hello", in.readLine());
                out.println("QUIT");
            } finally {
                ss.close();
                server.join(10_000);
            }
        }
    }

    @Test
    void groupSerialize_ackAndBroadcastFlow() throws Exception {
        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            Thread server = startDaemonAcceptLoop(ss, GroupSerializeSocketServer::runAcceptLoop);
            try (Socket s = new Socket("127.0.0.1", port)) {
                var out = new ObjectOutputStream(s.getOutputStream());
                out.flush();
                var in = new ObjectInputStream(s.getInputStream());
                out.writeObject(GroupSerializeSocketProtocol.Envelope.hello("junit-user"));
                out.flush();
                Object o1 = in.readObject();
                assertTrue(o1 instanceof GroupSerializeSocketProtocol.Envelope e1
                        && e1.kind() == GroupSerializeSocketProtocol.Kind.ACK);
                out.writeObject(GroupSerializeSocketProtocol.Envelope.broadcast("junit-user", "hi"));
                out.flush();
                Object o2 = in.readObject();
                assertTrue(o2 instanceof GroupSerializeSocketProtocol.Envelope e2
                        && e2.kind() == GroupSerializeSocketProtocol.Kind.ACK
                        && e2.payload().contains("relayed"));
            } finally {
                ss.close();
                server.join(10_000);
            }
        }
    }

    private static Thread startDaemonAcceptLoop(ServerSocket ss, AcceptLoop loop) throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        Thread t = new Thread(() -> {
            started.countDown();
            try {
                loop.run(ss);
            } catch (java.io.IOException e) {
                if (!ss.isClosed()) {
                    throw new RuntimeException(e);
                }
            }
        }, "test-" + ss.getLocalPort());
        t.setDaemon(true);
        t.start();
        assertTrue(started.await(5, TimeUnit.SECONDS));
        Thread.sleep(50);
        return t;
    }

    @FunctionalInterface
    private interface AcceptLoop {
        void run(ServerSocket serverSocket) throws java.io.IOException;
    }
}
