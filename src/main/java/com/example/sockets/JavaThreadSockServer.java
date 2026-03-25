package com.example.sockets;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Simple server: each accepted {@link Socket} is handled on its own thread (line-oriented text).
 */
public final class JavaThreadSockServer {

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 19700;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("JavaThreadSockServer listening on port " + serverSocket.getLocalPort());
            runAcceptLoop(serverSocket);
        }
    }

    /**
     * Blocks accepting connections until {@code serverSocket} is closed. Used by tests with
     * {@link ServerSocket#ServerSocket(int)} port {@code 0}.
     */
    static void runAcceptLoop(ServerSocket serverSocket) throws IOException {
        while (true) {
            Socket client;
            try {
                client = serverSocket.accept();
            } catch (IOException e) {
                if (serverSocket.isClosed()) {
                    break;
                }
                throw e;
            }
            Thread t = new Thread(new ClientSession(client), "client-" + client.getRemoteSocketAddress());
            t.setDaemon(true);
            t.start();
        }
    }

    private static final class ClientSession implements Runnable {
        private final Socket socket;

        ClientSession(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (socket;
                 BufferedReader in = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {
                out.println("HELLO type lines, BYE quits");
                String line;
                while ((line = in.readLine()) != null) {
                    if ("BYE".equalsIgnoreCase(line.trim())) {
                        out.println("OK bye");
                        break;
                    }
                    out.println("ECHO " + line);
                }
            } catch (IOException e) {
                System.err.println("Client error: " + e.getMessage());
            }
        }
    }
}
