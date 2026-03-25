package com.example.sockets;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Multithreaded server using Java serialization: each client runs in its own thread;
 * {@link ObjectInputStream} / {@link ObjectOutputStream} carry {@link GroupSerializeSocketProtocol.Envelope}.
 */
public final class GroupSerializeSocketServer {

    private static final Map<String, ObjectOutputStream> peers = new ConcurrentHashMap<>();

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 19200;
        try (ServerSocket ss = new ServerSocket(port)) {
            System.out.println("GroupSerializeSocketServer on port " + ss.getLocalPort());
            runAcceptLoop(ss);
        }
    }

    static void runAcceptLoop(ServerSocket serverSocket) throws IOException {
        while (true) {
            Socket s;
            try {
                s = serverSocket.accept();
            } catch (IOException e) {
                if (serverSocket.isClosed()) {
                    break;
                }
                throw e;
            }
            Thread t = new Thread(() -> clientLoop(s), "serialize-" + s.getRemoteSocketAddress());
            t.setDaemon(true);
            t.start();
        }
    }

    private static void clientLoop(Socket socket) {
        String userId = null;
        try (socket) {
            var out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            var in = new ObjectInputStream(socket.getInputStream());

            Object first = in.readObject();
            if (!(first instanceof GroupSerializeSocketProtocol.Envelope env)
                    || env.kind() != GroupSerializeSocketProtocol.Kind.HELLO) {
                out.writeObject(GroupSerializeSocketProtocol.Envelope.error("HELLO required first"));
                return;
            }
            userId = env.userId();
            if (userId == null || userId.isBlank()) {
                out.writeObject(GroupSerializeSocketProtocol.Envelope.error("userId required"));
                return;
            }
            peers.put(userId, out);
            out.writeObject(GroupSerializeSocketProtocol.Envelope.ack(userId, "welcome", System.nanoTime()));

            while (true) {
                Object o = in.readObject();
                if (!(o instanceof GroupSerializeSocketProtocol.Envelope incoming)) {
                    out.writeObject(GroupSerializeSocketProtocol.Envelope.error("expected Envelope"));
                    continue;
                }
                if (incoming.kind() != GroupSerializeSocketProtocol.Kind.BROADCAST) {
                    out.writeObject(GroupSerializeSocketProtocol.Envelope.error("only BROADCAST supported"));
                    continue;
                }
                String text = incoming.payload();
                long t = System.nanoTime();
                var relay = GroupSerializeSocketProtocol.Envelope.broadcast(userId, text);
                for (var e : peers.entrySet()) {
                    if (e.getKey().equals(userId)) {
                        continue;
                    }
                    try {
                        synchronized (e.getValue()) {
                            e.getValue().writeObject(relay);
                            e.getValue().flush();
                        }
                    } catch (IOException ex) {
                        peers.remove(e.getKey());
                    }
                }
                out.writeObject(GroupSerializeSocketProtocol.Envelope.ack(userId, "relayed: " + text, t));
                out.flush();
            }
        } catch (EOFException ignored) {
            // client closed
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Client session: " + e.getMessage());
        } finally {
            if (userId != null) {
                peers.remove(userId);
            }
        }
    }
}
