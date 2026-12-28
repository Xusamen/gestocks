package com.cybersek.gestocks.Ticket;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TicketRendererTest {

        private DonneesTicket exempleBase(List<TicketCaisse.LigneTicket> lignes,
                        BigDecimal total,
                        BigDecimal verse,
                        BigDecimal rendu,
                        BigDecimal reduction) {
                TicketCaisse ticket = new TicketCaisse(
                                10L,
                                "G2026REC00010",
                                "2026-11-30 10:15:00",
                                "Espece",
                                lignes,
                                total,
                                verse,
                                rendu,
                                reduction);
                return new DonneesTicket(ticket, "dev", "aubin");
        }

        @Test
        void aucuneLigneNeDepasse48Caracteres() {
                List<TicketCaisse.LigneTicket> lignes = List.of(
                                new TicketCaisse.LigneTicket(
                                                "ARTEMETHER-LUMEFANTRINE ISDA PL/6 BOITE DE COMPRIMES",
                                                new BigDecimal("1500.00"),
                                                2,
                                                new BigDecimal("3000.00")));
                TextTicketRenderer renderer = new TextTicketRenderer(ConfigPharmacie.parDefaut());
                String texte = renderer.rendreEnTexte(
                                exempleBase(lignes, new BigDecimal("3000"), new BigDecimal("5000"),
                                                new BigDecimal("2000"), BigDecimal.ZERO));

                for (String ligne : texte.split("\\R")) {
                        assertTrue(ligne.length() <= ConfigPharmacie.LARGEUR_COLONNES,
                                        "Ligne trop longue (" + ligne.length() + ") : " + ligne);
                }
        }

        @Test
        void libelleTresLongRetourPropre() {
                String libelleLong = "PRESERVATIFS DUREX /BOITES/06/ FORMULE ULTRA FIN PROTECTION RENFORCEE";
                List<TicketCaisse.LigneTicket> lignes = List.of(
                                new TicketCaisse.LigneTicket(libelleLong, new BigDecimal("2500"), 1,
                                                new BigDecimal("2500")));
                TextTicketRenderer renderer = new TextTicketRenderer(ConfigPharmacie.parDefaut());
                String texte = renderer.rendreEnTexte(
                                exempleBase(lignes, new BigDecimal("2500"), new BigDecimal("2500"), BigDecimal.ZERO,
                                                BigDecimal.ZERO));

                assertTrue(texte.contains("PRESERVATIFS DUREX /BOITES/06/"));
                assertTrue(texte.contains("RENFORCEE"));
        }

        @Test
        void ticketAvec50LignesEtPlus() {
                List<TicketCaisse.LigneTicket> lignes = new ArrayList<>();
                for (int i = 1; i <= 55; i++) {
                        lignes.add(new TicketCaisse.LigneTicket(
                                        "PRODUIT TEST #" + i,
                                        new BigDecimal("500"),
                                        1,
                                        new BigDecimal("500")));
                }
                TextTicketRenderer renderer = new TextTicketRenderer(ConfigPharmacie.parDefaut());
                String texte = renderer.rendreEnTexte(
                                exempleBase(lignes, new BigDecimal("27500"), new BigDecimal("30000"),
                                                new BigDecimal("2500"), BigDecimal.ZERO));

                assertTrue(texte.contains("PRODUIT TEST #1"));
                assertTrue(texte.contains("PRODUIT TEST #55"));
        }

        @Test
        void montantsDecimauxArrondisEnFcfa() {
                List<TicketCaisse.LigneTicket> lignes = List.of(
                                new TicketCaisse.LigneTicket("ITEM DECIMAL", new BigDecimal("1250.60"), 2,
                                                new BigDecimal("2501.20")));
                TextTicketRenderer renderer = new TextTicketRenderer(ConfigPharmacie.parDefaut());
                String texte = renderer.rendreEnTexte(
                                exempleBase(lignes, new BigDecimal("2501.20"), new BigDecimal("3000"),
                                                new BigDecimal("499"), BigDecimal.ZERO));

                assertTrue(texte.contains("2 501 F"));
                assertFalse(texte.contains("2501.20"));
        }

        @Test
        void reductionZeroEtReductionSuperieureAZero() {
                List<TicketCaisse.LigneTicket> lignes = List.of(
                                new TicketCaisse.LigneTicket("DOLIPRANE 1G", new BigDecimal("1000"), 2,
                                                new BigDecimal("2000")));
                TextTicketRenderer renderer = new TextTicketRenderer(ConfigPharmacie.parDefaut());

                String sansReduction = renderer.rendreEnTexte(
                                exempleBase(lignes, new BigDecimal("2000"), new BigDecimal("2000"), BigDecimal.ZERO,
                                                BigDecimal.ZERO));
                assertFalse(sansReduction.contains("Réduction :"));
                assertTrue(sansReduction.contains("TTC : 2 000 F"));

                String avecReduction = renderer.rendreEnTexte(
                                exempleBase(lignes, new BigDecimal("2000"), new BigDecimal("2000"),
                                                new BigDecimal("500"), new BigDecimal("500")));
                assertTrue(avecReduction.contains("Réduction :"));
                assertTrue(avecReduction.contains("TTC : 1 500 F"));
        }

        @Test
        void caracteresAccentuessansErreur() {
                List<TicketCaisse.LigneTicket> lignes = List.of(
                                new TicketCaisse.LigneTicket("GÉLULE ÉLIXIR BOÎTE", new BigDecimal("1200"), 1,
                                                new BigDecimal("1200")));
                TextTicketRenderer renderer = new TextTicketRenderer(ConfigPharmacie.parDefaut());
                String texte = renderer.rendreEnTexte(
                                exempleBase(lignes, new BigDecimal("1200"), new BigDecimal("1500"),
                                                new BigDecimal("300"), BigDecimal.ZERO));

                assertTrue(texte.contains("GÉLULE ÉLIXIR BOÎTE"));
        }

        @Test
        void fluxEscPosContientCoupeEtTexte() throws Exception {
                List<TicketCaisse.LigneTicket> lignes = List.of(
                                new TicketCaisse.LigneTicket("SMECTA B/10", new BigDecimal("1500"), 1,
                                                new BigDecimal("1500")));
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                new FileEscPosTicketRenderer(baos, ConfigPharmacie.parDefaut())
                                .render(exempleBase(lignes, new BigDecimal("1500"), new BigDecimal("1500"),
                                                BigDecimal.ZERO, BigDecimal.ZERO));

                byte[] bytes = baos.toByteArray();
                String contenuAscii = new String(bytes, StandardCharsets.ISO_8859_1);
                assertTrue(contenuAscii.contains("PHARMACIE WEND ZINKRE"));
                assertTrue(contenuAscii.contains("SMECTA B/10"));
                // Commande ESC/POS GS V (0x1D 0x56)
                assertTrue(contenuAscii.contains("\u001dV"), "Le flux ESC/POS doit contenir la commande GS V de coupe");
        }

        @Test
        void snapshotTicketTexte() {
                List<TicketCaisse.LigneTicket> lignes = List.of(
                                new TicketCaisse.LigneTicket("ACLAV 100/12,5 SUSP BUV", new BigDecimal("3500"), 1,
                                                new BigDecimal("3500")));
                TextTicketRenderer renderer = new TextTicketRenderer(ConfigPharmacie.parDefaut());
                String renduActuel = renderer.rendreEnTexte(
                                exempleBase(lignes, new BigDecimal("3500"), new BigDecimal("5000"),
                                                new BigDecimal("1500"), BigDecimal.ZERO));

                String referenceAttendue = String.join(System.lineSeparator(),
                                "PHARMACIE WEND ZINKRE",
                                "09 BP 1126 OUAGADOUGOU 09",
                                "TEL : 25 46 54 24 / 78 04 87 70",
                                "Reçu n° G2026REC00010           30/11/2026 10:15",
                                "Caissier(e) : dev - Vendeur(se) : aubin",
                                "------------------------------------------------",
                                "ACLAV 100/12,5 SUSP BUV",
                                "    3500 x 1                             3 500 F",
                                "------------------------------------------------",
                                "Cash : 3 500 F                     TTC : 3 500 F",
                                "Versé :                                  5 000 F",
                                "Rendu :                                  1 500 F",
                                "Espece",
                                "------------------------------------------------",
                                "MERCI POUR LA CONFIANCE & NOS SOUHAITS DE BONNE",
                                "SANTE");

                assertEquals(referenceAttendue, renduActuel);
        }
}