package com.cybersek.gestocks.Ticket;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

public class DemoTicketSansImprimante {

    public static void main(String[] args) throws Exception {
        List<TicketCaisse.LigneTicket> lignes = List.of(
                new TicketCaisse.LigneTicket(
                        "ACENLAND 100MG COMP B/10",
                        new BigDecimal("750.00"),
                        1,
                        new BigDecimal("750.00")
                ),
                new TicketCaisse.LigneTicket(
                        "Preservatifs DUREX /BOITES/06/ SPECIAL EDITION",
                        new BigDecimal("2500.00"),
                        2,
                        new BigDecimal("5000.00")
                )
        );

        TicketCaisse ticket = new TicketCaisse(
                3L,
                "G2026REC00002",
                "2026-11-29 18:13:42",
                "Espece",
                lignes,
                new BigDecimal("5750.00"),
                new BigDecimal("6000.00"),
                new BigDecimal("750.00"),
                new BigDecimal("500.00")
        );

        DonneesTicket donnees = new DonneesTicket(ticket, "dev", "brigitte");
        ConfigPharmacie config = ConfigPharmacie.parDefaut();

        // 1. Aperçu texte 48 colonnes
        TextTicketRenderer textRenderer = new TextTicketRenderer(config);
        System.out.println(textRenderer.rendreEnTexte(donnees));

        // 2. Flux ESC/POS dans un .bin et en mémoire
        Path binPath = Path.of("target/ticket-test.bin");
        new FileEscPosTicketRenderer(binPath, config).render(donnees);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        new FileEscPosTicketRenderer(baos, config).render(donnees);
        System.out.println("Octets ESC/POS générés : " + baos.size() + " (fichier : " + binPath + ")");
    }
}