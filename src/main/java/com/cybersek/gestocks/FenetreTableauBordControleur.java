package com.cybersek.gestocks;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.util.Duration;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
/**
 * FenetreTableauBordControleur
 */
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class FenetreTableauBordControleur {

    @FXML
    private ScrollPane ConteneurListeValidationPermis;

    @FXML
    private Text Stats_produit;

    @FXML
    private Text Stats_reussite;

    @FXML
    private Text Stats_traitement;

    @FXML
    private Button TBF_apercu;

    @FXML
    private Button TBF_apercu1;

    @FXML
    private Button TBF_apercu11;

    @FXML
    private Label TBF_date;

    @FXML
    private Label TBF_heure;

    @FXML
    private Text TBF_user_label;

    @FXML
    private Button boutonHide;

    @FXML
    private Button boutonHide1;

    @FXML
    private Button boutonHide11;

    @FXML
    private Button boutonLogout;

    @FXML
    private Button bouton_ouvrir_fenetre_changemdpAdmin;

    @FXML
    private Button bouton_ouvrir_fenetre_changemdpUsers;

    public void initialize() {
        new Thread(() -> {
            int produit_nombre = nombre_produit();
            javafx.application.Platform.runLater(() -> Stats_produit.setText(String.valueOf(produit_nombre)));
        }).start();

        new Thread(() -> {
            javafx.application.Platform.runLater(() -> TBF_user_label.setText(NomUser.getUserIdentifiant()));
        }).start();

        new Thread(() -> {
            Platform.runLater(() -> {
                DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
                DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");

                Runnable updateDateTime = () -> {
                    LocalDateTime currentDateTime = LocalDateTime.now();
                    String formattedDate = currentDateTime.format(dateFormatter);
                    String formattedTime = currentDateTime.format(timeFormatter);
                    TBF_date.setText(formattedDate);
                    TBF_heure.setText(formattedTime);
                };
                updateDateTime.run();
                Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> updateDateTime.run()));
                timeline.setCycleCount(Timeline.INDEFINITE);
                timeline.play();
            });
        }).start();

    }

    @FXML
    void Deconnexion(ActionEvent event) {
        try {
            App.setRoot("ConteneurPrincipal.fxml");
        } catch (IOException erreur) {
            System.err.println(erreur.getMessage());
        }

    }

    private static Stage BoiteDialogueModifierUtilisateurTB;

    public static void FermerBoiteDialogueModifierUtilisateurTB() {
        BoiteDialogueModifierUtilisateurTB.close();
    }

    @FXML
    void Ouvrir_fenetre_changer_mdp(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("BoiteDialogueModifierUtilisateurTB.fxml"));
            Parent root = loader.load();
            @SuppressWarnings("unused")
            BoiteDialogueModifierUtilisateurTBControleur controleur = loader.getController();
            Image icone = new Image(getClass().getResourceAsStream("/com/cybersek/gestocks/icone/user-settings.png"));
            controleur.chargerDonnees(NomUser.getIdUtilisateur());
            BoiteDialogueModifierUtilisateurTB = new Stage();
            BoiteDialogueModifierUtilisateurTB.getIcons().add(icone);
            BoiteDialogueModifierUtilisateurTB.setResizable(false);
            BoiteDialogueModifierUtilisateurTB.initModality(Modality.WINDOW_MODAL);
            BoiteDialogueModifierUtilisateurTB
                    .initOwner(((javafx.scene.Node) event.getSource()).getScene().getWindow());
            Scene scene = new Scene(root);
            BoiteDialogueModifierUtilisateurTB.setScene(scene);
            BoiteDialogueModifierUtilisateurTB.showAndWait();
        } catch (IOException erreur) {
            System.err.println(erreur.getMessage());
        }

    }

    private int nombre_produit() {
        int nombre = 0;
        String requete = "SELECT COUNT(*) FROM produit";
        try (Connection connection = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                Statement statement = connection.createStatement()) {
            ResultSet resultSet = statement.executeQuery(requete);
            if (resultSet.next()) {
                nombre = resultSet.getInt(1);
            }
            resultSet.close();
            statement.close();
            connection.close();
        } catch (SQLException erreur) {
            System.err.println(erreur.getMessage());
        }

        return nombre;
    }

}
