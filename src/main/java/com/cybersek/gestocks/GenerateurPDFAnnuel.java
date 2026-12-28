package com.cybersek.gestocks; // Adapte au package exact de GenerateurPDF

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.apache.pdfbox.Loader; // PDFBox 3.x
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import com.cybersek.gestocks.FenetreVenteProduitControleur.OptionsPdfBilanAnnuel;
import com.cybersek.gestocks.StructureDonnee.BilanAnnuelComplet;
import com.cybersek.gestocks.StructureDonnee.EncaissementAnnuel;
import com.cybersek.gestocks.StructureDonnee.EtatStockAnnuel;
import com.cybersek.gestocks.StructureDonnee.PerformanceVendeurAnnuelle;
import com.cybersek.gestocks.StructureDonnee.SyntheseAnnuelle;
import com.cybersek.gestocks.StructureDonnee.VenteMensuelleAnnuelle;

public class GenerateurPDFAnnuel {

    // Palette Blue Glacier / Steel Blue
    private static final Color STEEL_BLUE = new Color(0x2B, 0x5B, 0x84); // En-têtes & accents forts
    private static final Color BLUE_GLACIER = new Color(0xE8, 0xF2, 0xF8); // Fonds doux & zébrage
    private static final Color GLACIER_BORDER = new Color(0xB8, 0xD0, 0xE2); // Bordures fines
    private static final Color TEXT_DARK = new Color(0x1E, 0x29, 0x3B); // Texte principal
    private static final Color TEXT_MUTED = new Color(0x47, 0x55, 0x69); // Sous-titres / métadonnées
    private static final Color ROW_ALT = new Color(0xF5, 0xF9, 0xFC); // Ligne alternée

    private static final float MARGIN_X = 40f;
    private static final float MARGIN_TOP = 45f;
    private static final float MARGIN_BOTTOM = 50f;
    private static final float ROW_HEIGHT_BILAN_ANNUEL = 20f;

