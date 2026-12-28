package com.cybersek.gestocks.ModuleVente;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

import com.cybersek.gestocks.App;
import com.cybersek.gestocks.Functions;
import com.cybersek.gestocks.StructureDonnee.CommandeDetails;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class Commande {

    /**
     * Crée une vente en état INTERROMPUE en enregistrant l'ID du vendeur connecté.
     */
    public static long creerVente(int idVendeur) {
        String sql = "INSERT INTO vente (id_vendeur, statut) VALUES (?, 'INTERROMPUE')";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            if (idVendeur > 0) {
                pstmt.setInt(1, idVendeur);
            } else {
                pstmt.setNull(1, Types.INTEGER);
            }

            pstmt.executeUpdate();

            try (ResultSet rs = pstmt.getGeneratedKeys()) {
                if (rs.next()) {
                    long idVente = rs.getLong(1);
                    System.out.println(
                            "Vente initialisée en état INTERROMPUE, ID : " + idVente + ", vendeur : " + idVendeur);
                    return idVente;
                }
                System.err.println("Échec de la création de la vente : aucun ID généré.");
                return -1;
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de la création de la vente : " + e.getMessage());
            e.printStackTrace();
            return -1;
        }
    }

    public static boolean ajouterProduitCommande(long idVente, long idProduit, int quantiteDemandee,
            BigDecimal prixUnitaire) {
        String sqlSelectStock = "SELECT id, quantite_restante FROM stocks "
                + "WHERE id_produit = ? AND quantite_restante > 0 AND date_peremp >= CURDATE() "
                + "AND COALESCE(etat, 'OK') <> 'EXP' "
                + "ORDER BY date_appro ASC, date_peremp ASC LIMIT 1 FOR UPDATE";
        String sqlUpdateStock = "UPDATE stocks SET quantite_restante = ? WHERE id = ?";
        String sqlGetStockTotal = "SELECT COALESCE(SUM(quantite_restante), 0) AS total FROM stocks "
                + "WHERE id_produit = ? AND quantite_restante > 0 AND date_peremp >= CURDATE() "
                + "AND COALESCE(etat, 'OK') <> 'EXP'";
        String sqlCommande = "INSERT INTO commande (id_vente, id_produit, id_stock_prov, quantite_produit, prix_unitaire, cout_total) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String sqlUpdateVente = "UPDATE vente SET montant_total = "
                + "(SELECT COALESCE(SUM(cout_total), 0) FROM commande WHERE id_vente = ?) WHERE id = ?";
        String sqlHistorique = "INSERT INTO historique_mouvement_stock "
                + "(id_produit, id_stock, type_mouvement, quantite, stock_avant, stock_apres, motif) "
                + "VALUES (?, ?, 'SORTIE', ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse)) {
            conn.setAutoCommit(false);

            try {
                long idStockSource = -1;
                int qteRestanteLot = 0;

                // ÉTAPE 1 : Trouver le lot source valide (FIFO + non périmé + non EXP)
                try (PreparedStatement pstmtSel = conn.prepareStatement(sqlSelectStock)) {
                    pstmtSel.setLong(1, idProduit);
                    try (ResultSet rs = pstmtSel.executeQuery()) {
                        if (rs.next()) {
                            idStockSource = rs.getLong("id");
                            qteRestanteLot = rs.getInt("quantite_restante");
                        }
                    }
                }

                if (idStockSource == -1 || qteRestanteLot < quantiteDemandee) {
                    conn.rollback();
                    System.err.println(
                            "Stock insuffisant, lot en statut EXP ou produit périmé pour le produit ID " + idProduit);
                    Functions.Alerte_erreur("Stocks Insuffisant");
                    return false;
                }

                // Récupérer le stock vendable global avant la sortie pour l'historique
                int stockAvant = 0;
                try (PreparedStatement pstmtAvant = conn.prepareStatement(sqlGetStockTotal)) {
                    pstmtAvant.setLong(1, idProduit);
                    try (ResultSet rs = pstmtAvant.executeQuery()) {
                        if (rs.next()) {
                            stockAvant = rs.getInt("total");
                        }
                    }
                }

                // ÉTAPE 2 : Décrémenter ce stock précis
                int nouvelleQteStock = qteRestanteLot - quantiteDemandee;
                try (PreparedStatement pstmtUp = conn.prepareStatement(sqlUpdateStock)) {
                    pstmtUp.setInt(1, nouvelleQteStock);
                    pstmtUp.setLong(2, idStockSource);
                    pstmtUp.executeUpdate();
                }

                // ÉTAPE 3 : Insérer la commande
                BigDecimal coutTotal = BigDecimal.valueOf(quantiteDemandee).multiply(prixUnitaire);
                try (PreparedStatement pstmtCmd = conn.prepareStatement(sqlCommande)) {
                    pstmtCmd.setLong(1, idVente);
                    pstmtCmd.setLong(2, idProduit);
                    pstmtCmd.setLong(3, idStockSource);
                    pstmtCmd.setInt(4, quantiteDemandee);
                    pstmtCmd.setBigDecimal(5, prixUnitaire);
                    pstmtCmd.setBigDecimal(6, coutTotal);
                    pstmtCmd.executeUpdate();
                }

                int stockApres = stockAvant - quantiteDemandee;

                // ÉTAPE 4 : Enregistrer le mouvement de SORTIE dans l'historique
                try (PreparedStatement pstmtHisto = conn.prepareStatement(sqlHistorique)) {
                    pstmtHisto.setLong(1, idProduit);
                    pstmtHisto.setLong(2, idStockSource);
                    pstmtHisto.setInt(3, quantiteDemandee);
                    pstmtHisto.setInt(4, stockAvant);
                    pstmtHisto.setInt(5, stockApres);
                    pstmtHisto.setString(6, "Vente (Panier) - Vente #" + idVente);
                    pstmtHisto.executeUpdate();
                }

                // ÉTAPE 5 : Mettre à jour le montant total de la vente
                try (PreparedStatement pstmtUpVente = conn.prepareStatement(sqlUpdateVente)) {
                    pstmtUpVente.setLong(1, idVente);
                    pstmtUpVente.setLong(2, idVente);
                    pstmtUpVente.executeUpdate();
                }

                conn.commit();
                System.out.println("Commande ajoutée avec succès depuis le lot stock ID: " + idStockSource);
                return true;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de l'ajout de la commande : " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static ObservableList<CommandeDetails> listerCommandesParVente(long idVente) {
        ObservableList<CommandeDetails> listeCommandes = FXCollections.observableArrayList();

        String query = "SELECT c.id, c.id_produit, p.libelle_produit, c.quantite_produit, c.prix_unitaire, c.cout_total "
                + "FROM commande c "
                + "JOIN produit p ON c.id_produit = p.id_produit "
                + "WHERE c.id_vente = ?";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setLong(1, idVente);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    long idCommande = rs.getLong("id");
                    long idProduit = rs.getLong("id_produit");
                    String libelleProduit = rs.getString("libelle_produit");
                    int quantite = rs.getInt("quantite_produit");
                    BigDecimal prixUnitaire = rs.getBigDecimal("prix_unitaire");
                    BigDecimal coutTotal = rs.getBigDecimal("cout_total");

                    CommandeDetails ligne = new CommandeDetails(
                            idCommande, idProduit, libelleProduit, quantite, prixUnitaire, coutTotal);
                    listeCommandes.add(ligne);
                }
            }

        } catch (SQLException e) {
            System.err.println(
                    "Erreur SQL lors de la récupération des commandes de la vente " + idVente + " : " + e.getMessage());
            e.printStackTrace();
        }

        return listeCommandes;
    }

    public static boolean annulerVenteEntiere(long idVente) {
        String sqlGetCommandes = "SELECT c.id_produit, c.id_stock_prov, c.quantite_produit FROM commande c WHERE c.id_vente = ?";
        String sqlUpdateVente = "UPDATE vente SET statut = 'ANNULEE', montant_total = 0.00 WHERE id = ?";
        String sqlRestaurerStock = "UPDATE stocks SET quantite_restante = LEAST(quantite_appro, quantite_restante + ?) WHERE id = ?";
        String sqlGetStockTotal = "SELECT COALESCE(SUM(quantite_restante), 0) AS total FROM stocks WHERE id_produit = ?";
        String sqlHistorique = "INSERT INTO historique_mouvement_stock (id_produit, id_stock, type_mouvement, quantite, stock_avant, stock_apres, motif) "
                + "VALUES (?, ?, 'ENTREE', ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse)) {
            conn.setAutoCommit(false);

            try {
                try (PreparedStatement pstmtGetCmds = conn.prepareStatement(sqlGetCommandes);
                        PreparedStatement pstmtStock = conn.prepareStatement(sqlRestaurerStock);
                        PreparedStatement pstmtAvant = conn.prepareStatement(sqlGetStockTotal);
                        PreparedStatement pstmtHisto = conn.prepareStatement(sqlHistorique)) {

                    pstmtGetCmds.setLong(1, idVente);
                    try (ResultSet rs = pstmtGetCmds.executeQuery()) {
                        while (rs.next()) {
                            long idProduit = rs.getLong("id_produit");
                            long idStockProv = rs.getLong("id_stock_prov");
                            int quantite = rs.getInt("quantite_produit");

                            // Récupérer le stock avant restauration
                            int stockAvant = 0;
                            pstmtAvant.setLong(1, idProduit);
                            try (ResultSet rsStock = pstmtAvant.executeQuery()) {
                                if (rsStock.next()) {
                                    stockAvant = rsStock.getInt("total");
                                }
                            }

                            // Restaurer le stock
                            pstmtStock.setInt(1, quantite);
                            pstmtStock.setLong(2, idStockProv);
                            pstmtStock.executeUpdate();

                            int stockApres = stockAvant + quantite;

                            // Tracer le mouvement d'ENTREE (annulation)
                            pstmtHisto.setLong(1, idProduit);
                            pstmtHisto.setLong(2, idStockProv);
                            pstmtHisto.setInt(3, quantite);
                            pstmtHisto.setInt(4, stockAvant);
                            pstmtHisto.setInt(5, stockApres);
                            pstmtHisto.setString(6, "Annulation vente entière #" + idVente);
                            pstmtHisto.executeUpdate();
                        }
                    }
                }

                int lignesAffectees = 0;
                try (PreparedStatement pstmtVente = conn.prepareStatement(sqlUpdateVente)) {
                    pstmtVente.setLong(1, idVente);
                    lignesAffectees = pstmtVente.executeUpdate();
                }

                if (lignesAffectees == 0) {
                    conn.rollback();
                    System.err.println("Vente introuvable (ID: " + idVente + ")");
                    return false;
                }

                conn.commit();
                System.out
                        .println("Vente #" + idVente + " annulée et tous les stocks d'origine restaurés avec succès.");
                return true;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de l'annulation de la vente : " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static boolean retirerProduitCommande(long idCommande) {
        String sqlGetInfos = "SELECT c.id_vente, c.id_produit, c.id_stock_prov, c.quantite_produit FROM commande c WHERE c.id = ?";
        String sqlDelete = "DELETE FROM commande WHERE id = ?";
        String sqlUpdateVente = "UPDATE vente SET montant_total = (SELECT COALESCE(SUM(cout_total), 0) FROM commande WHERE id_vente = ?) WHERE id = ?";
        String sqlRestaurerStock = "UPDATE stocks SET quantite_restante = LEAST(quantite_appro, quantite_restante + ?) WHERE id = ?";
        String sqlGetStockTotal = "SELECT COALESCE(SUM(quantite_restante), 0) AS total FROM stocks WHERE id_produit = ?";
        String sqlHistorique = "INSERT INTO historique_mouvement_stock (id_produit, id_stock, type_mouvement, quantite, stock_avant, stock_apres, motif) "
                + "VALUES (?, ?, 'ENTREE', ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse)) {
            conn.setAutoCommit(false);
            long idVente = -1;
            long idProduit = -1;
            long idStock = -1;
            int quantiteARestituer = 0;

            try {
                try (PreparedStatement pstmtGet = conn.prepareStatement(sqlGetInfos)) {
                    pstmtGet.setLong(1, idCommande);
                    try (ResultSet rs = pstmtGet.executeQuery()) {
                        if (rs.next()) {
                            idVente = rs.getLong("id_vente");
                            idProduit = rs.getLong("id_produit");
                            idStock = rs.getLong("id_stock_prov");
                            quantiteARestituer = rs.getInt("quantite_produit");
                        } else {
                            System.err.println("Ligne de commande introuvable (ID: " + idCommande + ")");
                            return false;
                        }
                    }
                }

                // Récupérer le stock avant
                int stockAvant = 0;
                try (PreparedStatement pstmtAvant = conn.prepareStatement(sqlGetStockTotal)) {
                    pstmtAvant.setLong(1, idProduit);
                    try (ResultSet rs = pstmtAvant.executeQuery()) {
                        if (rs.next()) {
                            stockAvant = rs.getInt("total");
                        }
                    }
                }

                // Remettre dans le lot d'origine
                try (PreparedStatement pstmtStock = conn.prepareStatement(sqlRestaurerStock)) {
                    pstmtStock.setInt(1, quantiteARestituer);
                    pstmtStock.setLong(2, idStock);
                    pstmtStock.executeUpdate();
                }

                int stockApres = stockAvant + quantiteARestituer;

                // Tracer l'ENTREE (retrait d'un article du panier)
                try (PreparedStatement pstmtHisto = conn.prepareStatement(sqlHistorique)) {
                    pstmtHisto.setLong(1, idProduit);
                    pstmtHisto.setLong(2, idStock);
                    pstmtHisto.setInt(3, quantiteARestituer);
                    pstmtHisto.setInt(4, stockAvant);
                    pstmtHisto.setInt(5, stockApres);
                    pstmtHisto.setString(6, "Retrait article du panier (Ligne #" + idCommande + ")");
                    pstmtHisto.executeUpdate();
                }

                // Supprimer la ligne de commande
                try (PreparedStatement pstmtDelete = conn.prepareStatement(sqlDelete)) {
                    pstmtDelete.setLong(1, idCommande);
                    pstmtDelete.executeUpdate();
                }

                // Mettre à jour le montant total
                try (PreparedStatement pstmtUpdate = conn.prepareStatement(sqlUpdateVente)) {
                    pstmtUpdate.setLong(1, idVente);
                    pstmtUpdate.setLong(2, idVente);
                    pstmtUpdate.executeUpdate();
                }

                conn.commit();
                System.out.println("Produit retiré et stock restitué avec succès dans le lot d'origine (Stock ID: "
                        + idStock + ").");
                return true;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors du retrait du produit : " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static boolean ValiderCommandeVente(long idVente) {
        String sqlCheck = "SELECT statut, montant_total FROM vente WHERE id = ?";
        String sqlUpdate = "UPDATE vente SET statut = 'EN_ATTENTE' WHERE id = ?";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse)) {
            conn.setAutoCommit(false);

            try {
                try (PreparedStatement pstmtCheck = conn.prepareStatement(sqlCheck)) {
                    pstmtCheck.setLong(1, idVente);
                    try (ResultSet rs = pstmtCheck.executeQuery()) {
                        if (rs.next()) {
                            String statut = rs.getString("statut");
                            BigDecimal montantTotal = rs.getBigDecimal("montant_total");

                            if (!"INTERROMPUE".equals(statut)) {
                                System.err.println("Impossible de valider : la vente n'est pas à l'état INTERROMPUE.");
                                conn.rollback();
                                return false;
                            }

                            if (montantTotal.compareTo(BigDecimal.ZERO) <= 0) {
                                System.err.println("Impossible de valider : le panier est vide.");
                                conn.rollback();
                                return false;
                            }
                        } else {
                            System.err.println("Vente introuvable (ID: " + idVente + ")");
                            conn.rollback();
                            return false;
                        }
                    }
                }

                try (PreparedStatement pstmtUpdate = conn.prepareStatement(sqlUpdate)) {
                    pstmtUpdate.setLong(1, idVente);
                    pstmtUpdate.executeUpdate();
                }

                conn.commit();
                System.out.println("Vente #" + idVente + " passée à l'état EN_ATTENTE de paiement.");
                return true;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors du passage de la vente en EN_ATTENTE : " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static BigDecimal calculerMontantTotalCommande(long idVente) {
        String sqlCalculEtUpdate = "UPDATE vente SET montant_total = (" +
                "    SELECT COALESCE(SUM(cout_total), 0.00) " +
                "    FROM commande " +
                "    WHERE id_vente = ? " +
                ") WHERE id = ?";

        String sqlGetMontant = "SELECT montant_total FROM vente WHERE id = ?";
        BigDecimal montantTotal = BigDecimal.ZERO;

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse)) {
            conn.setAutoCommit(false);

            try {
                try (PreparedStatement pstmtUpdate = conn.prepareStatement(sqlCalculEtUpdate)) {
                    pstmtUpdate.setLong(1, idVente);
                    pstmtUpdate.setLong(2, idVente);
                    pstmtUpdate.executeUpdate();
                }

                try (PreparedStatement pstmtGet = conn.prepareStatement(sqlGetMontant)) {
                    pstmtGet.setLong(1, idVente);
                    try (ResultSet rs = pstmtGet.executeQuery()) {
                        if (rs.next()) {
                            montantTotal = rs.getBigDecimal("montant_total");
                            if (montantTotal == null) {
                                montantTotal = BigDecimal.ZERO;
                            }
                        }
                    }
                }

                conn.commit();
                return montantTotal;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors du calcul du montant total : " + e.getMessage());
            e.printStackTrace();
            return BigDecimal.ZERO;
        }
    }
}
