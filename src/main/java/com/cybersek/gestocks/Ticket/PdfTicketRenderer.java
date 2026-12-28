package com.cybersek.gestocks.Ticket;

import java.io.OutputStream;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

public class PdfTicketRenderer {

    private static final float LARGEUR_80MM_PT = 226.77f;
    private static final float MARGE_GAUCHE = 8f;
    private static final float MARGE_HAUT = 12f;
    private static final float MARGE_BAS = 12f;
    private static final float TAILLE_POLICE = 7.5f;
    private static final float INTERLIGNE = 10f;

    private final TicketLayoutBuilder layoutBuilder;

    public PdfTicketRenderer(ConfigPharmacie config) {
        this.layoutBuilder = new TicketLayoutBuilder(config);
    }

    public void genererPdf(DonneesTicket donnees, OutputStream out) throws Exception {
        List<String> lignes = layoutBuilder.construireLignes(donnees);
        float hauteurContenu = Math.max(1f, lignes.size()) * INTERLIGNE;
        float hauteurPage = Math.max(120f, hauteurContenu + MARGE_HAUT + MARGE_BAS);

        PDRectangle formatTicket = new PDRectangle(LARGEUR_80MM_PT, hauteurPage);
        PDType1Font policeMono = new PDType1Font(Standard14Fonts.FontName.COURIER);

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(formatTicket);
            document.addPage(page);

            float yCourant = hauteurPage - MARGE_HAUT - TAILLE_POLICE;

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.setFont(policeMono, TAILLE_POLICE);

                for (String ligne : lignes) {
                    contentStream.beginText();
                    contentStream.newLineAtOffset(MARGE_GAUCHE, yCourant);
                    // Remplace les caractères hors WinAnsi/ISO-8859-1 si nécessaire
                    contentStream.showText(nettoyerPourPoliceStandard(ligne));
                    contentStream.endText();
                    yCourant -= INTERLIGNE;
                }
            }

            document.save(out);
        }
    }

    private String nettoyerPourPoliceStandard(String texte) {
        if (texte == null) {
            return "";
        }
        // Standard14Fonts COURIER gère WinAnsiEncoding ; remplace les symboles non supportés
        StringBuilder sb = new StringBuilder(texte.length());
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            if (c == '\u202f' || c == '\u00a0') {
                sb.append(' ');
            } else if (c > 255) {
                sb.append('?');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}