package com.cybersek.gestocks;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.text.Text;

public class BoiteDialogueBilanAnnuelControleur {

    @FXML
    private TableColumn<?, ?> colonne_nom_produit_annuel;

    @FXML
    private TableColumn<?, ?> colonne_prix_total_annuel;

    @FXML
    private TableColumn<?, ?> colonne_prix_unitaire_annuel;

    @FXML
    private TableColumn<?, ?> colonne_total_vendu_annuel;

    @FXML
    private Text label_chiffre_affaire;

    @FXML
    private TableView<?> tableau_bilan_annuel;

    @FXML
    void ImprimmerBilanAnnuel(ActionEvent event) {

    }

    @FXML
    void Fermer_Fenetre(ActionEvent event) {
        FenetreVenteProduitControleur.FermerBoiteDialogueBilanAnnuel();
    }

}
