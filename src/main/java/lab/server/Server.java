package lab.server;

import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.Date;


public class Server {

    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            System.err.println("Usage: Server <port>");
            System.exit(1);
        }

        int port = Integer.parseInt(args[0]);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd HH:mm:ss");

        System.out.println("[Server] Starting on port " + port);

        try (ServerSocket ss = new ServerSocket(port)) {
            System.out.println("[Server] Listening…");

            // Accept clients in a loop so the server can be reused across
            // multiple client runs without restart.
            while (true) {
                Socket s = ss.accept();
                s.setTcpNoDelay(true);          // mirror client setting
                System.out.println("[Server] Client connected: " + s.getInetAddress());

                try {
                    handleClient(s, sdf);
                } catch (IOException e) {
                    System.err.println("[Server] Client error: " + e.getMessage());
                } finally {
                    s.close();
                    System.out.println("[Server] Client disconnected.");
                }
            }
        }
    }

    private static void handleClient(Socket s, SimpleDateFormat sdf) throws IOException {
        DataInputStream  in  = new DataInputStream(new BufferedInputStream(s.getInputStream()));
        PrintWriter      out = new PrintWriter(new BufferedWriter(
                                    new OutputStreamWriter(s.getOutputStream(), "UTF-8")));

        while (true) {
            // Read 4-byte length prefix
            int length;
            try {
                length = in.readInt();
            } catch (EOFException eof) {
                break;  // client closed connection
            }

            // Read payload (discard – we only need the round-trip)
            byte[] buf = new byte[length];
            in.readFully(buf);

            // Reply: current timestamp + newline
            String timestamp = sdf.format(new Date());
            out.println(timestamp);
            out.flush();
        }
    }
}
