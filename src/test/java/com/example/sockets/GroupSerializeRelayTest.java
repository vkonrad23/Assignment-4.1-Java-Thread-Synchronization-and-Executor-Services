package com.example.sockets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Execution(ExecutionMode.SAME_THREAD)
class GroupSerializeRelayTest {

    @Test
    void broadcastFromOneClientReachesAnother() throws Exception {
        ServerSocket ss = new ServerSocket(0);
        int port = ss.getLocalPort();
        Thread server = new Thread(() -> {
            try {
                GroupSerializeSocketServer.runAcceptLoop(ss);
            } catch (java.io.IOException e) {
                if (!ss.isClosed()) {
                    throw new RuntimeException(e);
                }
            }
        }, "relay-test-server");
        server.setDaemon(true);
        server.start();
        Thread.sleep(100);

        try {
            CountDownLatch bobReady = new CountDownLatch(1);
            AtomicReference<GroupSerializeSocketProtocol.Envelope> received = new AtomicReference<>();
            CountDownLatch gotBroadcast = new CountDownLatch(1);

            Thread bob = new Thread(() -> {
                try (Socket s = new Socket("127.0.0.1", port)) {
                    var out = new ObjectOutputStream(s.getOutputStream());
                    out.flush();
                    var in = new ObjectInputStream(s.getInputStream());
                    out.writeObject(GroupSerializeSocketProtocol.Envelope.hello("bob"));
                    out.flush();
                    in.readObject();
                    bobReady.countDown();
                    Object o = in.readObject();
                    if (o instanceof GroupSerializeSocketProtocol.Envelope env
                            && env.kind() == GroupSerializeSocketProtocol.Kind.BROADCAST) {
                        received.set(env);
                        gotBroadcast.countDown();
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "relay-bob");
            bob.setDaemon(true);
            bob.start();
            assertTrue(bobReady.await(5, TimeUnit.SECONDS));

            try (Socket s = new Socket("127.0.0.1", port)) {
                var out = new ObjectOutputStream(s.getOutputStream());
                out.flush();
                var in = new ObjectInputStream(s.getInputStream());
                out.writeObject(GroupSerializeSocketProtocol.Envelope.hello("alice"));
                out.flush();
                in.readObject();
                out.writeObject(GroupSerializeSocketProtocol.Envelope.broadcast("alice", "for-bob"));
                out.flush();
                in.readObject();
            }

            assertTrue(gotBroadcast.await(5, TimeUnit.SECONDS));
            GroupSerializeSocketProtocol.Envelope env = received.get();
            assertEquals("alice", env.userId());
            assertEquals("for-bob", env.payload());
        } finally {
            ss.close();
            server.join(10_000);
        }
    }
}
