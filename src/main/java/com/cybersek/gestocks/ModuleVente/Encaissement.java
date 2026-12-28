package com.cybersek.gestocks.ModuleVente;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;

import com.cybersek.gestocks.App;
import com.cybersek.gestocks.Functions;
import com.cybersek.gestocks.NomUser;
import com.cybersek.gestocks.StructureDonnee.InfoEncaissement;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class Encaissement {

    public static ObservableList<InfoEncaissement> ListerTableauPourEncaissement() {
        ObservableList<InfoEncaissement> ventesList = FXCollections.observableArrayList();

        String query = "SELECT v.id AS id_vente, " +
                "DATE_FORMAT(v.date_vente, '%d/%m/%Y') AS date_f, " +
                "TIME_FORMAT(v.date_vente, '%H:%i:%s') AS heure_f, " +
                "GROUP_CONCAT(CONCAT(p.libelle_produit, ' x', c.quantite_produit) SEPARATOR ' || ') AS commande_client, "
                +
                "v.montant_total, v.statut " +
                "FROM vente v " +
                "LEFT JOIN commande c ON v.id = c.id_vente " +
                "LEFT JOIN produit p ON c.id_produit = p.id_produit " +
                "WHERE v.statut = 'EN_ATTENTE' " +
                "GROUP BY v.id, v.date_vente, v.montant_total, v.statut " +
                "ORDER BY v.date_vente ASC";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query);
                ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                long idVente = rs.getLong("id_vente");
                String dateVente = rs.getString("date_f");
                String heureVente = rs.getString("heure_f");
                String commandeClient = rs.getString("commande_client");
                BigDecimal montantTotal = rs.getBigDecimal("montant_total");
                String statutTransaction = rs.getString("statut");

                InfoEncaissement vente = new InfoEncaissement(
                        idVente, dateVente, heureVente,
                        commandeClient != null ? commandeClient : "Panier vide",
                        montantTotal,
                        statutTransaction);
                ventesList.add(vente);
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors du chargement des ventes en attente : " + e.getMessage());
            e.printStackTrace();
        }

        return ventesList;
    }

    public static boolean AnnulerEncaissement(long idVente) {
        // Redirige vers la méthode d'annulation robuste de la classe Commande qui gère
        // l'historique
        return Commande.annulerVenteEntiere(idVente);
    }

    public static boolean encaisserVente(long idVente, String typeEncaissement,
            BigDecimal montantVerser, BigDecimal reduction,
            BigDecimal montantTotalOriginal, BigDecimal monnaieRendu, int idCaissier) {

        int anneeCourante = LocalDate.now().getYear();
        String sqlCountRecu = "SELECT COUNT(*) FROM vente WHERE YEAR(date_vente) = ? AND numero_recu IS NOT NULL";

        String sqlUpdate = "UPDATE vente SET " +
                "id_caissier = ?, " +
                "type_encaissement = ?, " +
                "montant_total = ?, " +
                "montant_verser = ?, " +
                "monnaie_rendu = ?, " +
                "reduction_appliquer = ?, " +
                "numero_recu = ?, " +
                "statut = 'PAYEE' " +
                "WHERE id = ?";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse)) {
            conn.setAutoCommit(false);

            try {
                int sequenceNumber = 1;
                try (PreparedStatement pstmtCount = conn.prepareStatement(sqlCountRecu)) {
                    pstmtCount.setInt(1, anneeCourante);
                    try (ResultSet rs = pstmtCount.executeQuery()) {
                        if (rs.next()) {
                            sequenceNumber = rs.getInt(1) + 1;
                        }
                    }
                }

                String numeroRecu = String.format("G%dREC%05d", anneeCourante, sequenceNumber);

                try (PreparedStatement pstmt = conn.prepareStatement(sqlUpdate)) {
                    if (idCaissier > 0) {
                        pstmt.setInt(1, idCaissier);
                    } else {
                        pstmt.setNull(1, Types.INTEGER);
                    }

                    pstmt.setString(2, typeEncaissement);
                    pstmt.setBigDecimal(3, montantTotalOriginal);
                    pstmt.setBigDecimal(4, montantVerser);
                    pstmt.setBigDecimal(5, monnaieRendu);
                    pstmt.setBigDecimal(6, reduction != null ? reduction : BigDecimal.ZERO);
                    pstmt.setString(7, numeroRecu);
                    pstmt.setLong(8, idVente);

                    int rowsAffected = pstmt.executeUpdate();
                    if (rowsAffected > 0) {
                        conn.commit();
                        System.out.println("Encaissement réussi pour la vente #" + idVente + " - Reçu : " + numeroRecu);
                        return true;
                    } else {
                        conn.rollback();
                        return false;
                    }
                }

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de l'encaissement : " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
}