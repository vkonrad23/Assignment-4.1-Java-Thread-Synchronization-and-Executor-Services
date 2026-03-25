package com.example.sockets;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Minimal HTTP listener: read the request line (and drain headers), respond with a small HTML body.
 * Try: {@code curl -v http://localhost:18080/} or a browser.
 */
public final class SimpleWebServer {

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 18080;
        try (ServerSocket ss = new ServerSocket(port)) {
            System.out.println("SimpleWebServer http://localhost:" + ss.getLocalPort() + "/");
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
            Thread t = new Thread(() -> handle(s), "http-" + s.getRemoteSocketAddress());
            t.setDaemon(true);
            t.start();
        }
    }

    private static void handle(Socket socket) {
        try (socket) {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
            String requestLine = in.readLine();
            if (requestLine == null) {
                return;
            }
            while (true) {
                String h = in.readLine();
                if (h == null || h.isEmpty()) {
                    break;
                }
            }

            byte[] body = """
                    <!DOCTYPE html><html><head><meta charset="utf-8"><title>SimpleWebServer</title></head>
                    <body><h1>SimpleWebServer</h1><p>Request: %s</p></body></html>
                    """.formatted(escapeHtml(requestLine)).getBytes(StandardCharsets.UTF_8);

            String response = """
                    HTTP/1.0 200 OK\r
                    Content-Type: text/html; charset=utf-8\r
                    Content-Length: %d\r
                    Connection: close\r
                    \r
                    """.formatted(body.length);

            var out = new BufferedOutputStream(socket.getOutputStream());
            out.write(response.getBytes(StandardCharsets.ISO_8859_1));
            out.write(body);
            out.flush();
        } catch (IOException e) {
            System.err.println("HTTP client error: " + e.getMessage());
        }
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
