package com.server;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class ClientHandler extends Thread {

    private static final String[][] TIPI = {
            { "txt", "text/plain; charset=utf-8" },
            { "md", "text/markdown; charset=utf-8" },
            { "csv", "text/csv; charset=utf-8" },
    };

    private final Socket client;

    public ClientHandler(Socket client) {
        this.client = client;
    }

    @Override
    public void run() {
        try (Socket c = client) {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(
                    new OutputStreamWriter(c.getOutputStream(), StandardCharsets.UTF_8), true);

            String richiesta = in.readLine();
            if (richiesta == null) {
                return;
            }

            String pulita = richiesta.trim();
            if (pulita.isEmpty()) {
                out.println("400 Bad Request");
                out.println();
                return;
            }

            String[] parti = pulita.split("\\s+");
            if (!"LEGGI".equals(parti[0])) {
                out.println("501 Not Implemented");
                out.println();
                return;
            }

            boolean nomeAmmesso = parti.length == 2
                    && !parti[1].isEmpty()
                    && !parti[1].contains(".")
                    && !parti[1].contains("/")
                    && !parti[1].contains("\\");
            if (!nomeAmmesso) {
                out.println("400 Bad Request");
                out.println();
                return;
            }

            File file = null;
            String tipoMime = null;
            for (int i = 0; i < TIPI.length; i++) {
                String estensione = TIPI[i][0];
                File candidato = new File("documenti", parti[1] + "." + estensione);
                if (candidato.isFile()) {
                    file = candidato;
                    tipoMime = TIPI[i][1];
                    break;
                }
            }
            if (file == null) {
                out.println("404 Not Found");
                out.println();
                return;
            }

            try {
                byte[] dati = Files.readAllBytes(file.toPath());
                String contenuto = new String(dati, StandardCharsets.UTF_8);

                out.println("200 OK");
                out.println("Content-Type: " + tipoMime);
                out.println("Content-Length: " + dati.length);
                out.println();
                out.print(contenuto);
                out.flush();

            } catch (IOException e) {
                out.println("500 Internal Server Error");
                out.println();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
