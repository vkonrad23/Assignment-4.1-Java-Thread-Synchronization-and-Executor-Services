package com.example.sockets;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * Client for {@link GroupSerializeSocketServer}: sends serialized {@link GroupSerializeSocketProtocol.Envelope}
 * objects. A background thread is the only reader on the {@link ObjectInputStream}; the main thread writes.
 */
public final class GroupSerializeSocketClient {

    public static void main(String[] args) throws IOException, InterruptedException {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 19200;
        String userId = args.length > 2 ? args[2] : "user-" + System.currentTimeMillis() % 10_000;

        try (Socket socket = new Socket(host, port)) {
            var out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            var in = new ObjectInputStream(socket.getInputStream());

            Thread reader = new Thread(() -> {
                try {
                    while (true) {
                        Object o = in.readObject();
                        if (o instanceof GroupSerializeSocketProtocol.Envelope env) {
                            System.out.println("[recv] " + env);
                        } else {
                            System.out.println("[recv] " + o);
                        }
                    }
                } catch (EOFException e) {
                    // server closed
                } catch (IOException e) {
                    if (!socket.isClosed()) {
                        System.err.println("Reader: " + e.getMessage());
                    }
                } catch (ClassNotFoundException e) {
                    System.err.println("Unknown type: " + e.getMessage());
                }
            }, "serialize-reader");
            reader.setDaemon(true);
            reader.start();

            out.writeObject(GroupSerializeSocketProtocol.Envelope.hello(userId));
            out.flush();
            Thread.sleep(150);

            out.writeObject(GroupSerializeSocketProtocol.Envelope.broadcast(userId, "hello everyone"));
            out.flush();
            Thread.sleep(150);

            out.writeObject(GroupSerializeSocketProtocol.Envelope.broadcast(userId, "second message"));
            out.flush();
            Thread.sleep(300);

            socket.shutdownOutput();
            reader.join(3_000);
        }
    }
}
