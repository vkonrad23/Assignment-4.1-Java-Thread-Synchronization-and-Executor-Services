package com.example.sockets;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Interactive echo client for {@link SimpleInteropServer}. */
public final class SimpleInteropClient {

    public static void main(String[] args) throws IOException {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 19100;

        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
             BufferedReader console = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {

            System.out.println("Connected. Type lines (QUIT to exit).");
            String line;
            while ((line = console.readLine()) != null) {
                out.println(line);
                if ("QUIT".equalsIgnoreCase(line.trim())) {
                    break;
                }
                String reply = in.readLine();
                if (reply == null) {
                    break;
                }
                System.out.println("server> " + reply);
            }
        }
    }
}
