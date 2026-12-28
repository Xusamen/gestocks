package com.cybersek.gestocks.ModuleVente;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.cybersek.gestocks.App;
import com.cybersek.gestocks.StructureDonnee;
import com.cybersek.gestocks.StructureDonnee.BilanAnnuelComplet;
import com.cybersek.gestocks.StructureDonnee.DetailBilanMensuelProduit;
import com.cybersek.gestocks.StructureDonnee.EncaissementAnnuel;
import com.cybersek.gestocks.StructureDonnee.EtatStockAnnuel;
import com.cybersek.gestocks.StructureDonnee.InfoPDFBilanAnnuel;
import com.cybersek.gestocks.StructureDonnee.InfoPDFBilanJournalier;
import com.cybersek.gestocks.StructureDonnee.InfoPDFBilanMensuel;
import com.cybersek.gestocks.StructureDonnee.PerformanceVendeurAnnuelle;
import com.cybersek.gestocks.StructureDonnee.SyntheseAnnuelle;
import com.cybersek.gestocks.StructureDonnee.TableauBilanAnnuel;
import com.cybersek.gestocks.StructureDonnee.TableauBilanJournalier;
import com.cybersek.gestocks.StructureDonnee.TableauBilanMensuel;
import com.cybersek.gestocks.StructureDonnee.TotauxEncaissement;
import com.cybersek.gestocks.StructureDonnee.VenteMensuelleAnnuelle;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class BilanVente {

    public static ObservableList<Integer> listerAnneesDisponibles() {
        ObservableList<Integer> anneesList = FXCollections.observableArrayList();
        String query = "SELECT DISTINCT YEAR(date_vente) AS annee FROM vente WHERE statut = 'PAYEE' ORDER BY annee DESC";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query);
                ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                anneesList.add(rs.getInt("annee"));
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (années) : " + e.getMessage());
        }
        return anneesList;
    }

    public static ObservableList<TableauBilanJournalier> listerBilanJournalier(String dateFiltre) {
        ObservableList<TableauBilanJournalier> list = FXCollections.observableArrayList();

        StringBuilder query = new StringBuilder(
                "SELECT DATE(DATE_SUB(date_vente, INTERVAL 8 HOUR)) AS date_metier, " +
                        "       COALESCE(SUM(montant_total), 0) AS ca " +
                        "FROM vente " +
                        "WHERE statut = 'PAYEE' ");

        boolean hasFiltre = dateFiltre != null && !dateFiltre.trim().isEmpty();
        if (hasFiltre) {
            query.append("AND DATE_FORMAT(DATE_SUB(date_vente, INTERVAL 8 HOUR), '%d/%m/%Y') LIKE ? ");
        }
        query.append("GROUP BY DATE(DATE_SUB(date_vente, INTERVAL 8 HOUR)) " +
                "ORDER BY date_metier DESC");

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query.toString())) {

            if (hasFiltre) {
                pstmt.setString(1, "%" + dateFiltre.trim() + "%");
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    java.sql.Date sqlDate = rs.getDate("date_metier");
                    LocalDate date = sqlDate != null ? sqlDate.toLocalDate() : null;
                    BigDecimal ca = rs.getBigDecimal("ca");
                    if (ca == null) {
                        ca = BigDecimal.ZERO;
                    }
                    list.add(new TableauBilanJournalier(date, ca));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (bilan journalier) : " + e.getMessage());
            e.printStackTrace();
        }
        return list;
    }

    public static ObservableList<TableauBilanMensuel> listerBilanMensuel(int annee) {
        ObservableList<TableauBilanMensuel> list = FXCollections.observableArrayList();
        String query = "SELECT MONTH(date_vente) AS mois, SUM(montant_total) AS ca " +
                "FROM vente WHERE statut = 'PAYEE' AND YEAR(date_vente) = ? " +
                "GROUP BY MONTH(date_vente) ORDER BY mois ASC";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, annee);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int moisNum = rs.getInt("mois");
                    BigDecimal ca = rs.getBigDecimal("ca");
                    String moisNom = java.time.Month.of(moisNum).getDisplayName(java.time.format.TextStyle.FULL,
                            java.util.Locale.FRENCH);
                    list.add(new TableauBilanMensuel(moisNom, ca));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (bilan mensuel) : " + e.getMessage());
        }
        return list;
    }

    public static ObservableList<TableauBilanAnnuel> listerBilanAnnuel() {
        ObservableList<TableauBilanAnnuel> list = FXCollections.observableArrayList();
        String query = "SELECT YEAR(date_vente) AS annee, SUM(montant_total) AS ca " +
                "FROM vente WHERE statut = 'PAYEE' " +
                "GROUP BY YEAR(date_vente) ORDER BY annee DESC";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(query);
                ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                int annee = rs.getInt("annee");
                BigDecimal ca = rs.getBigDecimal("ca");
                list.add(new TableauBilanAnnuel(annee, ca));
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (bilan annuel) : " + e.getMessage());
        }
        return list;
    }

    public static ObservableList<StructureDonnee.LigneVenteJournalier> listerVentesJournalieresDetaillees(
            LocalDate dateCible) {
        ObservableList<StructureDonnee.LigneVenteJournalier> liste = FXCollections.observableArrayList();
        if (dateCible == null) {
            return liste;
        }

        String sql = "SELECT " +
                "    v.id AS id_vente, " +
                "    COALESCE(v.numero_recu, '-') AS numero_recu, " +
                "    CONCAT(COALESCE(uv.identifiant, '-'), '/', COALESCE(uc.identifiant, '-')) AS identifiant_binome, "
                +
                "    TIME(v.date_vente) AS heure_vente, " +
                "    COALESCE(v.type_encaissement, '-') AS type_encaissement, " +
                "    COALESCE(v.montant_total, 0) AS montant_total, " +
                "    COALESCE(v.statut, '-') AS statut_vente " +
                "FROM vente v " +
                "LEFT JOIN utilisateurs uv ON v.id_vendeur = uv.id_utilisateur " +
                "LEFT JOIN utilisateurs uc ON v.id_caissier = uc.id_utilisateur " +
                "WHERE v.date_vente >= CONCAT(?, ' 08:00:00') " +
                "  AND v.date_vente < CONCAT(DATE_ADD(?, INTERVAL 1 DAY), ' 08:00:00') " +
                "ORDER BY v.date_vente DESC, v.id DESC";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String dateStr = dateCible.toString();
            pstmt.setString(1, dateStr);
            pstmt.setString(2, dateStr);

            try (ResultSet rs = pstmt.executeQuery()) {
                DateTimeFormatter fmtHeure = DateTimeFormatter.ofPattern("HH:mm:ss");
                while (rs.next()) {
                    long idVente = rs.getLong("id_vente");
                    String numeroRecu = rs.getString("numero_recu");
                    String identifiantBinome = rs.getString("identifiant_binome");
                    Time sqlTime = rs.getTime("heure_vente");
                    String heureVente = sqlTime != null ? sqlTime.toLocalTime().format(fmtHeure) : "";
                    String typeEncaissement = rs.getString("type_encaissement");
                    BigDecimal montantTotal = rs.getBigDecimal("montant_total");
                    String statutVente = rs.getString("statut_vente");

                    liste.add(new StructureDonnee.LigneVenteJournalier(
                            idVente,
                            numeroRecu,
                            identifiantBinome,
                            heureVente,
                            typeEncaissement,
                            montantTotal,
                            statutVente));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (listerVentesJournalieresDetaillees) : " + e.getMessage());
            e.printStackTrace();
        }

        return liste;
    }

    /**
     * Récupère le stock exact d'un produit au début d'une date donnée
     * en consultant la table historique_mouvement_stock.
     */
    public static int getStockRestantPourDate(long idProduit, LocalDate dateCible) {
        // On cherche le dernier mouvement dont la date est <= dateCible 23:59:59
        // Le 'stock_apres' de ce mouvement correspond au stock exact de fin de cette
        // journée-là.
        // Le stock du matin = stock_apres + les mouvements de sortie de cette journée
        // après coup,
        // ou plus simplement : on prend le premier stock_avant de la journée, ou le
        // dernier stock_apres de la veille.

        String sql = "SELECT stock_apres FROM historique_mouvement_stock " +
                "WHERE id_produit = ? AND date_mouvement < ? " +
                "ORDER BY date_mouvement DESC, id_mouvement DESC LIMIT 1";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, idProduit);
            // On vise le début de la date cible (00:00:00)
            pstmt.setTimestamp(2, Timestamp.valueOf(dateCible.atStartOfDay()));

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("stock_apres");
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL lors du calcul du stock historique : " + e.getMessage());
        }

        // Si aucun mouvement antérieur n'est trouvé, on se replie sur le stock global
        // actuel
        return getStockRestantGlobal(idProduit);
    }

    public static int getStockRestantGlobal(long idProduit) {
        int totalRestant = 0;
        String sql = "SELECT SUM(quantite_restante) AS total FROM stocks WHERE id_produit = ?";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, idProduit);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    totalRestant = rs.getInt("total");
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur calcul stock restant global : " + e.getMessage());
        }
        return totalRestant;
    }

    public static List<InfoPDFBilanJournalier> listerProduitsVendusParJour(LocalDate dateCible) {
        List<InfoPDFBilanJournalier> listeBilan = new ArrayList<>();

        String sql = "SELECT " +
                "    CASE " +
                "        WHEN HOUR(v.date_vente) >= 8 AND HOUR(v.date_vente) < 14 THEN '08H - 14H' " +
                "        WHEN HOUR(v.date_vente) >= 14 AND HOUR(v.date_vente) < 20 THEN '14H - 20H' " +
                "        ELSE '20H - 08H' " +
                "    END AS plage_horaire, " +
                "    p.id_produit AS id_prod, " +
                "    p.libelle_produit AS nom_produit, " +
                "    SUM(c.quantite_produit) AS quantite_consomme, " +
                "    c.prix_unitaire AS prix_unitaire " +
                "FROM vente v " +
                "JOIN commande c ON c.id_vente = v.id " +
                "JOIN produit p ON c.id_produit = p.id_produit " +
                "WHERE v.statut = 'PAYEE' " +
                "  AND v.date_vente >= CONCAT(?, ' 08:00:00') " +
                "  AND v.date_vente < CONCAT(DATE_ADD(?, INTERVAL 1 DAY), ' 08:00:00') " +
                "GROUP BY plage_horaire, p.id_produit, p.libelle_produit, c.prix_unitaire " +
                "ORDER BY FIELD(plage_horaire, '08H - 14H', '14H - 20H', '20H - 08H'), p.libelle_produit ASC";

        Map<Long, Integer> stockCourantParProduit = new HashMap<>();
        String dateFormatee = dateCible.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String dateStr = dateCible.toString();
            pstmt.setString(1, dateStr);
            pstmt.setString(2, dateStr);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String plageHoraire = rs.getString("plage_horaire");
                    long idProduit = rs.getLong("id_prod");
                    String nomProduit = rs.getString("nom_produit");
                    int quantiteConsomme = rs.getInt("quantite_consomme");
                    BigDecimal prixUnitaire = rs.getBigDecimal("prix_unitaire");

                    int quantiteDepart;
                    int quantiteRestante;

                    if (!stockCourantParProduit.containsKey(idProduit)) {
                        int stockInitialJournee = getStockRestantPourDate(idProduit, dateCible);
                        quantiteDepart = stockInitialJournee + quantiteConsomme;
                    } else {
                        quantiteDepart = stockCourantParProduit.get(idProduit);
                    }

                    quantiteRestante = Math.max(0, quantiteDepart - quantiteConsomme);
                    stockCourantParProduit.put(idProduit, quantiteRestante);

                    String libelleBilan = plageHoraire + " || Date : " + dateFormatee;

                    InfoPDFBilanJournalier item = new InfoPDFBilanJournalier(
                            libelleBilan,
                            nomProduit,
                            quantiteDepart,
                            quantiteConsomme,
                            quantiteRestante,
                            prixUnitaire);

                    listeBilan.add(item);
                }
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL (Bilan journalier) : " + e.getMessage());
            e.printStackTrace();
        }

        return listeBilan;
    }

    public static Map<String, TotauxEncaissement> TotauxEncaissementParTranche(LocalDate dateCible) {
        Map<String, TotauxEncaissement> resultat = new LinkedHashMap<>();
        BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        resultat.put("08H-14H", new TotauxEncaissement(zero, zero, zero));
        resultat.put("14H-20H", new TotauxEncaissement(zero, zero, zero));
        resultat.put("20H-08H", new TotauxEncaissement(zero, zero, zero));
        resultat.put("TOTAL_JOUR", new TotauxEncaissement(zero, zero, zero));

        if (dateCible == null) {
            return resultat;
        }

        String sql = "SELECT " +
                "    CASE " +
                "        WHEN HOUR(v.date_vente) >= 8 AND HOUR(v.date_vente) < 14 THEN '08H-14H' " +
                "        WHEN HOUR(v.date_vente) >= 14 AND HOUR(v.date_vente) < 20 THEN '14H-20H' " +
                "        ELSE '20H-08H' " +
                "    END AS tranche, " +
                "    COALESCE(SUM(CASE " +
                "        WHEN UPPER(TRIM(COALESCE(v.type_encaissement, ''))) IN ('ESPECE', 'ESPECES', 'CASH') " +
                "        THEN v.montant_total ELSE 0 " +
                "    END), 0.00) AS total_especes, " +
                "    COALESCE(SUM(CASE " +
                "        WHEN UPPER(TRIM(COALESCE(v.type_encaissement, ''))) IN ('MOBILE_MONEY', 'MOBILE MONEY', 'OM', 'ORANGE MONEY', 'MOOV', 'MOOV MONEY', 'WAVE') "
                +
                "        THEN v.montant_total ELSE 0 " +
                "    END), 0.00) AS total_mobile_money, " +
                "    COALESCE(SUM(v.montant_total), 0.00) AS total_general " +
                "FROM vente v " +
                "WHERE v.statut = 'PAYEE' " +
                "  AND v.date_vente >= CONCAT(?, ' 08:00:00') " +
                "  AND v.date_vente < CONCAT(DATE_ADD(?, INTERVAL 1 DAY), ' 08:00:00') " +
                "GROUP BY tranche";

        BigDecimal sommeEspeces = zero;
        BigDecimal sommeMobileMoney = zero;
        BigDecimal sommeGenerale = zero;

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String dateStr = dateCible.toString();
            pstmt.setString(1, dateStr);
            pstmt.setString(2, dateStr);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String tranche = rs.getString("tranche");
                    BigDecimal especes = rs.getBigDecimal("total_especes").setScale(2, RoundingMode.HALF_UP);
                    BigDecimal mobileMoney = rs.getBigDecimal("total_mobile_money").setScale(2, RoundingMode.HALF_UP);
                    BigDecimal total = rs.getBigDecimal("total_general").setScale(2, RoundingMode.HALF_UP);

                    if (resultat.containsKey(tranche)) {
                        resultat.put(tranche, new TotauxEncaissement(especes, mobileMoney, total));
                        sommeEspeces = sommeEspeces.add(especes);
                        sommeMobileMoney = sommeMobileMoney.add(mobileMoney);
                        sommeGenerale = sommeGenerale.add(total);
                    }
                }
            }

            resultat.put("TOTAL_JOUR", new TotauxEncaissement(sommeEspeces, sommeMobileMoney, sommeGenerale));

        } catch (SQLException e) {
            System.err.println("Erreur SQL (Totaux encaissement par tranche) : " + e.getMessage());
            e.printStackTrace();
        }

        return resultat;
    }

    public static List<InfoPDFBilanMensuel> listerProduitsVendusParMois(int mois, int annee) {
        List<InfoPDFBilanMensuel> listeBilan = new ArrayList<>();

        String sql = """
                WITH debut_mois_8h AS (
                    SELECT STR_TO_DATE(
                        CONCAT(?, '-', LPAD(?, 2, '0'), '-01 08:00:00'),
                        '%Y-%m-%d %H:%i:%s'
                    ) AS date_pivot
                ),
                ventes_mois AS (
                    SELECT
                        c.id_produit,
                        c.prix_unitaire,
                        SUM(c.quantite_produit) AS quantite_consomme
                    FROM vente v
                    INNER JOIN commande c ON c.id_vente = v.id
                    WHERE v.statut = 'PAYEE'
                      AND MONTH(v.date_vente) = ?
                      AND YEAR(v.date_vente) = ?
                    GROUP BY c.id_produit, c.prix_unitaire
                ),
                stock_actif AS (
                    SELECT
                        s.id_produit,
                        COALESCE(SUM(s.quantite_restante), 0) AS total_restant
                    FROM stocks s
                    WHERE s.etat <> 'EXP'
                      AND s.date_peremp >= CURDATE()
                    GROUP BY s.id_produit
                ),
                dernier_mvt_avant_8h AS (
                    SELECT
                        h.id_produit,
                        h.stock_apres AS quantite_depart,
                        ROW_NUMBER() OVER (
                            PARTITION BY h.id_produit
                            ORDER BY h.date_mouvement DESC, h.id_mouvement DESC
                        ) AS rn
                    FROM historique_mouvement_stock h
                    CROSS JOIN debut_mois_8h dm
                    WHERE h.date_mouvement <= dm.date_pivot
                )
                SELECT
                    p.libelle_produit AS nom_produit,
                    COALESCE(d.quantite_depart, 0) AS quantite_depart,
                    vm.quantite_consomme,
                    COALESCE(sa.total_restant, 0) AS total_restant,
                    vm.prix_unitaire
                FROM ventes_mois vm
                INNER JOIN produit p ON p.id_produit = vm.id_produit
                LEFT JOIN stock_actif sa ON sa.id_produit = vm.id_produit
                LEFT JOIN dernier_mvt_avant_8h d
                       ON d.id_produit = vm.id_produit
                      AND d.rn = 1
                ORDER BY p.libelle_produit ASC
                """;

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, annee);
            pstmt.setInt(2, mois);
            pstmt.setInt(3, mois);
            pstmt.setInt(4, annee);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String nomProduit = rs.getString("nom_produit");
                    int quantiteDepart = rs.getInt("quantite_depart");
                    int quantiteConsomme = rs.getInt("quantite_consomme");
                    int quantiteRestante = rs.getInt("total_restant");
                    BigDecimal prixUnitaire = rs.getBigDecimal("prix_unitaire");

                    InfoPDFBilanMensuel item = new InfoPDFBilanMensuel(
                            nomProduit,
                            quantiteDepart,
                            quantiteConsomme,
                            quantiteRestante,
                            prixUnitaire);

                    listeBilan.add(item);
                }
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL (Bilan mensuel) : " + e.getMessage());
            e.printStackTrace();
        }

        return listeBilan;
    }

    public static TotauxEncaissement TotauxEncaissementMensuel(int mois, int annee) {
        LocalDate debutMois = LocalDate.of(annee, mois, 1);
        LocalDate debutMoisSuivant = debutMois.plusMonths(1);

        String debutStr = debutMois.toString() + " 08:00:00";
        String finStr = debutMoisSuivant.toString() + " 08:00:00";

        String sql = "SELECT " +
                "    COALESCE(SUM(CASE " +
                "        WHEN UPPER(TRIM(COALESCE(type_encaissement, ''))) LIKE '%ESPECE%' " +
                "          OR UPPER(TRIM(COALESCE(type_encaissement, ''))) LIKE '%CASH%' " +
                "        THEN montant_total ELSE 0 END), 0) AS total_especes, " +
                "    COALESCE(SUM(CASE " +
                "        WHEN UPPER(TRIM(COALESCE(type_encaissement, ''))) LIKE '%MOBILE%' " +
                "          OR UPPER(TRIM(COALESCE(type_encaissement, ''))) LIKE '%ORANGE%' " +
                "          OR UPPER(TRIM(COALESCE(type_encaissement, ''))) LIKE '%MOOV%' " +
                "          OR UPPER(TRIM(COALESCE(type_encaissement, ''))) LIKE '%WAVE%' " +
                "          OR UPPER(TRIM(COALESCE(type_encaissement, ''))) LIKE '%MTN%' " +
                "        THEN montant_total ELSE 0 END), 0) AS total_mobile_money, " +
                "    COALESCE(SUM(montant_total), 0) AS total_general " +
                "FROM vente " +
                "WHERE statut = 'PAYEE' " +
                "  AND date_vente >= ? " +
                "  AND date_vente < ?";

        BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        StructureDonnee.TotauxEncaissement totaux = new StructureDonnee.TotauxEncaissement(zero, zero, zero);

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, debutStr);
            pstmt.setString(2, finStr);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    BigDecimal rawEspeces = rs.getBigDecimal("total_especes");
                    BigDecimal rawMobileMoney = rs.getBigDecimal("total_mobile_money");
                    BigDecimal rawGeneral = rs.getBigDecimal("total_general");

                    BigDecimal especes = (rawEspeces != null) ? rawEspeces.setScale(2, RoundingMode.HALF_UP) : zero;
                    BigDecimal mobileMoney = (rawMobileMoney != null)
                            ? rawMobileMoney.setScale(2, RoundingMode.HALF_UP)
                            : zero;
                    BigDecimal general = (rawGeneral != null) ? rawGeneral.setScale(2, RoundingMode.HALF_UP) : zero;

                    totaux = new StructureDonnee.TotauxEncaissement(especes, mobileMoney, general);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (TotauxEncaissementMensuel) : " + e.getMessage());
            e.printStackTrace();
        }

        return totaux;
    }

    public static List<InfoPDFBilanAnnuel> listerProduitsVendusParAnnee(int annee) {
        List<InfoPDFBilanAnnuel> listeBilan = new ArrayList<>();

        String sql = "SELECT " +
                "    p.libelle_produit AS nom_produit, " +
                "    SUM(c.quantite_produit) AS quantite_consomme, " +
                "    c.prix_unitaire AS prix_unitaire, " +
                "    SUM(st.quantite_restante) AS total_restant " +
                "FROM vente v " +
                "JOIN commande c ON c.id_vente = v.id " +
                "JOIN produit p ON c.id_produit = p.id_produit " +
                "LEFT JOIN stocks st ON st.id_produit = p.id_produit " +
                "WHERE v.statut = 'PAYEE' " +
                "  AND YEAR(v.date_vente) = ? " +
                "GROUP BY p.id_produit, p.libelle_produit, c.prix_unitaire " +
                "ORDER BY p.libelle_produit ASC";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, annee);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String nomProduit = rs.getString("nom_produit");
                    int quantiteConsomme = rs.getInt("quantite_consomme");
                    BigDecimal prixUnitaire = rs.getBigDecimal("prix_unitaire");
                    int quantiteRestante = rs.getInt("total_restant");
                    int quantiteDepart = quantiteConsomme + quantiteRestante;

                    InfoPDFBilanAnnuel item = new InfoPDFBilanAnnuel(
                            nomProduit,
                            quantiteDepart,
                            quantiteConsomme,
                            quantiteRestante,
                            prixUnitaire);

                    listeBilan.add(item);
                }
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL (Bilan annuel) : " + e.getMessage());
            e.printStackTrace();
        }

        return listeBilan;
    }

    public static ObservableList<DetailBilanMensuelProduit> listerProduitsVendusMois(int annee, int mois) {
        ObservableList<DetailBilanMensuelProduit> listeBilan = FXCollections.observableArrayList();

        String requete = """
                SELECT
                    p.id_produit,
                    p.libelle_produit AS nom_produit,
                    COALESCE(SUM(c.quantite_produit), 0) AS total_vendu,
                    COALESCE(
                        SUM(c.cout_total) / NULLIF(SUM(c.quantite_produit), 0),
                        0.00
                    ) AS prix_unitaire,
                    COALESCE(SUM(c.cout_total), 0.00) AS prix_total
                FROM commande c
                INNER JOIN vente v ON v.id = c.id_vente
                INNER JOIN produit p ON p.id_produit = c.id_produit
                WHERE YEAR(v.date_vente) = ?
                  AND MONTH(v.date_vente) = ?
                  AND v.statut = 'PAYEE'
                GROUP BY p.id_produit, p.libelle_produit
                ORDER BY prix_total DESC, p.libelle_produit ASC
                """;

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(requete)) {

            pstmt.setInt(1, annee);
            pstmt.setInt(2, mois);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Long idProduit = rs.getLong("id_produit");
                    String nomProduit = rs.getString("nom_produit");
                    int totalVendu = rs.getInt("total_vendu");

                    BigDecimal prixUnitaire = rs.getBigDecimal("prix_unitaire");
                    prixUnitaire = (prixUnitaire != null)
                            ? prixUnitaire.setScale(2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO.setScale(2);

                    BigDecimal prixTotal = rs.getBigDecimal("prix_total");
                    prixTotal = (prixTotal != null)
                            ? prixTotal.setScale(2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO.setScale(2);

                    listeBilan.add(new DetailBilanMensuelProduit(
                            idProduit, nomProduit, totalVendu, prixUnitaire, prixTotal));
                }
            }

        } catch (SQLException e) {
            System.err.println("Erreur SQL lors du chargement du bilan mensuel : " + e.getMessage());
            e.printStackTrace();
        }

        return listeBilan;
    }

    public static ObservableList<StructureDonnee.LigneDetailPanier> listerDetailPanierVente(long idVente) {
        ObservableList<StructureDonnee.LigneDetailPanier> liste = FXCollections.observableArrayList();

        String sql = "SELECT " +
                "    COALESCE(p.libelle_produit, '-') AS nom_produit, " +
                "    c.quantite_produit AS quantite, " +
                "    c.prix_unitaire AS prix_unitaire, " +
                "    c.cout_total AS montant_total " +
                "FROM commande c " +
                "LEFT JOIN produit p ON c.id_produit = p.id_produit " +
                "WHERE c.id_vente = ? " +
                "ORDER BY c.id ASC";

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, idVente);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String nomProduit = rs.getString("nom_produit");
                    int quantite = rs.getInt("quantite");
                    BigDecimal prixUnitaire = rs.getBigDecimal("prix_unitaire");
                    BigDecimal montantTotal = rs.getBigDecimal("montant_total");

                    liste.add(new StructureDonnee.LigneDetailPanier(
                            nomProduit,
                            quantite,
                            prixUnitaire,
                            montantTotal));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (listerDetailPanierVente) : " + e.getMessage());
            e.printStackTrace();
        }

        return liste;
    }

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private static String borneDebutAnnee(int annee) {
        return annee + "-01-01 08:00:00";
    }

    private static String borneFinAnnee(int annee) {
        return (annee + 1) + "-01-01 08:00:00";
    }

    private static BigDecimal scale2(BigDecimal valeur) {
        return valeur != null ? valeur.setScale(2, RoundingMode.HALF_UP) : ZERO;
    }

    /**
     * 1. Synthèse financière annuelle (CA brut, remises, CA net, CAMV, marge brute,
     * panier moyen).
     */
    public static SyntheseAnnuelle getSyntheseAnnuelle(int annee, String statutFiltre) {
        String statut = (statutFiltre != null && !statutFiltre.isBlank()) ? statutFiltre : "PAYEE";
        String sql = """
                WITH ventes_annee AS (
                    SELECT v.id, v.montant_total, v.reduction_appliquer
                    FROM vente v
                    WHERE v.statut = ?
                      AND v.date_vente >= ?
                      AND v.date_vente < ?
                ),
                camv_annee AS (
                    SELECT COALESCE(SUM(c.quantite_produit * s.prix_achat_unitaire), 0) AS camv_estime
                    FROM commande c
                    JOIN ventes_annee va ON va.id = c.id_vente
                    LEFT JOIN stocks s ON s.id = c.id_stock_prov
                )
                SELECT
                    COUNT(*) AS nb_tickets,
                    COALESCE(SUM(va.montant_total + va.reduction_appliquer), 0) AS ca_brut,
                    COALESCE(SUM(va.reduction_appliquer), 0) AS total_remises,
                    COALESCE(SUM(va.montant_total), 0) AS ca_net,
                    (SELECT camv_estime FROM camv_annee) AS camv_estime,
                    COALESCE(SUM(va.montant_total), 0)
                        - (SELECT camv_estime FROM camv_annee) AS marge_brute_estimee,
                    COALESCE(AVG(va.montant_total), 0) AS panier_moyen
                FROM ventes_annee va
                """;

        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, statut);
            ps.setString(2, borneDebutAnnee(annee));
            ps.setString(3, borneFinAnnee(annee));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new SyntheseAnnuelle(
                            rs.getLong("nb_tickets"),
                            scale2(rs.getBigDecimal("ca_brut")),
                            scale2(rs.getBigDecimal("total_remises")),
                            scale2(rs.getBigDecimal("ca_net")),
                            scale2(rs.getBigDecimal("camv_estime")),
                            scale2(rs.getBigDecimal("marge_brute_estimee")),
                            scale2(rs.getBigDecimal("panier_moyen")));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (getSyntheseAnnuelle) : " + e.getMessage());
            e.printStackTrace();
        }

        return new SyntheseAnnuelle(0L, ZERO, ZERO, ZERO, ZERO, ZERO, ZERO);
    }

    /**
     * 2. Évolution mensuelle sur l'année (sans double comptage des lignes de
     * commande).
     */
    public static List<VenteMensuelleAnnuelle> getEvolutionMensuelle(int annee, String statutFiltre) {
        String statut = (statutFiltre != null && !statutFiltre.isBlank()) ? statutFiltre : "PAYEE";
        String sql = """
                WITH ventes_mois AS (
                    SELECT
                        v.id,
                        DATE_FORMAT(DATE_SUB(v.date_vente, INTERVAL 8 HOUR), '%Y-%m') AS mois_metier,
                        v.montant_total,
                        v.reduction_appliquer
                    FROM vente v
                    WHERE v.statut = ?
                      AND v.date_vente >= ?
                      AND v.date_vente < ?
                ),
                camv_mois AS (
                    SELECT
                        vm.mois_metier,
                        COALESCE(SUM(c.quantite_produit * s.prix_achat_unitaire), 0) AS camv_estime
                    FROM ventes_mois vm
                    LEFT JOIN commande c ON c.id_vente = vm.id
                    LEFT JOIN stocks s ON s.id = c.id_stock_prov
                    GROUP BY vm.mois_metier
                )
                SELECT
                    vm.mois_metier AS mois_metier,
                    COUNT(*) AS nb_tickets,
                    COALESCE(SUM(vm.montant_total), 0) AS ca_net,
                    COALESCE(MAX(cm.camv_estime), 0) AS camv_estime,
                    COALESCE(SUM(vm.montant_total), 0)
                        - COALESCE(MAX(cm.camv_estime), 0) AS marge_brute_estimee
                FROM ventes_mois vm
                LEFT JOIN camv_mois cm ON cm.mois_metier = vm.mois_metier
                GROUP BY vm.mois_metier
                ORDER BY vm.mois_metier ASC
                """;

        List<VenteMensuelleAnnuelle> liste = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, statut);
            ps.setString(2, borneDebutAnnee(annee));
            ps.setString(3, borneFinAnnee(annee));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new VenteMensuelleAnnuelle(
                            rs.getString("mois_metier"),
                            rs.getLong("nb_tickets"),
                            scale2(rs.getBigDecimal("ca_net")),
                            scale2(rs.getBigDecimal("camv_estime")),
                            scale2(rs.getBigDecimal("marge_brute_estimee"))));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (getEvolutionMensuelle) : " + e.getMessage());
            e.printStackTrace();
        }
        return liste;
    }

    /**
     * 3. Ventilation annuelle par mode d'encaissement.
     */
    public static List<EncaissementAnnuel> getVentilationEncaissements(int annee, String statutFiltre) {
        String statut = (statutFiltre != null && !statutFiltre.isBlank()) ? statutFiltre : "PAYEE";
        String sql = """
                SELECT
                    COALESCE(NULLIF(TRIM(v.type_encaissement), ''), 'NON_RENSEIGNE') AS mode_encaissement,
                    COUNT(*) AS nb_ventes,
                    COALESCE(SUM(v.montant_total), 0) AS ca_net
                FROM vente v
                WHERE v.statut = ?
                  AND v.date_vente >= ?
                  AND v.date_vente < ?
                GROUP BY mode_encaissement
                ORDER BY ca_net DESC
                """;

        List<EncaissementAnnuel> liste = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, statut);
            ps.setString(2, borneDebutAnnee(annee));
            ps.setString(3, borneFinAnnee(annee));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new EncaissementAnnuel(
                            rs.getString("mode_encaissement"),
                            rs.getLong("nb_ventes"),
                            scale2(rs.getBigDecimal("ca_net"))));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (getVentilationEncaissements) : " + e.getMessage());
            e.printStackTrace();
        }
        return liste;
    }

    /**
     * 4. Performance annuelle par vendeur.
     */
    public static List<PerformanceVendeurAnnuelle> getPerformanceVendeurs(int annee, String statutFiltre) {
        String statut = (statutFiltre != null && !statutFiltre.isBlank()) ? statutFiltre : "PAYEE";
        String sql = """
                SELECT
                    u.id_utilisateur,
                    COALESCE(u.identifiant, '-') AS identifiant,
                    TRIM(CONCAT(COALESCE(u.prenom, ''), ' ', COALESCE(u.nom, ''))) AS collaborateur,
                    COALESCE(u.fonction, '-') AS fonction,
                    COUNT(*) AS nb_tickets,
                    COALESCE(SUM(v.montant_total), 0) AS ca_net
                FROM vente v
                LEFT JOIN utilisateurs u ON u.id_utilisateur = v.id_vendeur
                WHERE v.statut = ?
                  AND v.date_vente >= ?
                  AND v.date_vente < ?
                GROUP BY u.id_utilisateur, u.identifiant, collaborateur, u.fonction
                ORDER BY ca_net DESC
                """;

        List<PerformanceVendeurAnnuelle> liste = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, statut);
            ps.setString(2, borneDebutAnnee(annee));
            ps.setString(3, borneFinAnnee(annee));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idRaw = rs.getInt("id_utilisateur");
                    Integer idUtilisateur = rs.wasNull() ? null : idRaw;
                    String nomComplet = rs.getString("collaborateur");
                    if (nomComplet == null || nomComplet.isBlank()) {
                        nomComplet = "-";
                    }
                    liste.add(new PerformanceVendeurAnnuelle(
                            idUtilisateur,
                            rs.getString("identifiant"),
                            nomComplet,
                            rs.getString("fonction"),
                            rs.getLong("nb_tickets"),
                            scale2(rs.getBigDecimal("ca_net"))));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (getPerformanceVendeurs) : " + e.getMessage());
            e.printStackTrace();
        }
        return liste;
    }

    /**
     * 5. État instantané des lots de stock (OK / EXP) et valorisation achat/vente.
     */
    public static List<EtatStockAnnuel> getEtatStocks() {
        String sql = """
                SELECT
                    s.etat,
                    COUNT(*) AS nb_lots,
                    COALESCE(SUM(s.quantite_restante), 0) AS unites_restantes,
                    COALESCE(SUM(s.quantite_restante * s.prix_achat_unitaire), 0) AS valeur_stock_achat,
                    COALESCE(SUM(s.quantite_restante * s.prix_vente_unitaire), 0) AS valeur_stock_vente
                FROM stocks s
                GROUP BY s.etat
                ORDER BY s.etat ASC
                """;

        List<EtatStockAnnuel> liste = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                liste.add(new EtatStockAnnuel(
                        rs.getString("etat"),
                        rs.getLong("nb_lots"),
                        rs.getLong("unites_restantes"),
                        scale2(rs.getBigDecimal("valeur_stock_achat")),
                        scale2(rs.getBigDecimal("valeur_stock_vente"))));
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (getEtatStocks) : " + e.getMessage());
            e.printStackTrace();
        }
        return liste;
    }

    /**
     * Agrégation complète en appelant les 5 fonctions distinctes.
     */
    public static BilanAnnuelComplet chargerBilanAnnuel(int annee, String statutFiltre) {
        String statut = (statutFiltre != null && !statutFiltre.isBlank()) ? statutFiltre : "PAYEE";
        return new BilanAnnuelComplet(
                annee,
                statut,
                getSyntheseAnnuelle(annee, statut),
                getEvolutionMensuelle(annee, statut),
                getVentilationEncaissements(annee, statut),
                getPerformanceVendeurs(annee, statut),
                getEtatStocks());
    }

    /**
     * Retourne les années métier distinctes présentes dans la table vente (coupure
     * 08:00).
     */
    public static List<Integer> listerAnneesDisponiblesBilanAnnuel(String statutFiltre) {
        String statut = (statutFiltre != null && !statutFiltre.isBlank()) ? statutFiltre : "PAYEE";
        String sql = """
                SELECT DISTINCT YEAR(DATE_SUB(v.date_vente, INTERVAL 8 HOUR)) AS annee_metier
                FROM vente v
                WHERE v.date_vente IS NOT NULL
                  AND v.statut = ?
                ORDER BY annee_metier DESC
                """;

        List<Integer> annees = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(App.url, App.utilisateur, App.motDePasse);
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, statut);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int annee = rs.getInt("annee_metier");
                    if (!rs.wasNull() && annee > 0) {
                        annees.add(annee);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL (listerAnneesDisponiblesBilanAnnuel) : " + e.getMessage());
            e.printStackTrace();
        }
        return annees;
    }

}