package com.cybersek.gestocks.Ticket;

import com.github.anastaciocintra.output.PrinterOutputStream;
import java.io.IOException;
import javax.print.PrintService;

/**
 * Envoie le ticket ESC/POS vers l'imprimante thermique 80 mm en production.
 */
public class EscPosTicketRenderer implements TicketRenderer {

    private final String nomImprimante;
    private final ConfigPharmacie config;

    public EscPosTicketRenderer(String nomImprimante, ConfigPharmacie config) {
        this.nomImprimante = nomImprimante;
        this.config = config;
    }

    @Override
    public void render(DonneesTicket donnees) throws Exception {
        PrintService service = PrinterOutputStream.getPrintServiceByName(nomImprimante);
        if (service == null) {
            throw new IOException("Imprimante introuvable : " + nomImprimante);
        }
        try (PrinterOutputStream pos = new PrinterOutputStream(service)) {
            new StreamEscPosTicketRenderer(pos, config).render(donnees);
        }
    }
}