package com.cybersek.gestocks;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import com.cybersek.gestocks.ModuleVente.BilanVente;
import com.cybersek.gestocks.StructureDonnee.LigneVenteJournalier;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Callback;

public class BoiteDialogueListeVenteJournalierControleur {

    @FXML
    private TableColumn<LigneVenteJournalier, Void> colonne_actions;

    @FXML
    private TableColumn<LigneVenteJournalier, String> colonne_heure;

    @FXML
    private TableColumn<LigneVenteJournalier, Long> colonne_id_vente;

    @FXML
    private TableColumn<LigneVenteJournalier, String> colonne_identifiant_cv;

    @FXML
    private TableColumn<LigneVenteJournalier, BigDecimal> colonne_montant_total;

    @FXML
    private TableColumn<LigneVenteJournalier, String> colonne_numero_recu;

    @FXML
    private TableColumn<LigneVenteJournalier, String> colonne_type_encaissement;

    @FXML
    private TableColumn<LigneVenteJournalier, String> colonne_statut_vente;

    @FXML
    private Text label_date;

    @FXML
    private Label lbl_ca_net_jour;

    @FXML
    private Label lbl_remises_jour;

    @FXML
    private Label lbl_nb_tickets_jour;

    @FXML
    private Label lbl_panier_moyen_jour;

    @FXML
    private Label lbl_resume_selection;

    @FXML
    private TableView<LigneVenteJournalier> tableau_liste_vente;

    private LocalDate dateCourante;

    private static Stage BoiteDialogueDetailPanier;

