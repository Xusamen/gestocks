package com.cybersek.gestocks.Ticket;

import com.cybersek.gestocks.App;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class VenteTicket {

    private static final String SQL_VENTE =
            "SELECT v.id, v.numero_recu, DATE_FORMAT(v.date_vente, '%Y-%m-%d %H:%i:%s') AS date_vente_fmt, " +
            "       v.type_encaissement, v.montant_total, v.montant_verser, v.monnaie_rendu, v.reduction_appliquer, " +
            "       uc.identifiant AS caissier_identifiant, uv.identifiant AS vendeur_identifiant " +
            "FROM vente v " +
            "LEFT JOIN utilisateurs uc ON v.id_caissier = uc.id_utilisateur " +
            "LEFT JOIN utilisateurs uv ON v.id_vendeur = uv.id_utilisateur " +
            "WHERE v.id = ?";

    private static final String SQL_LIGNES =
            "SELECT p.libelle_produit, c.prix_unitaire, c.quantite_produit, c.cout_total " +
            "FROM commande c " +
            "JOIN produit p ON c.id_produit = p.id_produit " +
            "WHERE c.id_vente = ? " +
            "ORDER BY c.id ASC";

    /**
     * Charge toutes les informations d'une vente depuis MySQL pour alimenter la génération du ticket.
     */
    public DonneesTicket recupererDonneesTicket(long idVente) throws SQLException {
        return recupererDonneesTicket(idVente, App.url, App.utilisateur, App.motDePasse);
    }

    public DonneesTicket recupererDonneesTicket(long idVente, String url, String user, String password)
            throws SQLException {
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            String numeroRecu = "";
            String dateVente = "";
            String typeEncaissement = "";
            BigDecimal montantTotal = BigDecimal.ZERO;
            BigDecimal montantVerser = BigDecimal.ZERO;
            BigDecimal monnaieRendu = BigDecimal.ZERO;
            BigDecimal reductionAppliquer = BigDecimal.ZERO;
            String caissier = "";
            String vendeur = "";

            try (PreparedStatement psVente = conn.prepareStatement(SQL_VENTE)) {
                psVente.setLong(1, idVente);
                try (ResultSet rs = psVente.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Vente introuvable pour id=" + idVente);
                    }
                    numeroRecu = rs.getString("numero_recu");
                    dateVente = rs.getString("date_vente_fmt");
                    typeEncaissement = rs.getString("type_encaissement");
                    montantTotal = nvl(rs.getBigDecimal("montant_total"));
                    montantVerser = nvl(rs.getBigDecimal("montant_verser"));
                    monnaieRendu = nvl(rs.getBigDecimal("monnaie_rendu"));
                    reductionAppliquer = nvl(rs.getBigDecimal("reduction_appliquer"));
                    caissier = rs.getString("caissier_identifiant");
                    vendeur = rs.getString("vendeur_identifiant");
                }
            }

            List<TicketCaisse.LigneTicket> lignes = new ArrayList<>();
            try (PreparedStatement psLignes = conn.prepareStatement(SQL_LIGNES)) {
                psLignes.setLong(1, idVente);
                try (ResultSet rsLignes = psLignes.executeQuery()) {
                    while (rsLignes.next()) {
                        lignes.add(new TicketCaisse.LigneTicket(
                                rsLignes.getString("libelle_produit"),
                                nvl(rsLignes.getBigDecimal("prix_unitaire")),
                                rsLignes.getInt("quantite_produit"),
                                nvl(rsLignes.getBigDecimal("cout_total"))
                        ));
                    }
                }
            }

            TicketCaisse ticket = new TicketCaisse(
                    idVente,
                    numeroRecu != null ? numeroRecu : "",
                    dateVente != null ? dateVente : "",
                    typeEncaissement != null ? typeEncaissement : "",
                    lignes,
                    montantTotal,
                    montantVerser,
                    monnaieRendu,
                    reductionAppliquer
            );

            return new DonneesTicket(ticket, caissier, vendeur);
        }
    }

    private BigDecimal nvl(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }
}