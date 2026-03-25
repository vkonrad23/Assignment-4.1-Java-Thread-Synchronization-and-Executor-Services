package com.example.sockets;

import java.io.Serializable;

/** Messages exchanged by {@link GroupSerializeSocketServer} and {@link GroupSerializeSocketClient}. */
public final class GroupSerializeSocketProtocol {

    private GroupSerializeSocketProtocol() {
    }

    public enum Kind implements Serializable {
        HELLO,
        BROADCAST,
        ACK,
        ERROR
    }

    public record Envelope(Kind kind, String userId, String payload, long serverTimeNanos)
            implements Serializable {
        public static Envelope hello(String userId) {
            return new Envelope(Kind.HELLO, userId, "", 0L);
        }

        public static Envelope broadcast(String userId, String text) {
            return new Envelope(Kind.BROADCAST, userId, text, 0L);
        }

        public static Envelope ack(String userId, String message, long serverTimeNanos) {
            return new Envelope(Kind.ACK, userId, message, serverTimeNanos);
        }

        public static Envelope error(String message) {
            return new Envelope(Kind.ERROR, "", message, 0L);
        }
    }
}
