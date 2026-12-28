package com.cybersek.gestocks.ModuleStocks;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.cybersek.gestocks.App;
import com.cybersek.gestocks.StructureDonnee.AlerteLot;
import com.cybersek.gestocks.StructureDonnee.InfoProduit;
import com.cybersek.gestocks.StructureDonnee.Produit;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class GestionProduit {

    public static ObservableList<Produit> listerProduits() {
        ObservableList<Produit> produits = FXCollections.observableArrayList();
        String query = "SELECT id_produit, libelle_produit, unite, date_creation FROM produit";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                Long id = rs.getLong("id_produit");
                String libelle = rs.getString("libelle_produit");
                String unite = rs.getString("unite");
                Timestamp timestamp = rs.getTimestamp("date_creation");
                LocalDateTime date = timestamp != null ? timestamp.toLocalDateTime() : null;

                produits.add(new Produit(id, libelle, unite, date));
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors du chargement des produits : " + e.getMessage());
            e.printStackTrace();
        }

        return produits;
    }

    public static Produit rechercherProduitParId(Long idRecherche) {
        String query = "SELECT id_produit, libelle_produit, unite, date_creation FROM produit WHERE id_produit = ?";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setLong(1, idRecherche);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Long id = rs.getLong("id_produit");
                    String libelle = rs.getString("libelle_produit");
                    String unite = rs.getString("unite");
                    Timestamp timestamp = rs.getTimestamp("date_creation");
                    LocalDateTime date = timestamp != null ? timestamp.toLocalDateTime() : null;
                    return new Produit(id, libelle, unite, date);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de la recherche du produit par ID : " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    public static BigDecimal[] rechercherDerniersPrixStock(Long idProduit) {
        String query = "SELECT prix_achat_unitaire, prix_vente_unitaire "
                + "FROM stocks WHERE id_produit = ? "
                + "ORDER BY date_appro DESC, id DESC LIMIT 1";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setLong(1, idProduit);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    BigDecimal prixAchat = rs.getBigDecimal("prix_achat_unitaire");
                    BigDecimal prixVente = rs.getBigDecimal("prix_vente_unitaire");
                    return new BigDecimal[] { prixAchat, prixVente };
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de la récupération des prix du dernier lot : " + e.getMessage());
            e.printStackTrace();
        }

        return null;
    }

    public static boolean modifierProduit(Long idProduit, String nouveauLibelle, String nouvelUnite) {
        String query = "UPDATE produit SET libelle_produit = ?, unite = ? WHERE id_produit = ?";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, nouveauLibelle);
            pstmt.setString(2, nouvelUnite);
            pstmt.setLong(3, idProduit);

            int lignesAffectees = pstmt.executeUpdate();
            return lignesAffectees > 0;

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de la modification du produit : " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static ObservableList<InfoProduit> listerInfosStocksParProduit(Long idProduit) {
        ObservableList<InfoProduit> listeInfos = FXCollections.observableArrayList();
        String query = "SELECT s.id, s.date_appro, s.date_peremp, s.prix_achat_unitaire, s.prix_vente_unitaire, "
                + "s.quantite_appro, s.quantite_restante, p.unite, s.etat "
                + "FROM stocks s JOIN produit p ON p.id_produit = s.id_produit "
                + "WHERE s.id_produit = ? ORDER BY s.date_appro DESC";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setLong(1, idProduit);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Long idStock = rs.getLong("id");
                    LocalDate dateAppro = rs.getDate("date_appro").toLocalDate();
                    LocalDate datePeremp = rs.getDate("date_peremp").toLocalDate();
                    BigDecimal prixAchat = rs.getBigDecimal("prix_achat_unitaire");
                    BigDecimal prixVente = rs.getBigDecimal("prix_vente_unitaire");
                    int qteAppro = rs.getInt("quantite_appro");
                    int qteRestante = rs.getInt("quantite_restante");
                    String unite = rs.getString("unite");
                    String etat = rs.getString("etat");

                    listeInfos.add(new InfoProduit(idStock, dateAppro, datePeremp, prixAchat, prixVente, qteAppro,
                            qteRestante, unite, etat));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL lors du chargement des infos de stocks : " + e.getMessage());
            e.printStackTrace();
        }

        return listeInfos;
    }

    public static InfoProduit listerInfosProduit(Long idProduit) {
        InfoProduit resultat = null;
        String query = "SELECT s.id, s.date_appro, s.date_peremp, s.prix_achat_unitaire, s.prix_vente_unitaire, "
                + "s.quantite_appro, s.quantite_restante, p.unite, s.etat "
                + "FROM stocks s JOIN produit p ON p.id_produit = s.id_produit "
                + "WHERE s.id_produit = ? ORDER BY s.date_appro DESC";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setLong(1, idProduit);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Long idStock = rs.getLong("id");
                    LocalDate dateAppro = rs.getDate("date_appro").toLocalDate();
                    LocalDate datePeremp = rs.getDate("date_peremp").toLocalDate();
                    BigDecimal prixAchat = rs.getBigDecimal("prix_achat_unitaire");
                    BigDecimal prixVente = rs.getBigDecimal("prix_vente_unitaire");
                    int qteAppro = rs.getInt("quantite_appro");
                    int qteRestante = rs.getInt("quantite_restante");
                    String unite = rs.getString("unite");
                    String etat = rs.getString("etat");

                    resultat = new InfoProduit(idStock, dateAppro, datePeremp, prixAchat, prixVente, qteAppro,
                            qteRestante, unite, etat);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL lors du chargement des infos de stocks : " + e.getMessage());
            e.printStackTrace();
        }

        return resultat;
    }

    /**
     * Ajoute un stock (approvisionnement) et enregistre une ENTREE dans
     * l'historique des mouvements.
     */
    public static boolean ajouterStock(Long idProduit, LocalDate dateAppro, LocalDate datePeremp,
            BigDecimal prixAchat, int quantiteAppro, BigDecimal prixVente) {

        String sqlStock = "INSERT INTO stocks (id_produit, date_appro, date_peremp, prix_achat_unitaire, quantite_appro, prix_vente_unitaire, quantite_restante) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlGetStockAvant = "SELECT COALESCE(SUM(quantite_restante), 0) AS total FROM stocks WHERE id_produit = ?";
        String sqlHistorique = "INSERT INTO historique_mouvement_stock (id_produit, id_stock, type_mouvement, quantite, stock_avant, stock_apres, motif) "
                + "VALUES (?, ?, 'ENTREE', ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse)) {
            conn.setAutoCommit(false); // Début de la transaction

            // 1. Calculer le stock total avant l'approvisionnement
            int stockAvant = 0;
            try (PreparedStatement pstmtAvant = conn.prepareStatement(sqlGetStockAvant)) {
                pstmtAvant.setLong(1, idProduit);
                try (ResultSet rs = pstmtAvant.executeQuery()) {
                    if (rs.next()) {
                        stockAvant = rs.getInt("total");
                    }
                }
            }

            // 2. Insérer le lot de stock et récupérer son ID généré
            Long idStockGenere = null;
            try (PreparedStatement pstmtStock = conn.prepareStatement(sqlStock, Statement.RETURN_GENERATED_KEYS)) {
                pstmtStock.setLong(1, idProduit);
                pstmtStock.setDate(2, java.sql.Date.valueOf(dateAppro));
                pstmtStock.setDate(3, java.sql.Date.valueOf(datePeremp));
                pstmtStock.setBigDecimal(4, prixAchat);
                pstmtStock.setInt(5, quantiteAppro);
                pstmtStock.setBigDecimal(6, prixVente);
                pstmtStock.setInt(7, quantiteAppro); // quantite_restante = quantite_appro à la création

                int lignes = pstmtStock.executeUpdate();
                if (lignes == 0) {
                    conn.rollback();
                    return false;
                }

                try (ResultSet generatedKeys = pstmtStock.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        idStockGenere = generatedKeys.getLong(1);
                    } else {
                        conn.rollback();
                        return false;
                    }
                }
            }

            int stockApres = stockAvant + quantiteAppro;

            // 3. Enregistrer le mouvement d'ENTREE dans l'historique
            try (PreparedStatement pstmtHisto = conn.prepareStatement(sqlHistorique)) {
                pstmtHisto.setLong(1, idProduit);
                pstmtHisto.setLong(2, idStockGenere);
                pstmtHisto.setInt(3, quantiteAppro);
                pstmtHisto.setInt(4, stockAvant);
                pstmtHisto.setInt(5, stockApres);
                pstmtHisto.setString(6, "Approvisionnement stock (Lot #" + idStockGenere + ")");

                pstmtHisto.executeUpdate();
            }

            conn.commit(); // Validation de la transaction
            return true;

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de l'ajout du stock et de son historique : " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static boolean insererProduit(String libelle, String unite) {
        String query = "INSERT INTO produit (libelle_produit, unite) VALUES (?, ?)";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, libelle);
            pstmt.setString(2, unite);

            int lignesAffectees = pstmt.executeUpdate();
            return lignesAffectees > 0;

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de l'insertion du produit : " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static ObservableList<AlerteLot> recupererLotsProchesExpiration() {
        ObservableList<AlerteLot> listeAlertes = FXCollections.observableArrayList();

        String requete = """
                WITH lots_ordonnes AS (
                    SELECT
                        s.id AS id_stock,
                        s.id_produit,
                        s.date_appro,
                        s.date_peremp,
                        s.quantite_restante,
                        s.etat,
                        ROW_NUMBER() OVER (
                            PARTITION BY s.id_produit
                            ORDER BY s.date_appro ASC, s.id ASC
                        ) AS numero_lot
                    FROM stocks s
                )
                SELECT
                    lo.id_stock,
                    p.id_produit,
                    p.libelle_produit AS nom_produit,
                    lo.numero_lot,
                    DATE_FORMAT(lo.date_appro, '%d/%m/%Y') AS date_approv,
                    DATE_FORMAT(lo.date_peremp, '%d/%m/%Y') AS date_exp,
                    DATEDIFF(lo.date_peremp, CURDATE()) AS jours_restants
                FROM lots_ordonnes lo
                INNER JOIN produit p ON p.id_produit = lo.id_produit
                WHERE lo.quantite_restante > 0
                  AND lo.etat <> 'EXP'
                  AND lo.date_peremp >= CURDATE()
                  AND lo.date_peremp <= DATE_ADD(CURDATE(), INTERVAL 1 MONTH)
                ORDER BY lo.date_peremp ASC, p.libelle_produit ASC
                """;

        try (Connection connexion = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement statement = connexion.prepareStatement(requete);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                AlerteLot alerte = new AlerteLot(
                        resultSet.getLong("id_produit"),
                        resultSet.getLong("id_stock"),
                        resultSet.getString("nom_produit"),
                        resultSet.getInt("numero_lot"),
                        resultSet.getString("date_approv"),
                        resultSet.getString("date_exp"),
                        resultSet.getInt("jours_restants"));
                listeAlertes.add(alerte);
            }

        } catch (SQLException e) {
            System.err.println("Erreur lors du chargement des alertes de péremption : " + e.getMessage());
        }

        return listeAlertes;
    }

    public static boolean passerLotEnExpire(long idStock) {
        String requete = "UPDATE stocks SET etat = 'EXP' WHERE id = ? AND etat = 'OK'";

        try (Connection connexion = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement statement = connexion.prepareStatement(requete)) {

            statement.setLong(1, idStock);
            int lignesModifiees = statement.executeUpdate();
            return lignesModifiees > 0;

        } catch (SQLException e) {
            System.err.println("Erreur lors du passage du lot #" + idStock + " en état EXP : " + e.getMessage());
            return false;
        }
    }
}