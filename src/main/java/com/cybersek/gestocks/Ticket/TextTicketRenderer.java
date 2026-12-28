package com.cybersek.gestocks.Ticket;

import java.util.List;

public class TextTicketRenderer implements TicketRenderer {

    private final TicketLayoutBuilder layoutBuilder;
    private String dernierTicketGenere = "";

    public TextTicketRenderer(ConfigPharmacie config) {
        this.layoutBuilder = new TicketLayoutBuilder(config);
    }

    @Override
    public void render(DonneesTicket donnees) {
        List<String> lignes = layoutBuilder.construireLignes(donnees);
        this.dernierTicketGenere = String.join(System.lineSeparator(), lignes);
    }

    public String rendreEnTexte(DonneesTicket donnees) {
        render(donnees);
        return dernierTicketGenere;
    }

    public String getDernierTicketGenere() {
        return dernierTicketGenere;
    }
}