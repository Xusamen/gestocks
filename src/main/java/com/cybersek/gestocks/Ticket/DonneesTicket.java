package com.cybersek.gestocks.Ticket;

/**
 * Regroupe le TicketCaisse et les identifiants utilisateurs issus de la base.
 */
public class DonneesTicket {
    private final TicketCaisse ticket;
    private final String identifiantCaissier;
    private final String identifiantVendeur;

    public DonneesTicket(TicketCaisse ticket, String identifiantCaissier, String identifiantVendeur) {
        this.ticket = ticket;
        this.identifiantCaissier = identifiantCaissier != null ? identifiantCaissier : "";
        this.identifiantVendeur = identifiantVendeur != null ? identifiantVendeur : "";
    }

    public TicketCaisse getTicket() {
        return ticket;
    }

    public String getIdentifiantCaissier() {
        return identifiantCaissier;
    }

    public String getIdentifiantVendeur() {
        return identifiantVendeur;
    }
}