    private static final PDType1Font FONT_REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font FONT_BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    /**
     * Génère le PDF sélectif du bilan annuel selon les options cochées dans l'UI.
     *
     * @return le fichier PDF généré, ou null en cas d'erreur / aucune section
     *         sélectionnée.
     */
    public static File BilanAnnuelPdf(BilanAnnuelComplet bilan, OptionsPdfBilanAnnuel options) {
        if (bilan == null || options == null || !options.auMoinsUneSection()) {
            return null;
        }

        File dossier = new File(System.getProperty("user.home"), "Documents\\GESTOCKS\\Bilans\\Annuel");
        if (!dossier.exists() && !dossier.mkdirs()) {
            dossier = new File(".");
        }

        String horodatage = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        File fichierSortie = new File(dossier, "Bilan_Annuel_" + bilan.annee() + "_" + horodatage + ".pdf");
        String cheminFichier = fichierSortie.getAbsolutePath();

        try (PDDocument doc = new PDDocument()) {
            PdfCursor cursor = new PdfCursor(doc, bilan.annee(), bilan.statutFiltre());

            if (options.synthese()) {
                dessinerSynthese(cursor, bilan.synthese());
            }
            if (options.encaissements()) {
                dessinerEncaissements(cursor, bilan.encaissements());
            }
            if (options.evolutionMensuelle()) {
                dessinerEvolutionMensuelle(cursor, bilan.evolutionMensuelle());
            }
            if (options.performanceVendeurs()) {
                dessinerPerformanceVendeurs(cursor, bilan.performanceVendeurs());
            }
            if (options.etatStocks()) {
                dessinerEtatStocks(cursor, bilan.etatsStock());
            }

            cursor.fermerStream();
            ajouterPiedDePageNumerote(doc, bilan.annee());

            doc.save(fichierSortie);
            System.out.println("PDF Bilan Annuel généré avec succès : " + cheminFichier);
            Functions.ouvrirPdfDansNavigateur(cheminFichier);

            return fichierSortie;
        } catch (IOException e) {
            System.err.println("Erreur génération BilanAnnuelPdf : " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    // =========================================================================
    // SECTIONS SÉLECTIVES
    // =========================================================================

    private static void dessinerSynthese(PdfCursor c, SyntheseAnnuelle s) throws IOException {
        c.assurerEspace(145f);
        c.titreSection("1. Synthèse financière annuelle");

        SyntheseAnnuelle data = (s != null)
                ? s
                : new SyntheseAnnuelle(0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        String[][] kpis = {
                { "Tickets (PAYEE)", String.valueOf(data.nbTickets()) },
                { "CA Brut (avec remises)", formatFcfa(data.caBrut()) },
                { "Total Remises", formatFcfa(data.totalRemises()) },
                { "CA Net", formatFcfa(data.caNet()) },
                { "CAMV Estimé", formatFcfa(data.camvEstime()) },
                { "Marge Brute Estimée", formatFcfa(data.margeBruteEstimee()) },
                { "Panier Moyen", formatFcfa(data.panierMoyen()) }
        };

        float largeurZone = c.largeurUtile();
        float colW = (largeurZone - 20f) / 3f;
        float boxH = 38f;
        float startY = c.y;

        for (int i = 0; i < kpis.length; i++) {
            int col = i % 3;
            int row = i / 3;
            float x = MARGIN_X + col * (colW + 10f);
            float y = startY - row * (boxH + 8f) - boxH;

            PDPageContentStream cs = c.stream();
            cs.setNonStrokingColor(BLUE_GLACIER);
            cs.addRect(x, y, colW, boxH);
            cs.fill();

            cs.setStrokingColor(GLACIER_BORDER);
            cs.setLineWidth(0.8f);
            cs.addRect(x, y, colW, boxH);
            cs.stroke();

            cs.beginText();
            cs.setFont(FONT_REGULAR, 8.5f);
            cs.setNonStrokingColor(TEXT_MUTED);
            cs.newLineAtOffset(x + 8f, y + boxH - 13f);
            cs.showText(kpis[i][0]);
            cs.endText();

            cs.beginText();
            cs.setFont(FONT_BOLD, 11f);
            cs.setNonStrokingColor(STEEL_BLUE);
            cs.newLineAtOffset(x + 8f, y + 9f);
            cs.showText(kpis[i][1]);
            cs.endText();
        }

        int totalRows = (int) Math.ceil(kpis.length / 3.0);
        c.y = startY - totalRows * (boxH + 8f) - 10f;
    }

    private static void dessinerEncaissements(PdfCursor c, List<EncaissementAnnuel> lignes) throws IOException {
        c.assurerEspace(90f);
        c.titreSection("2. Ventilation par mode d'encaissement");

        String[] headers = { "Mode d'encaissement", "Nb Ventes", "CA Net" };
        float[] widths = { 260f, 100f, c.largeurUtile() - 360f };
        boolean[] alignRight = { false, true, true };

        c.dessinerEnTeteTableau(headers, widths, alignRight);

        if (lignes == null || lignes.isEmpty()) {
            c.dessinerLigneVide(widths, "Aucun encaissement enregistré sur l'année.");
            return;
        }

        long totalVentes = 0L;
        BigDecimal totalCa = BigDecimal.ZERO;
        int idx = 0;

        for (EncaissementAnnuel row : lignes) {
            c.assurerEspaceTableau(ROW_HEIGHT_BILAN_ANNUEL, headers, widths, alignRight);
            String[] vals = {
                    safe(row.modeEncaissement()),
                    String.valueOf(row.nbVentes()),
                    formatFcfa(row.caNet())
            };
            c.dessinerLigneTableau(vals, widths, alignRight, idx % 2 == 1, false);
            totalVentes += row.nbVentes();

            totalCa = totalCa.add(nz(row.caNet()));
            idx++;
        }

        c.assurerEspaceTableau(ROW_HEIGHT_BILAN_ANNUEL + 4f, headers, widths, alignRight);
        c.dessinerLigneTableau(
                new String[] { "TOTAL", String.valueOf(totalVentes), formatFcfa(totalCa) },
                widths, alignRight, false, true);
        c.y -= 12f;
    }

    private static void dessinerEvolutionMensuelle(PdfCursor c, List<VenteMensuelleAnnuelle> lignes)
            throws IOException {
        c.assurerEspace(90f);
        c.titreSection("3. Évolution mensuelle (coupure 08:00)");

        String[] headers = { "Mois", "Tickets", "CA Net", "CAMV Estimé", "Marge Brute" };
        float[] widths = { 85f, 70f, 120f, 120f, c.largeurUtile() - 395f };
        boolean[] alignRight = { false, true, true, true, true };

        c.dessinerEnTeteTableau(headers, widths, alignRight);

        if (lignes == null || lignes.isEmpty()) {
            c.dessinerLigneVide(widths, "Aucune vente mensuelle sur l'année.");
            return;
        }

        long totalTickets = 0L;
        BigDecimal totalCa = BigDecimal.ZERO;
        BigDecimal totalCamv = BigDecimal.ZERO;
        BigDecimal totalMarge = BigDecimal.ZERO;
        int idx = 0;

        for (VenteMensuelleAnnuelle row : lignes) {
            c.assurerEspaceTableau(ROW_HEIGHT_BILAN_ANNUEL, headers, widths, alignRight);
            String[] vals = {
                    safe(row.mois()),
                    String.valueOf(row.nbTickets()),
                    formatFcfa(row.caNet()),
                    formatFcfa(row.camvEstime()),
                    formatFcfa(row.margeBruteEstimee())
            };
            c.dessinerLigneTableau(vals, widths, alignRight, idx % 2 == 1, false);
            totalTickets += row.nbTickets();
            totalCa = totalCa.add(nz(row.caNet()));
            totalCamv = totalCamv.add(nz(row.camvEstime()));
            totalMarge = totalMarge.add(nz(row.margeBruteEstimee()));

            idx++;
        }

        c.assurerEspaceTableau(ROW_HEIGHT_BILAN_ANNUEL + 4f, headers, widths, alignRight);
        c.dessinerLigneTableau(
                new String[] { "TOTAL", String.valueOf(totalTickets), formatFcfa(totalCa),
                        formatFcfa(totalCamv), formatFcfa(totalMarge) },
                widths, alignRight, false, true);
        c.y -= 12f;
    }

    private static void dessinerPerformanceVendeurs(PdfCursor c, List<PerformanceVendeurAnnuelle> lignes)
            throws IOException {
        c.assurerEspace(90f);
        c.titreSection("4. Performance annuelle par vendeur");

        String[] headers = { "Identifiant", "Collaborateur", "Tickets", "CA Net" };
        float[] widths = { 105f, 225f, 75f, c.largeurUtile() - 405f };
        boolean[] alignRight = { false, false, true, true };

        c.dessinerEnTeteTableau(headers, widths, alignRight);

        if (lignes == null || lignes.isEmpty()) {
            c.dessinerLigneVide(widths, "Aucune donnée vendeur sur l'année.");
            return;
        }

        long totalTickets = 0L;
        BigDecimal totalCa = BigDecimal.ZERO;
        int idx = 0;

        for (PerformanceVendeurAnnuelle row : lignes) {
            c.assurerEspaceTableau(ROW_HEIGHT_BILAN_ANNUEL, headers, widths, alignRight);
            String[] vals = {
                    safe(row.identifiant()),
                    safe(row.nomComplet()),
                    String.valueOf(row.nbTickets()),
                    formatFcfa(row.caNet())
            };
            c.dessinerLigneTableau(vals, widths, alignRight, idx % 2 == 1, false);
            totalTickets += row.nbTickets();
            totalCa = totalCa.add(nz(row.caNet()));
            idx++;
        }

        c.assurerEspaceTableau(ROW_HEIGHT_BILAN_ANNUEL + 4f, headers, widths, alignRight);
        c.dessinerLigneTableau(
                new String[] { "TOTAL", "", String.valueOf(totalTickets), formatFcfa(totalCa) },
                widths, alignRight, false, true);
        c.y -= 12f;
    }

    private static void dessinerEtatStocks(PdfCursor c, List<EtatStockAnnuel> lignes) throws IOException {
        c.assurerEspace(90f);
        c.titreSection("5. État et valorisation des stocks (instantané)");

        String[] headers = { "État", "Nb Lots", "Unités", "Valeur Achat", "Valeur Vente" };
        float[] widths = { 75f, 75f, 80f, 140f, c.largeurUtile() - 370f };
        boolean[] alignRight = { false, true, true, true, true };

        c.dessinerEnTeteTableau(headers, widths, alignRight);

        if (lignes == null || lignes.isEmpty()) {
            c.dessinerLigneVide(widths, "Aucun lot de stock disponible.");
            return;
        }

        long totalLots = 0L;
        long totalUnites = 0L;
        BigDecimal totalAchat = BigDecimal.ZERO;
        BigDecimal totalVente = BigDecimal.ZERO;
        int idx = 0;

        for (EtatStockAnnuel row : lignes) {
            c.assurerEspaceTableau(ROW_HEIGHT_BILAN_ANNUEL, headers, widths, alignRight);
            String[] vals = {
                    safe(row.etat()),
                    String.valueOf(row.nbLots()),
                    String.valueOf(row.unitesRestantes()),
                    formatFcfa(row.valeurStockAchat()),
                    formatFcfa(row.valeurStockVente())
            };
            c.dessinerLigneTableau(vals, widths, alignRight, idx % 2 == 1, false);
            totalLots += row.nbLots();
            totalUnites += row.unitesRestantes();
            totalAchat = totalAchat.add(nz(row.valeurStockAchat()));
            totalVente = totalVente.add(nz(row.valeurStockVente()));
            idx++;
        }

        c.assurerEspaceTableau(ROW_HEIGHT_BILAN_ANNUEL + 4f, headers, widths, alignRight);
        c.dessinerLigneTableau(
                new String[] { "TOTAL", String.valueOf(totalLots), String.valueOf(totalUnites),
                        formatFcfa(totalAchat), formatFcfa(totalVente) },
                widths, alignRight, false, true);
        c.y -= 12f;
    }

    // =========================================================================
    // CURSEUR & DESSIN PDFBOX
    // =========================================================================

    private static final class PdfCursor {
        private final PDDocument doc;
        private final int annee;
        private final String statut;
        private PDPage page;
        private PDPageContentStream stream;
        private float y;

        PdfCursor(PDDocument doc, int annee, String statut) throws IOException {
            this.doc = doc;
            this.annee = annee;
            this.statut = (statut != null && !statut.isBlank()) ? statut : "PAYEE";
            nouvellePage(true);
        }

        float largeurUtile() {
            return PDRectangle.A4.getWidth() - (2 * MARGIN_X);
        }

        PDPageContentStream stream() {
            return stream;
        }

        void fermerStream() throws IOException {
            if (stream != null) {
                stream.close();
                stream = null;
            }
        }

        void nouvellePage(boolean avecBanniere) throws IOException {
            fermerStream();
            page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            stream = new PDPageContentStream(doc, page);
            y = PDRectangle.A4.getHeight() - MARGIN_TOP;

            if (avecBanniere) {
                dessinerBanniere();
            }
        }

        private void dessinerBanniere() throws IOException {
            float w = largeurUtile();
            float h = 64f;
            float bannerY = y - h;

            stream.setNonStrokingColor(STEEL_BLUE);
            stream.addRect(MARGIN_X, bannerY, w, h);
            stream.fill();

            stream.beginText();
            stream.setFont(FONT_BOLD, 16f);
            stream.setNonStrokingColor(Color.WHITE);
            stream.newLineAtOffset(MARGIN_X + 14f, bannerY + 37f);
            stream.showText("GESTOCKS — BILAN ANNUEL " + annee);
            stream.endText();

            String dateGen = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            stream.beginText();
            stream.setFont(FONT_REGULAR, 9.5f);
            stream.setNonStrokingColor(BLUE_GLACIER);
            stream.newLineAtOffset(MARGIN_X + 14f, bannerY + 16f);
            stream.showText("Statut : " + statut + "  |  Fenêtre métier : 08:00  |  Édité le " + dateGen);
            stream.endText();

            y = bannerY - 18f;
        }

        void assurerEspace(float hauteurNecessaire) throws IOException {
            if (y - hauteurNecessaire < MARGIN_BOTTOM) {
                nouvellePage(false);
            }
        }

        void titreSection(String titre) throws IOException {
            stream.beginText();
            stream.setFont(FONT_BOLD, 11.5f);
            stream.setNonStrokingColor(STEEL_BLUE);
            stream.newLineAtOffset(MARGIN_X, y);
            stream.showText(titre);
            stream.endText();

            y -= 6f;
            stream.setStrokingColor(STEEL_BLUE);
            stream.setLineWidth(1.2f);
            stream.moveTo(MARGIN_X, y);
            stream.lineTo(MARGIN_X + largeurUtile(), y);
            stream.stroke();
            y -= 12f;
        }

        void dessinerEnTeteTableau(String[] headers, float[] widths, boolean[] alignRight) throws IOException {
            float rowY = y - ROW_HEIGHT_BILAN_ANNUEL;
            stream.setNonStrokingColor(STEEL_BLUE);

            stream.addRect(MARGIN_X, rowY, largeurUtile(), ROW_HEIGHT_BILAN_ANNUEL);
            stream.fill();

            float x = MARGIN_X;
            for (int i = 0; i < headers.length; i++) {
                dessinerTexteCellule(headers[i], x, rowY, widths[i], alignRight[i], FONT_BOLD, 8.8f, Color.WHITE);
                x += widths[i];
            }
            y = rowY;
        }

        void assurerEspaceTableau(float hauteur, String[] headers, float[] widths, boolean[] alignRight)
                throws IOException {
            if (y - hauteur < MARGIN_BOTTOM) {
                nouvellePage(false);
                dessinerEnTeteTableau(headers, widths, alignRight);
            }
        }

        void dessinerLigneTableau(String[] valeurs, float[] widths, boolean[] alignRight,
                boolean alternee, boolean total) throws IOException {
            float rowY = y - ROW_HEIGHT_BILAN_ANNUEL;

            if (total) {
                stream.setNonStrokingColor(BLUE_GLACIER);
                stream.addRect(MARGIN_X, rowY, largeurUtile(), ROW_HEIGHT_BILAN_ANNUEL);
                stream.fill();
            } else if (alternee) {
                stream.setNonStrokingColor(ROW_ALT);
                stream.addRect(MARGIN_X, rowY, largeurUtile(), ROW_HEIGHT_BILAN_ANNUEL);
                stream.fill();
            }

            stream.setStrokingColor(GLACIER_BORDER);
            stream.setLineWidth(total ? 1.0f : 0.4f);
            stream.moveTo(MARGIN_X, rowY);
            stream.lineTo(MARGIN_X + largeurUtile(), rowY);
            stream.stroke();

            float x = MARGIN_X;
            PDType1Font font = total ? FONT_BOLD : FONT_REGULAR;
            Color color = total ? STEEL_BLUE : TEXT_DARK;
            for (int i = 0; i < valeurs.length; i++) {
                dessinerTexteCellule(valeurs[i], x, rowY, widths[i], alignRight[i], font, 8.5f, color);
                x += widths[i];
            }
            y = rowY;
        }

        void dessinerLigneVide(float[] widths, String message) throws IOException {
            float rowY = y - ROW_HEIGHT_BILAN_ANNUEL;
            stream.setNonStrokingColor(ROW_ALT);
            stream.addRect(MARGIN_X, rowY, largeurUtile(), ROW_HEIGHT_BILAN_ANNUEL);
            stream.fill();
            dessinerTexteCellule(message, MARGIN_X, rowY, largeurUtile(), false, FONT_REGULAR, 8.5f, TEXT_MUTED);
            y = rowY - 12f;
        }

        private void dessinerTexteCellule(String texte, float x, float rowY, float width,
                boolean alignRight, PDType1Font font, float size, Color color) throws IOException {
            String safeText = texte != null ? texte : "";
            float pad = 6f;
            float textW = (font.getStringWidth(safeText) / 1000f) * size;

            while (textW > (width - 2 * pad) && safeText.length() > 1) {
                safeText = safeText.substring(0, safeText.length() - 1);
                textW = (font.getStringWidth(safeText) / 1000f) * size;
            }

            float textX = alignRight ? (x + width - pad - textW) : (x + pad);
            float textY = rowY + (ROW_HEIGHT_BILAN_ANNUEL - size) / 2f + 1f;

            stream.beginText();
            stream.setFont(font, size);

            stream.setNonStrokingColor(color);
            stream.newLineAtOffset(textX, textY);
            stream.showText(safeText);
            stream.endText();
        }
    }

    private static void ajouterPiedDePageNumerote(PDDocument doc, int annee) throws IOException {
        int nbPages = doc.getNumberOfPages();
        for (int i = 0; i < nbPages; i++) {
            PDPage page = doc.getPage(i);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND,
                    true)) {
                float w = PDRectangle.A4.getWidth();
                String texte = "gestocks — Bilan annuel " + annee + "   |   Page " + (i + 1) + " / " + nbPages;
                float textW = (FONT_REGULAR.getStringWidth(texte) / 1000f) * 8f;

                cs.setStrokingColor(GLACIER_BORDER);
                cs.setLineWidth(0.6f);
                cs.moveTo(MARGIN_X, 34f);
                cs.lineTo(w - MARGIN_X, 34f);
                cs.stroke();

                cs.beginText();
                cs.setFont(FONT_REGULAR, 8f);
                cs.setNonStrokingColor(TEXT_MUTED);
                cs.newLineAtOffset((w - textW) / 2f, 20f);
                cs.showText(texte);
                cs.endText();
            }
        }
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static String safe(String s) {
        return (s != null && !s.isBlank()) ? s : "-";
    }

    private static String formatFcfa(BigDecimal valeur) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
        BigDecimal v = nz(valeur).setScale(2, RoundingMode.HALF_UP);
        return df.format(v) + " FCFA";
    }

    // Garde l'import Loader utilisé si tu ajoutes une fusion PDF ultérieure
    @SuppressWarnings("unused")
    private static PDDocument chargerExistant(File f) throws IOException {
        return Loader.loadPDF(f);
    }
}