package com.cybersek.gestocks;

import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.text.Text;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.cybersek.gestocks.ModuleVente.BilanVente;
import com.cybersek.gestocks.StructureDonnee.DetailBilanMensuelProduit;
import com.cybersek.gestocks.StructureDonnee.InfoPDFBilanMensuel;

public class BoiteDialogueBilanMensuelControleur {

    @FXML
    private TableColumn<DetailBilanMensuelProduit, String> colonne_nom_produit_mensuel;

    @FXML
    private TableColumn<DetailBilanMensuelProduit, BigDecimal> colonne_prix_total_mensuel;

    @FXML
    private TableColumn<DetailBilanMensuelProduit, BigDecimal> colonne_prix_unitaire_mensuel;

    @FXML
    private TableColumn<DetailBilanMensuelProduit, Integer> colonne_total_vendu_mensuel;

    @FXML
    private Text label_chiffre_affaire;

    @FXML
    private TableView<DetailBilanMensuelProduit> tableau_bilan_mensuel;

    private Integer moisActuel;
    private Integer anneeActuelle;

    @FXML
    public void initialize() {
        colonne_nom_produit_mensuel.setCellValueFactory(new PropertyValueFactory<>("nomProduit"));
        colonne_total_vendu_mensuel.setCellValueFactory(new PropertyValueFactory<>("totalVendu"));
        colonne_prix_unitaire_mensuel.setCellValueFactory(new PropertyValueFactory<>("prixUnitaire"));
        colonne_prix_total_mensuel.setCellValueFactory(new PropertyValueFactory<>("prixTotal"));
    }

    public void chargerBilanMensuel(int annee, int mois) {
        this.anneeActuelle = annee;
        this.moisActuel = mois;

        ObservableList<DetailBilanMensuelProduit> donnees = BilanVente.listerProduitsVendusMois(annee, mois);
        tableau_bilan_mensuel.setItems(donnees);

        BigDecimal chiffreAffaire = donnees.stream()
                .map(DetailBilanMensuelProduit::getPrixTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        label_chiffre_affaire.setText(chiffreAffaire.toPlainString() + " FCFA");
    }

    @FXML
    void ImprimmerBilanMensuel(ActionEvent event) {
        if (moisActuel == null || anneeActuelle == null) {
            return;
        }
        List<InfoPDFBilanMensuel> donneesPdf = BilanVente.listerProduitsVendusParMois(moisActuel, anneeActuelle);
        GenerateurPDF.BilanMensuelPdf(donneesPdf, moisActuel, anneeActuelle);
    }

    @FXML
    void Fermer_Fenetre(ActionEvent event) {
        FenetreVenteProduitControleur.FermerBoiteDialogueBilanMensuel();
    }
}