    @FXML
    public void initialize() {
        colonne_id_vente.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getIdVente()));
        colonne_numero_recu.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumeroRecu()));
        colonne_identifiant_cv.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIdentifiantBinome()));
        colonne_heure.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getHeureVente()));
        colonne_type_encaissement
                .setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTypeEncaissement()));
        colonne_montant_total.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getMontantTotal()));
        colonne_statut_vente.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatutVente()));

        formaterColonneFcfa(colonne_montant_total);
        action_bouton_liste_vente_journalier();
    }

    @FXML
    void FermerFenetre(ActionEvent event) {
        FenetreVenteProduitControleur.FermerBoiteDialogueListeVenteJournalier();
    }

    @FXML
    void ImprimmerBilanDetail(ActionEvent event) {
        LocalDate cible = (dateCourante != null) ? dateCourante : LocalDate.now();
        List<LigneVenteJournalier> ventes = tableau_liste_vente.getItems();
        if (ventes == null || ventes.isEmpty()) {
            ventes = BilanVente.listerVentesJournalieresDetaillees(cible);
        }
        GenerateurPDF.BilanJournalierDetailVentesPdf(ventes, cible);
    }

    public void chargerDonnees(LocalDate date) {
        this.dateCourante = (date != null) ? date : LocalDate.now();
        label_date.setText("Ventes du " + dateCourante.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

        ObservableList<LigneVenteJournalier> ventes = BilanVente.listerVentesJournalieresDetaillees(dateCourante);
        tableau_liste_vente.setItems(ventes);
        mettreAJourKpisJournalier(ventes);
    }

    private void mettreAJourKpisJournalier(List<LigneVenteJournalier> ventes) {
        long nbTicketsPayes = 0L;
        long nbTotalLignes = (ventes != null) ? ventes.size() : 0L;
        BigDecimal caNetPaye = BigDecimal.ZERO;

        if (ventes != null) {
            for (LigneVenteJournalier v : ventes) {
                String statut = v.getStatutVente();
                boolean estPayee = statut == null || statut.isBlank() || "PAYEE".equalsIgnoreCase(statut.trim());
                if (estPayee) {
                    nbTicketsPayes++;
                    if (v.getMontantTotal() != null) {
                        caNetPaye = caNetPaye.add(v.getMontantTotal());
                    }
                }
            }
        }

        BigDecimal panierMoyen = (nbTicketsPayes > 0)
                ? caNetPaye.divide(BigDecimal.valueOf(nbTicketsPayes), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        if (lbl_ca_net_jour != null) {
            lbl_ca_net_jour.setText(formatFcfa(caNetPaye));
        }
        if (lbl_remises_jour != null) {
            // À brancher sur un getter getReductionAppliquer() si disponible sur LigneVenteJournalier
            lbl_remises_jour.setText(formatFcfa(BigDecimal.ZERO));
        }
        if (lbl_nb_tickets_jour != null) {
            lbl_nb_tickets_jour.setText(String.valueOf(nbTicketsPayes));
        }
        if (lbl_panier_moyen_jour != null) {
            lbl_panier_moyen_jour.setText(formatFcfa(panierMoyen));
        }
        if (lbl_resume_selection != null) {
            lbl_resume_selection.setText(nbTotalLignes + " ligne(s) affichée(s) — " + nbTicketsPayes + " ticket(s) PAYEE");
        }
    }

    private void formaterColonneFcfa(TableColumn<LigneVenteJournalier, BigDecimal> colonne) {
        colonne.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(formatFcfa(item));
                    setAlignment(Pos.CENTER_RIGHT);
                }
            }
        });
    }

    private static String formatFcfa(BigDecimal valeur) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        BigDecimal v = (valeur != null) ? valeur.setScale(0, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        return df.format(v) + " FCFA";
    }

    public static void FermerBoiteDialogueDetailPanier() {
        if (BoiteDialogueDetailPanier != null) {
            BoiteDialogueDetailPanier.close();
        }
    }

    private void action_bouton_liste_vente_journalier() {
        Callback<TableColumn<LigneVenteJournalier, Void>, TableCell<LigneVenteJournalier, Void>> cellFactory = new Callback<>() {
            @Override
            public TableCell<LigneVenteJournalier, Void> call(final TableColumn<LigneVenteJournalier, Void> param) {
                return new TableCell<>() {
                    private final Button boutonDetailPanier = new Button("Détail Panier");
                    private final Button boutonImprimerRecu = new Button("Imprimer Reçu");

                    private final String baseStyle = "-fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 6 12; -fx-cursor: hand; -fx-font-size: 12px;";
                    private final String styleBleu = baseStyle + " -fx-background-color: #2d7dd2;";
                    private final String styleVert = baseStyle + " -fx-background-color: #4CAF50;";

                    {
                        setAlignment(Pos.CENTER);

                        boutonDetailPanier.setStyle(styleBleu);
                        boutonImprimerRecu.setStyle(styleVert);

                        boutonDetailPanier.setOnMouseEntered(
                                e -> boutonDetailPanier.setStyle(baseStyle + " -fx-background-color: #1a5bb8;"));
                        boutonDetailPanier.setOnMouseExited(e -> boutonDetailPanier.setStyle(styleBleu));

                        boutonImprimerRecu.setOnMouseEntered(
                                e -> boutonImprimerRecu.setStyle(baseStyle + " -fx-background-color: #43A047;"));
                        boutonImprimerRecu.setOnMouseExited(e -> boutonImprimerRecu.setStyle(styleVert));

                        // --- Action Détail Panier ---
                        boutonDetailPanier.setOnAction(event -> {
                            int idx = getIndex();
                            if (idx < 0 || idx >= getTableView().getItems().size()) {
                                return;
                            }
                            LigneVenteJournalier data = getTableView().getItems().get(idx);
                            try {
                                URL fxmlUrl = getClass().getResource("BoiteDialogueDetailPanier.fxml");
                                if (fxmlUrl == null) {
                                    System.err.println("FXML introuvable : BoiteDialogueDetailPanier.fxml");
                                    return;
                                }

                                FXMLLoader loader = new FXMLLoader(fxmlUrl);
                                Parent root = loader.load();
                                root.setStyle("-fx-background-color: white; -fx-background-radius: 15;");
                                root.setEffect(Functions.ArrierePlan());

                                StackPane contenaire = new StackPane(root);
                                contenaire.setStyle("-fx-background-color: white; -fx-background-radius: 20;");
                                contenaire.setPadding(new Insets(20));

                                BoiteDialogueDetailPanierControleur controleur = loader.getController();
                                controleur.chargerDonnees(data.getIdVente());

                                BoiteDialogueDetailPanier = new Stage();
                                BoiteDialogueDetailPanier.setResizable(false);
                                BoiteDialogueDetailPanier.initModality(Modality.APPLICATION_MODAL);
                                BoiteDialogueDetailPanier.initOwner(((Node) event.getSource()).getScene().getWindow());
                                BoiteDialogueDetailPanier.initStyle(StageStyle.TRANSPARENT);

                                Scene scene = new Scene(contenaire);
                                scene.setFill(Color.TRANSPARENT);
                                BoiteDialogueDetailPanier.setScene(scene);
                                BoiteDialogueDetailPanier.showAndWait();
                            } catch (Exception erreur) {
                                erreur.printStackTrace();
                            }
                        });

                        // --- Action Imprimer Reçu ---
                        boutonImprimerRecu.setOnAction(event -> {
                            int idx = getIndex();
                            if (idx < 0 || idx >= getTableView().getItems().size()) {
                                return;
                            }
                            LigneVenteJournalier data = getTableView().getItems().get(idx);
                            System.out.println("Impression reçu pour la vente ID : " + data.getIdVente());
                            try {
                                // Remplace par ta méthode réelle d'impression / génération PDF de reçu
                                // GenerateurPDF.imprimerRecuVente(data.getIdVente());
                            } catch (Exception erreur) {
                                System.err.println("Erreur impression reçu : " + erreur.getMessage());
                                erreur.printStackTrace();
                            }
                        });
                    }

                    @Override
                    public void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                            setGraphic(null);
                        } else {
                            if (!boutonDetailPanier.isHover()) {
                                boutonDetailPanier.setStyle(styleBleu);
                            }
                            if (!boutonImprimerRecu.isHover()) {
                                boutonImprimerRecu.setStyle(styleVert);
                            }
                            HBox box = new HBox(6, boutonDetailPanier, boutonImprimerRecu);
                            box.setAlignment(Pos.CENTER);
                            setGraphic(box);
                        }
                    }
                };
            }
        };

        colonne_actions.setCellFactory(cellFactory);
    }
}