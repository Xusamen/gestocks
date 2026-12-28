package com.cybersek.gestocks;

import com.cybersek.gestocks.ModuleVente.Commande;
import com.cybersek.gestocks.ModuleVente.Encaissement;
import com.cybersek.gestocks.Ticket.ConfigPharmacie;
import com.cybersek.gestocks.Ticket.DonneesTicket;
import com.cybersek.gestocks.Ticket.EscPosTicketRenderer;
import com.cybersek.gestocks.Ticket.FileEscPosTicketRenderer;
import com.cybersek.gestocks.Ticket.VenteTicket;
import java.math.BigDecimal;
import java.nio.file.Path;
import javafx.fxml.FXML;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.TextField;
import javafx.scene.text.Text;

public class BoiteDialogueEncaissementVenteControleur {

    // Passer à true et renseigner le nom exact de l'imprimante thermique en production
    private static final boolean IMPRESSION_REELLE = false;
    private static final String NOM_IMPRIMANTE = "";

    @FXML
    private TextField champ_monnaie_rendu;

    @FXML
    private TextField champ_reduction_encaissement;

    @FXML
    private TextField champ_somme_verser;

    @FXML
    private ChoiceBox<String> choicebox_type_encaissement;

    @FXML
    private Text label_cout_total;

    private BigDecimal montantTotalOriginal = BigDecimal.ZERO;
    private long idVenteCourante = -1;

    private final VenteTicket ticketRepository = new VenteTicket();
    private final ConfigPharmacie configPharmacie = ConfigPharmacie.parDefaut();

    @FXML
    void initialize() {
        champ_monnaie_rendu.setEditable(false);

        champ_somme_verser.textProperty().addListener((observable, oldValue, newValue) -> recalculerMonnaie());
        champ_reduction_encaissement.textProperty().addListener((observable, oldValue, newValue) -> recalculerMonnaie());
    }

    public void chargerDonnees(long idVente) {
        this.idVenteCourante = idVente;
        BigDecimal montant = Commande.calculerMontantTotalCommande(idVente);
        if (montant != null) {
            montantTotalOriginal = montant;
            label_cout_total.setText(montantTotalOriginal.toPlainString());
            choicebox_type_encaissement.getItems().clear();
            choicebox_type_encaissement.getItems().addAll("Espece", "Mobile Money");
            choicebox_type_encaissement.setValue("Espece");
        }
    }

    @FXML
    void EncaisserClient() {
        if (idVenteCourante == -1) {
            System.err.println("Aucune vente active à encaisser.");
            return;
        }

        try {
            String typeEncaissement = choicebox_type_encaissement.getValue();
            if (typeEncaissement == null) {
                typeEncaissement = "Espece";
            }

            String texteSomme = champ_somme_verser.getText();
            if (texteSomme == null || texteSomme.trim().isEmpty()) {
                System.err.println("Veuillez saisir la somme versée.");
                return;
            }
            BigDecimal sommeVersee = new BigDecimal(texteSomme.trim());

            BigDecimal reduction = BigDecimal.ZERO;
            String texteReduction = champ_reduction_encaissement.getText();
            if (texteReduction != null && !texteReduction.trim().isEmpty()) {
                reduction = new BigDecimal(texteReduction.trim());
            }

            if (reduction.compareTo(montantTotalOriginal) > 0) {
                System.err.println("La réduction ne peut pas dépasser le montant total.");
                return;
            }

            BigDecimal montantFinal = montantTotalOriginal.subtract(reduction);
            if (montantFinal.compareTo(BigDecimal.ZERO) < 0) {
                montantFinal = BigDecimal.ZERO;
            }

            BigDecimal monnaieRendu = sommeVersee.subtract(montantFinal);
            if (monnaieRendu.compareTo(BigDecimal.ZERO) < 0) {
                System.err.println("Somme versée insuffisante !");
                return;
            }

            boolean succes = Encaissement.encaisserVente(
                    idVenteCourante,
                    typeEncaissement,
                    sommeVersee,
                    reduction,
                    montantTotalOriginal,
                    monnaieRendu,
                    NomUser.getIdUtilisateur()
            );

            if (succes) {
                long idVenteEncaissee = idVenteCourante;
                System.out.println("Paiement validé avec succès !");

                DonneesTicket donneesTicket = ticketRepository.recupererDonneesTicket(idVenteEncaissee);
                genererTicketApresEncaissement(donneesTicket, IMPRESSION_REELLE, NOM_IMPRIMANTE);

                idVenteCourante = -1;
                FenetreVenteProduitControleur.FermerBoiteDialogueEncaissementVente();
            } else {
                System.err.println("Échec de l'encaissement.");
            }

        } catch (NumberFormatException e) {
            System.err.println("Erreur de format dans les montants saisis : " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Erreur lors de la génération du ticket : " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    void FermerFenetre() {
        FenetreVenteProduitControleur.FermerBoiteDialogueEncaissementVente();
    }

    private void recalculerMonnaie() {
        try {
            String texteSomme = champ_somme_verser.getText();
            if (texteSomme == null || texteSomme.trim().isEmpty()) {
                champ_monnaie_rendu.clear();
                return;
            }
            BigDecimal sommeVersee = new BigDecimal(texteSomme.trim());

            BigDecimal montantFinal = montantTotalOriginal;
            String texteReduction = champ_reduction_encaissement.getText();
            if (texteReduction != null && !texteReduction.trim().isEmpty()) {
                BigDecimal reduction = new BigDecimal(texteReduction.trim());
                montantFinal = montantTotalOriginal.subtract(reduction);
                if (montantFinal.compareTo(BigDecimal.ZERO) < 0) {
                    montantFinal = BigDecimal.ZERO;
                }
            }

            BigDecimal monnaieRendue = sommeVersee.subtract(montantFinal);

            if (monnaieRendue.compareTo(BigDecimal.ZERO) >= 0) {
                champ_monnaie_rendu.setText(monnaieRendue.toPlainString());
            } else {
                champ_monnaie_rendu.setText("Montant insuffisant");
            }

        } catch (NumberFormatException e) {
            champ_monnaie_rendu.setText("");
        }
    }

    private void genererTicketApresEncaissement(DonneesTicket donneesTicket,
                                                 boolean impressionReelle,
                                                 String nomImprimante) throws Exception {
        if (impressionReelle && nomImprimante != null && !nomImprimante.isBlank()) {
            new EscPosTicketRenderer(nomImprimante, configPharmacie).render(donneesTicket);
        } else {
            Path fichierTestBin = Path.of("target/dernier-ticket-" + donneesTicket.getTicket().getIdVente() + ".bin");
            new FileEscPosTicketRenderer(fichierTestBin, configPharmacie).render(donneesTicket);
        }
    }
}