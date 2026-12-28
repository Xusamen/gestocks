package com.cybersek.gestocks.Ticket;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Construit une seule fois les lignes formatées du ticket (48 colonnes max).
 */
public class TicketLayoutBuilder {

    private final int largeurColonnes;
    private final ConfigPharmacie config;

    public TicketLayoutBuilder(ConfigPharmacie config) {
        this(ConfigPharmacie.LARGEUR_COLONNES, config);
    }

    public TicketLayoutBuilder(int largeurColonnes, ConfigPharmacie config) {
        this.largeurColonnes = largeurColonnes;
        this.config = config != null ? config : ConfigPharmacie.parDefaut();
    }

    public List<String> construireLignes(DonneesTicket donnees) {
        TicketCaisse ticket = donnees.getTicket();
        List<String> lignes = new ArrayList<>();
        String sep = TicketFormatter.separer(largeurColonnes);

        // En-tête pharmacie
        for (String ligneEntete : config.getLignesEnTete()) {
            lignes.addAll(TicketFormatter.decouperLigne(ligneEntete, largeurColonnes));
        }

        String recuLabel = "Reçu n° " + (ticket.getNumeroRecu() != null ? ticket.getNumeroRecu() : "");
        String dateHeure = TicketFormatter.extraireDateJjMmAaaa(ticket.getDateVente())
                + " " + TicketFormatter.extraireHeureHhMm(ticket.getDateVente());
        lignes.add(TicketFormatter.alignerGaucheDroite(recuLabel, dateHeure.trim(), largeurColonnes));

        String agents = "Caissier(e) : " + donnees.getIdentifiantCaissier()
                + " - Vendeur(se) : " + donnees.getIdentifiantVendeur();
        lignes.addAll(TicketFormatter.decouperLigne(agents, largeurColonnes));

        // Produits
        if (ticket.getLignesProduits() != null) {
            for (TicketCaisse.LigneTicket item : ticket.getLignesProduits()) {
                lignes.add(sep);
                lignes.addAll(TicketFormatter.decouperLigne(item.getLibelleProduit(), largeurColonnes));

                String gaucheLigne = "    " + TicketFormatter.formaterNombre(item.getPrixUnitaire())
                        + " x " + item.getQuantite();
                String droiteLigne = TicketFormatter.formaterFcfa(item.getPrixTotalProduit());
                lignes.add(TicketFormatter.alignerGaucheDroite(gaucheLigne, droiteLigne, largeurColonnes));
            }
        }

        // Totaux : net à payer = montantTotal - reductionAppliquer
        BigDecimal totalBrut = ticket.getMontantTotal() != null ? ticket.getMontantTotal() : BigDecimal.ZERO;
        BigDecimal reduction = ticket.getReductionAppliquer() != null ? ticket.getReductionAppliquer() : BigDecimal.ZERO;
        BigDecimal netAPayer = totalBrut.subtract(reduction);
        if (netAPayer.compareTo(BigDecimal.ZERO) < 0) {
            netAPayer = BigDecimal.ZERO;
        }

        lignes.add(sep);
        String ligneCashTtc = TicketFormatter.alignerGaucheDroite(
                "Cash : " + TicketFormatter.formaterFcfa(totalBrut),
                "TTC : " + TicketFormatter.formaterFcfa(netAPayer),
                largeurColonnes
        );
        lignes.add(ligneCashTtc);

        if (reduction.compareTo(BigDecimal.ZERO) > 0) {
            lignes.add(TicketFormatter.alignerGaucheDroite(
                    "Réduction :",
                    TicketFormatter.formaterFcfa(reduction),
                    largeurColonnes
            ));
        }

        lignes.add(TicketFormatter.alignerGaucheDroite(
                "Versé :",
                TicketFormatter.formaterFcfa(ticket.getMontantVerser()),
                largeurColonnes
        ));
        lignes.add(TicketFormatter.alignerGaucheDroite(
                "Rendu :",
                TicketFormatter.formaterFcfa(ticket.getMonnaieRendu()),
                largeurColonnes
        ));

        String modePaiement = ticket.getTypeEncaissement() != null ? ticket.getTypeEncaissement() : "";
        lignes.addAll(TicketFormatter.decouperLigne(modePaiement, largeurColonnes));

        // Pied de ticket
        lignes.add(sep);
        lignes.addAll(TicketFormatter.decouperLigne(config.getPiedDePage(), largeurColonnes));

        // Vérification stricte de la largeur maximale
        for (int i = 0; i < lignes.size(); i++) {
            if (lignes.get(i).length() > largeurColonnes) {
                lignes.set(i, lignes.get(i).substring(0, largeurColonnes));
            }
        }
        return lignes;
    }

    public int getLargeurColonnes() {
        return largeurColonnes;
    }
}