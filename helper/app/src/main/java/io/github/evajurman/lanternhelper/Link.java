package io.github.evajurman.lanternhelper;

import android.util.Base64;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * A tiny WebSocket server that hands each sound snapshot to Lantern Drift.
 * It listens on this device only (127.0.0.1) and answers only the pages listed here.
 */
final class Link {
    static final int PORT = 47831;
    private static final Set<String> ALLOWED = new HashSet<>(Arrays.asList(
            "https://evajurman.github.io", "http://localhost:8000"));
    private static final int MAX_PAGES = 4;

    private final ServerSocket server;
    private final Set<Page> pages = new HashSet<>();
    private volatile boolean closed;

    Link() throws IOException {
        server = new ServerSocket();
        server.setReuseAddress(true);
        server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT));
        Thread thread = new Thread(this::accept, "link");
        thread.setDaemon(true);
        thread.start();
    }

    int count() {
        synchronized (pages) {
            return pages.size();
        }
    }

    /** Offers the newest snapshot. A page that is still busy with an older one just skips ahead. */
    void send(byte[] wave) {
        send(wave, 1);
    }

    /** Offers a piece of a stream, letting a busy page fall behind by up to this many pieces before the oldest is dropped. */
    void send(byte[] wave, int behind) {
        synchronized (pages) {
            for (Page page : pages) page.offer(wave, behind);
        }
    }

    void close() {
        closed = true;
        quietly(server);
        synchronized (pages) {
            for (Page page : pages) page.stop();
            pages.clear();
        }
    }

    private void accept() {
        while (!closed) {
            Socket socket = null;
            try {
                socket = server.accept();
                Socket one = socket;
                Thread thread = new Thread(() -> greet(one), "page");
                thread.setDaemon(true);
                thread.start();
            } catch (IOException e) {
                quietly(socket);
            }
        }
    }

    private void greet(Socket socket) {
        Page page = null;
        try {
            socket.setSoTimeout(5000);
            socket.setTcpNoDelay(true);
            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();
            String key = null;
            String origin = null;
            for (int i = 0; i < 64; i++) {
                String line = line(in);
                if (line.isEmpty()) break;
                int colon = line.indexOf(':');
                if (colon < 0) continue;
                String name = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
                String value = line.substring(colon + 1).trim();
                if (name.equals("sec-websocket-key")) key = value;
                if (name.equals("origin")) origin = value;
            }
            if (closed || key == null || !ALLOWED.contains(origin) || count() >= MAX_PAGES) {
                out.write("HTTP/1.1 403 Forbidden\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                        .getBytes(StandardCharsets.US_ASCII));
                return;
            }
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(
                    (key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.US_ASCII));
            out.write(("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                    + "Sec-WebSocket-Accept: " + Base64.encodeToString(hash, Base64.NO_WRAP) + "\r\n\r\n")
                    .getBytes(StandardCharsets.US_ASCII));
            out.flush();
            socket.setSoTimeout(0);
            page = new Page(socket, out);
            synchronized (pages) {
                if (closed) return;
                pages.add(page);
            }
            page.start();
            // Pages never send anything we need. Reading only tells us when one leaves.
            byte[] ignored = new byte[256];
            int first = in.read(ignored);
            while (first > 0 && (ignored[0] & 0x0f) != 8) first = in.read(ignored);
        } catch (Exception e) {
            // the page went away, or was not one of ours
        } finally {
            if (page != null) {
                synchronized (pages) {
                    pages.remove(page);
                }
                page.stop();
            }
            quietly(socket);
        }
    }

    private static String line(InputStream in) throws IOException {
        StringBuilder text = new StringBuilder();
        for (int c = in.read(); c != '\n'; c = in.read()) {
            if (c < 0) throw new IOException("closed");
            if (c != '\r') text.append((char) c);
            if (text.length() > 4096) throw new IOException("too long");
        }
        return text.toString();
    }

    private static void quietly(java.io.Closeable thing) {
        try {
            if (thing != null) thing.close();
        } catch (IOException e) {
            // already gone
        }
    }

    private static final class Page implements Runnable {
        private final Socket socket;
        private final OutputStream out;
        private final java.util.ArrayDeque<byte[]> next = new java.util.ArrayDeque<>();
        private boolean done;

        Page(Socket socket, OutputStream out) {
            this.socket = socket;
            this.out = out;
        }

        void start() {
            Thread thread = new Thread(this, "send");
            thread.setDaemon(true);
            thread.start();
        }

        synchronized void offer(byte[] wave, int behind) {
            while (next.size() >= behind) next.poll();
            next.add(wave);
            notifyAll();
        }

        synchronized void stop() {
            done = true;
            notifyAll();
            quietly(socket);
        }

        private synchronized byte[] take() throws InterruptedException {
            while (next.isEmpty() && !done) wait();
            return done ? null : next.poll();
        }

        @Override
        public void run() {
            try {
                for (byte[] wave = take(); wave != null; wave = take()) {
                    int n = wave.length; // about 2000 at most, so the two-byte length always fits
                    byte[] frame = new byte[n + 4];
                    frame[0] = (byte) 0x82;
                    frame[1] = 126;
                    frame[2] = (byte) (n >> 8);
                    frame[3] = (byte) n;
                    System.arraycopy(wave, 0, frame, 4, n);
                    out.write(frame);
                    out.flush();
                }
            } catch (IOException | InterruptedException e) {
                stop();
            }
        }
    }
}
