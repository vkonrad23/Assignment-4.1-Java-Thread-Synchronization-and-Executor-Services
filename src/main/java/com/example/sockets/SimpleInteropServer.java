package com.example.sockets;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Threaded echo server: one thread per connection, UTF-8 lines.
 */
public final class SimpleInteropServer {

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 19100;
        try (ServerSocket ss = new ServerSocket(port)) {
            System.out.println("SimpleInteropServer echo on port " + ss.getLocalPort());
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
            Thread t = new Thread(() -> echoSession(s), "echo-" + s.getRemoteSocketAddress());
            t.setDaemon(true);
            t.start();
        }
    }

    private static void echoSession(Socket socket) {
        try (socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                if ("QUIT".equalsIgnoreCase(line.trim())) {
                    break;
                }
                out.println(line);
            }
        } catch (IOException e) {
            System.err.println("Echo session: " + e.getMessage());
        }
    }
}
