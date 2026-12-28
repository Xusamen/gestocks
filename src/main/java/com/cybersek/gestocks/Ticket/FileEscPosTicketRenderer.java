package com.cybersek.gestocks.Ticket;

import java.io.BufferedOutputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.file.Path;

/**
 * Écrit le flux ESC/POS brut dans un fichier (.bin) ou un OutputStream sans imprimante.
 */
public class FileEscPosTicketRenderer implements TicketRenderer {

    private final OutputStream cibleExterne;
    private final Path cheminFichier;
    private final ConfigPharmacie config;

    public FileEscPosTicketRenderer(Path cheminFichier, ConfigPharmacie config) {
        this.cheminFichier = cheminFichier;
        this.cibleExterne = null;
        this.config = config;
    }

    public FileEscPosTicketRenderer(OutputStream cibleExterne, ConfigPharmacie config) {
        this.cibleExterne = cibleExterne;
        this.cheminFichier = null;
        this.config = config;
    }

    @Override
    public void render(DonneesTicket donnees) throws Exception {
        if (cibleExterne != null) {
            new StreamEscPosTicketRenderer(cibleExterne, config).render(donnees);
            return;
        }
        try (OutputStream fos = new BufferedOutputStream(new FileOutputStream(cheminFichier.toFile()))) {
            new StreamEscPosTicketRenderer(fos, config).render(donnees);
        }
    }
}