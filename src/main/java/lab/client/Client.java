package lab.client;

import java.io.*;
import java.net.*;
import java.util.Random;

public class Client {

    public static void main(String[] args) throws IOException {
        if (args.length < 5) {
            System.err.println(
                "Usage: Client <host> <port> <N> <M> <Q> [tcpNoDelay=true] [outputFile]");
            System.exit(1);
        }

        String  host       = args[0];
        int     port       = Integer.parseInt(args[1]);
        int     N          = Integer.parseInt(args[2]);
        int     M          = Integer.parseInt(args[3]);
        int     Q          = Integer.parseInt(args[4]);
        boolean noDelay    = args.length > 5 ? Boolean.parseBoolean(args[5]) : true;
        String  outputFile = args.length > 6 ? args[6] : null;

        System.out.printf("[Client] host=%s port=%d N=%d M=%d Q=%d tcpNoDelay=%b%n",
                host, port, N, M, Q, noDelay);

        long[] byteCount  = new long[M];
        long[] avgTimeMs  = new long[M];

        Random rng = new Random();

        try (Socket s = new Socket(host, port)) {
            s.setTcpNoDelay(noDelay);

            DataOutputStream out = new DataOutputStream(
                    new BufferedOutputStream(s.getOutputStream()));
            BufferedReader   in  = new BufferedReader(
                    new InputStreamReader(s.getInputStream(), "UTF-8"));

            for (int k = 0; k < M; k++) {
                int payloadSize = N * k + 8;
                byteCount[k] = payloadSize;

                long totalMs = 0;

                for (int q = 0; q < Q; q++) {
                    // Fresh random payload every sub-iteration
                    byte[] payload = new byte[payloadSize];
                    rng.nextBytes(payload);

                    // --- measure from write to receipt of server reply ---
                    long t0 = System.currentTimeMillis();

                    // Send: length prefix + payload
                    out.writeInt(payloadSize);
                    out.write(payload);
                    out.flush();

                    // Wait for server response (one line)
                    in.readLine();   // discard – client does not print it

                    long t1 = System.currentTimeMillis();
                    totalMs += (t1 - t0);
                }

                avgTimeMs[k] = totalMs / Q;

                // Progress every 500 iterations
                if ((k + 1) % 500 == 0 || k == M - 1) {
                    System.out.printf("[Client] iter %d/%d  bytes=%d  avgMs=%d%n",
                            k + 1, M, byteCount[k], avgTimeMs[k]);
                }
            }
        }

        // --- output results ---
        PrintWriter pw;
        if (outputFile != null) {
            pw = new PrintWriter(new FileWriter(outputFile));
            System.out.println("[Client] Writing results to " + outputFile);
        } else {
            pw = new PrintWriter(new OutputStreamWriter(System.out));
        }

        pw.println("bytes,avg_time_ms");
        for (int k = 0; k < M; k++) {
            pw.printf("%d,%d%n", byteCount[k], avgTimeMs[k]);
        }
        pw.flush();
        if (outputFile != null) pw.close();

        System.out.println("[Client] Done.");
    }
}
