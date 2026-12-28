package com.cybersek.gestocks;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import com.cybersek.gestocks.ModuleVente.BilanVente;
import com.cybersek.gestocks.StructureDonnee.LigneDetailPanier;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.text.Text;

public class BoiteDialogueDetailPanierControleur {

    @FXML
    private TableColumn<LigneDetailPanier, BigDecimal> colonne_montant_total;

    @FXML
    private TableColumn<LigneDetailPanier, String> colonne_nom_produit;

    @FXML
    private TableColumn<LigneDetailPanier, BigDecimal> colonne_prix_public;

    @FXML
    private TableColumn<LigneDetailPanier, Integer> colonne_quantite;

    @FXML
    private Text label_montant_panier;

    @FXML
    private TableView<LigneDetailPanier> tableau_detail_panier;

    private final DecimalFormat formatMontant;

    public BoiteDialogueDetailPanierControleur() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        this.formatMontant = new DecimalFormat("#,##0.00", symbols);
    }

    @FXML
    public void initialize() {
        colonne_nom_produit.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNomProduit()));
        colonne_quantite.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getQuantite()).asObject());
        colonne_prix_public.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPrixUnitaire()));
        colonne_montant_total.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getMontantTotal()));

    }


    @FXML
    void FermerFenetre(ActionEvent event) {
        BoiteDialogueListeVenteJournalierControleur.FermerBoiteDialogueDetailPanier();
    }

    public void chargerDonnees(long idVente) {
        ObservableList<LigneDetailPanier> lignes = BilanVente.listerDetailPanierVente(idVente);
        tableau_detail_panier.setItems(lignes);

        BigDecimal totalPanier = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (LigneDetailPanier ligne : lignes) {
            if (ligne.getMontantTotal() != null) {
                totalPanier = totalPanier.add(ligne.getMontantTotal().setScale(2, RoundingMode.HALF_UP));
            }
        }

        label_montant_panier.setText(formatMontant.format(totalPanier) + " FCFA");
    }
}