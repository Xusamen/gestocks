package com.cybersek.gestocks.Ticket;

import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.text.Font;

public class ApercuTicketController {

    @FXML
    private TextArea zoneApercuTicket;

    public void afficherApercu(DonneesTicket donnees) {
        zoneApercuTicket.setFont(Font.font("Consolas", 12));
        zoneApercuTicket.setEditable(false);
        TextTicketRenderer renderer = new TextTicketRenderer(ConfigPharmacie.parDefaut());
        zoneApercuTicket.setText(renderer.rendreEnTexte(donnees));
    }
}