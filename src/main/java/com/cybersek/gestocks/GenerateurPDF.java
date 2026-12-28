package com.cybersek.gestocks;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import com.cybersek.gestocks.ModuleVente.BilanVente;

import com.cybersek.gestocks.FenetreVenteProduitControleur.OptionsPdfBilanAnnuel;
import com.cybersek.gestocks.StructureDonnee.BilanAnnuelComplet;
import com.cybersek.gestocks.StructureDonnee.EncaissementAnnuel;
import com.cybersek.gestocks.StructureDonnee.EtatStockAnnuel;
import com.cybersek.gestocks.StructureDonnee.InfoPDFBilanJournalier;
import com.cybersek.gestocks.StructureDonnee.InfoPDFBilanMensuel;
import com.cybersek.gestocks.StructureDonnee.InventaireStocks;
import com.cybersek.gestocks.StructureDonnee.PerformanceVendeurAnnuelle;
import com.cybersek.gestocks.StructureDonnee.SyntheseAnnuelle;
import com.cybersek.gestocks.StructureDonnee.TotauxEncaissement;
import com.cybersek.gestocks.StructureDonnee.VenteMensuelleAnnuelle;

public class GenerateurPDF {

    private static final float MARGE = 50;
    private static final float ROW_HEIGHT = 20;
    private static final float FONT_SIZE = 11;
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float Y_MIN = MARGE + 100;
    public static final float Y_MIN_NEW = 60;
    public static final float PAGE_LARGEUR = 595;
    public static final float PAGE_HAUTEUR = 420;

    // Palette Vert (format hexadécimal conservé)
    private static final Color STEEL_BLUE = new Color(0x04, 0x71, 0x2C); // En-têtes & accents forts (4, 113, 44)
    private static final Color BLUE_GLACIER = new Color(0xE6, 0xFE, 0xEF); // Fonds doux & zébrage (230, 254, 239)
    private static final Color GLACIER_BORDER = new Color(0x8D, 0xFB, 0xB6); // Bordures fines (141, 251, 182)
    private static final Color TEXT_DARK = new Color(0x01, 0x19, 0x0A); // Texte principal (1, 25, 10)
    private static final Color TEXT_MUTED = new Color(0x02, 0x45, 0x1B); // Sous-titres / métadonnées (2, 69, 27)
    private static final Color ROW_ALT = new Color(0xBA, 0xFD, 0xD2); // Ligne alternée (186, 253, 210)

    private static final float MARGIN_X = 40f;
    private static final float MARGIN_TOP = 45f;
    private static final float MARGIN_BOTTOM = 50f;
    private static final float ROW_HEIGHT_BILAN_ANNUEL = 20f;

    private static final PDType1Font FONT_REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font FONT_BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public static DateTimeFormatter formatterFichier = DateTimeFormatter.ofPattern("dd_MM_yyyy_HH_mm");
    public static DateTimeFormatter formatterAffichage = DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm");

    public static LocalDateTime maintenant = LocalDateTime.now();
    public static String dateHeureAffichage = maintenant.format(formatterAffichage);

    public static void InventairePdf(List<InventaireStocks> liste) {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            float fontSize = 9f;
            float y = PAGE_HEIGHT - 50;

            // Ouvrir le premier flux de contenu
            PDPageContentStream content = new PDPageContentStream(document, page);
            try {
                // Titre centré
                content.beginText();
                content.setFont(fontBold, 12);
                float titreWidth = fontBold.getStringWidth("INVENTAIRE DU STOCK") / 1000 * 12;
                float titreX = (PDRectangle.A4.getWidth() - titreWidth) / 2;
                content.newLineAtOffset(titreX, y);
                content.showText("INVENTAIRE DU STOCK");
                content.endText();

                float underlineY = y - 2;
                content.moveTo(titreX, underlineY);
                content.lineTo(titreX + titreWidth, underlineY);
                content.stroke();
                y -= 30;

                content.setFont(fontBold, 10);
                float subtitleX = MARGE;
                content.beginText();
                content.newLineAtOffset(subtitleX, y);
                content.showText("Géneré le " + dateHeureAffichage);
                content.endText();

                content.beginText();
                content.newLineAtOffset(subtitleX + 4 * 100, y);
                content.showText("PAR GESTOCKS");
                content.endText();
                y -= 45;

                // --- Colonnes
                String[] enTetes = { "N°", "Nom Produit", "Unité", "Quantité Dispo", "Quantité Compté" };
                float[] colWidths = { 30, 200, 85, 85, 90 };
                y = drawTableHeader(content, enTetes, colWidths, y, fontBold);

                int num = 1;
                for (InventaireStocks s : liste) {
                    String[] data = { String.valueOf(num++), s.getNomProduit(),
                            s.getUnite(), String.valueOf(s.getStockTotal()), " " };

                    float ligneHauteur = calculerHauteur(data, colWidths, font, fontSize);

                    // Saut de page si besoin
                    if (y - ligneHauteur < Y_MIN_NEW) {
                        content.close(); // Fermeture propre du flux de la page actuelle avant de changer
                        page = new PDPage(PDRectangle.A4);
                        document.addPage(page);
                        content = new PDPageContentStream(document, page); // Nouveau flux pour la nouvelle page
                        y = PAGE_HEIGHT - MARGE;

                        y = drawTableHeader(content, enTetes, colWidths, y, fontBold);
                    }

                    y = drawTableRow(content, data, colWidths, y, font, fontSize);
                }
            } finally {
                // GARANTIE : On ferme impérativement le dernier flux actif, qu'il y ait une
                // erreur ou non
                if (content != null) {
                    content.close();
                }
            }

            // Sauvegarde du document une fois que tous les flux sont fermés
            String cheminRacine = System.getProperty("user.home") + "\\Documents\\GESTOCKS\\Inventaire\\";
            String nomduFichier = "stock_inventaire_" + maintenant.format(formatterFichier) + ".pdf";
            String cheminFichier = cheminRacine + nomduFichier;

            // Création du répertoire si besoin
            java.io.File dossier = new java.io.File(cheminRacine);
            if (!dossier.exists()) {
                dossier.mkdirs();
            }

            document.save(cheminFichier);
            System.out.println("PDF généré avec succès : " + cheminFichier);
            Functions.printPdfLePlusRecent(cheminRacine);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static PDPageContentStream tournerPage(PDDocument document, PDPageContentStream current)
            throws IOException {
        if (current != null) {
            try {
                current.close();
            } catch (IOException ignored) {
            }
        }
        PDPage nouvellePage = new PDPage(PDRectangle.A4);
        document.addPage(nouvellePage);
        return new PDPageContentStream(document, nouvellePage);
    }

    private static void dessinerRecapEncaissements(PDPageContentStream content,
            String[] recapHeaders, float[] recapWidths, float tableWidth,
            String[] valeurs, java.awt.Color fondHeader, java.awt.Color bordureHeader,
            PDType1Font fontBold, float fontSize, float yRef[]) throws IOException {
        float headerHeight = calculerHauteur(recapHeaders, recapWidths, fontBold, fontSize);

        content.saveGraphicsState();
        content.setNonStrokingColor(fondHeader);
        content.addRect(MARGE, yRef[0] - headerHeight, tableWidth, headerHeight);
        content.fill();
        content.restoreGraphicsState();

        content.setLineWidth(0.8f);
        content.setStrokingColor(bordureHeader);
        yRef[0] = drawTableHeader(content, recapHeaders, recapWidths, yRef[0], fontBold);

        content.setLineWidth(1.0f);
        content.setStrokingColor(java.awt.Color.BLACK);
        yRef[0] = drawTableRow(content, valeurs, recapWidths, yRef[0], fontBold, fontSize);
    }

    public static void BilanJournalierPdf(List<InfoPDFBilanJournalier> liste, String typeFiltre, LocalDate dateBilan) {
        LocalDate dateEffective = (dateBilan != null) ? dateBilan : LocalDate.now();
        Map<String, TotauxEncaissement> totauxParTranche = BilanVente.TotauxEncaissementParTranche(dateEffective);
        BilanJournalierPdf(liste, typeFiltre, dateEffective, totauxParTranche);
    }

    public static void BilanJournalierPdf(List<InfoPDFBilanJournalier> liste, String typeFiltre,
            LocalDate dateBilan, Map<String, TotauxEncaissement> totauxParTranche) {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            float fontSize = 9f;
            float[] yRef = { PAGE_HEIGHT - 50 };

            PDPageContentStream[] stream = { new PDPageContentStream(document, page) };
            try {
                LocalDate dateEffective = (dateBilan != null) ? dateBilan : LocalDate.now();
                String dateFormatee = dateEffective.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));

                String titreTexte = "Bilan Journalier complet du " + dateFormatee;
                if ("S1".equalsIgnoreCase(typeFiltre))
                    titreTexte = "BILAN JOURNALIER - PLAGE (08H - 14H) du " + dateFormatee;
                else if ("S2".equalsIgnoreCase(typeFiltre))
                    titreTexte = "BILAN JOURNALIER - PLAGE (14H - 20H) du " + dateFormatee;
                else if ("S3".equalsIgnoreCase(typeFiltre))
                    titreTexte = "BILAN JOURNALIER - PLAGE (20H - 08H) du " + dateFormatee;

                stream[0].beginText();
                stream[0].setFont(fontBold, 12);
                float titreWidth = fontBold.getStringWidth(titreTexte) / 1000 * 12;
                float titreX = (PDRectangle.A4.getWidth() - titreWidth) / 2;
                stream[0].newLineAtOffset(titreX, yRef[0]);
                stream[0].showText(titreTexte);
                stream[0].endText();

                float underlineY = yRef[0] - 2;
                stream[0].moveTo(titreX, underlineY);
                stream[0].lineTo(titreX + titreWidth, underlineY);
                stream[0].stroke();
                yRef[0] -= 30;

                stream[0].setFont(fontBold, 10);
                float subtitleX = MARGE;
                stream[0].beginText();
                stream[0].newLineAtOffset(subtitleX, yRef[0]);
                stream[0].showText("Généré le " + dateHeureAffichage);
                stream[0].endText();

                stream[0].beginText();
                stream[0].newLineAtOffset(subtitleX + 4 * 100, yRef[0]);
                stream[0].showText("PAR GESTOCKS");
                stream[0].endText();
                yRef[0] -= 35;

                String[] enTetes = { "N°", "Nom Produit", "Qté Déb.", "Qté Cons.", "Qté Rest.", "P.U. (FCFA)",
                        "Total (FCFA)" };
                float[] colWidths = { 25, 165, 55, 60, 55, 75, 70 };

                float tableWidth = 0;
                for (float w : colWidths) {
                    tableWidth += w;
                }
                String[] recapHeaders = { "Espèces", "Mobile Money", "Total Encaissements" };
                float[] recapWidths = {
                        tableWidth / 3f,
                        tableWidth / 3f,
                        tableWidth - (2 * (tableWidth / 3f))
                };

                java.awt.Color fondRecapPlage = new java.awt.Color(214, 228, 245);
                java.awt.Color bordureRecapPlage = new java.awt.Color(110, 145, 185);
                java.awt.Color fondRecapJour = new java.awt.Color(185, 208, 232);

                Map<String, TotauxEncaissement> recapMap = (totauxParTranche != null)
                        ? totauxParTranche
                        : BilanVente.TotauxEncaissementParTranche(dateEffective);

                List<InfoPDFBilanJournalier> source = (liste != null) ? liste : new ArrayList<>();
                BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

                if (typeFiltre == null || "ALL".equalsIgnoreCase(typeFiltre)) {
                    String[] clesFiltre = { "08H - 14H", "14H - 20H", "20H - 08H" };
                    String[] clesMap = { "08H-14H", "14H-20H", "20H-08H" };
                    String[] titresPlages = {
                            "Plage 1 (08H - 14H)",
                            "Plage 2 (14H - 20H)",
                            "Plage 3 (20H - 08H)"
                    };

                    for (int i = 0; i < clesFiltre.length; i++) {
                        String filtreLibelle = clesFiltre[i];
                        String cleStats = clesMap[i];
                        String titrePlage = titresPlages[i];

                        List<InfoPDFBilanJournalier> sousListe = new ArrayList<>();
                        for (InfoPDFBilanJournalier s : source) {
                            String lib = s.getLibelleBilan();
                            if (lib != null && (lib.contains(filtreLibelle) || lib.contains(cleStats))) {
                                sousListe.add(s);
                            }
                        }

                        if (yRef[0] < 160) {
                            stream[0] = tournerPage(document, stream[0]);
                            yRef[0] = PAGE_HEIGHT - MARGE;
                        }

                        yRef[0] -= 15;
                        stream[0].beginText();
                        stream[0].setFont(fontBold, 11);
                        stream[0].newLineAtOffset(MARGE, yRef[0]);
                        stream[0].showText(titrePlage);
                        stream[0].endText();
                        yRef[0] -= 15;

                        stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                        yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);

                        int num = 1;
                        if (sousListe.isEmpty()) {
                            float rowHeight = 18f;
                            stream[0].setLineWidth(0.5f);
                            stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                            stream[0].addRect(MARGE, yRef[0] - rowHeight, tableWidth, rowHeight);
                            stream[0].stroke();

                            String messageVide = "Aucune vente enregistrée pour cette plage";
                            float textWidth = font.getStringWidth(messageVide) / 1000 * 9;
                            float textX = MARGE + (tableWidth - textWidth) / 2;
                            float textY = yRef[0] - 13;

                            stream[0].beginText();
                            stream[0].setFont(font, 9);
                            stream[0].newLineAtOffset(textX, textY);
                            stream[0].showText(messageVide);
                            stream[0].endText();

                            yRef[0] -= rowHeight;
                        } else {
                            for (InfoPDFBilanJournalier s : sousListe) {
                                BigDecimal ligneTotal = s.getPrixTotal() != null
                                        ? s.getPrixTotal().setScale(2, RoundingMode.HALF_UP)
                                        : zero;

                                String[] data = {
                                        String.valueOf(num++),
                                        s.getNomProduit(),
                                        String.valueOf(s.getQuantiteDepart()),
                                        String.valueOf(s.getQuantiteConsomme()),
                                        String.valueOf(s.getQuantiteRestante()),
                                        s.getPrixUnitaire() != null
                                                ? s.getPrixUnitaire().setScale(2, RoundingMode.HALF_UP).toPlainString()
                                                : "0.00",
                                        ligneTotal.toPlainString()
                                };

                                float ligneHauteur = calculerHauteur(data, colWidths, font, fontSize);
                                if (yRef[0] - ligneHauteur < Y_MIN_NEW) {
                                    stream[0] = tournerPage(document, stream[0]);
                                    yRef[0] = PAGE_HEIGHT - MARGE;
                                    stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                                    yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);
                                }

                                yRef[0] = drawTableRow(stream[0], data, colWidths, yRef[0], font, fontSize);
                            }
                        }

                        TotauxEncaissement statsPlage = recapMap.get(cleStats);
                        BigDecimal especes = (statsPlage != null && statsPlage.getTotalEspeces() != null)
                                ? statsPlage.getTotalEspeces().setScale(2, RoundingMode.HALF_UP)
                                : zero;
                        BigDecimal mobileMoney = (statsPlage != null && statsPlage.getTotalMobileMoney() != null)
                                ? statsPlage.getTotalMobileMoney().setScale(2, RoundingMode.HALF_UP)
                                : zero;
                        BigDecimal totalEnc = (statsPlage != null && statsPlage.getTotalGeneral() != null)
                                ? statsPlage.getTotalGeneral().setScale(2, RoundingMode.HALF_UP)
                                : zero;

                        String[] valeursPlage = {
                                especes.toPlainString(),
                                mobileMoney.toPlainString(),
                                totalEnc.toPlainString()
                        };

                        float recapHeaderHeight = calculerHauteur(recapHeaders, recapWidths, fontBold, fontSize);
                        float hauteurBlocRecap = recapHeaderHeight
                                + calculerHauteur(valeursPlage, recapWidths, fontBold, fontSize) + 10f;
                        if (yRef[0] - hauteurBlocRecap < Y_MIN_NEW) {
                            stream[0] = tournerPage(document, stream[0]);
                            yRef[0] = PAGE_HEIGHT - MARGE;
                        }

                        yRef[0] -= 6;
                        dessinerRecapEncaissements(stream[0], recapHeaders, recapWidths, tableWidth,
                                valeursPlage, fondRecapPlage, bordureRecapPlage, fontBold, fontSize, yRef);
                        yRef[0] -= 20;
                    }

                    TotauxEncaissement recapJour = recapMap.get("TOTAL_JOUR");
                    if (recapJour != null) {
                        BigDecimal espJour = recapJour.getTotalEspeces() != null
                                ? recapJour.getTotalEspeces().setScale(2, RoundingMode.HALF_UP)
                                : zero;
                        BigDecimal mmJour = recapJour.getTotalMobileMoney() != null
                                ? recapJour.getTotalMobileMoney().setScale(2, RoundingMode.HALF_UP)
                                : zero;
                        BigDecimal totJour = recapJour.getTotalGeneral() != null
                                ? recapJour.getTotalGeneral().setScale(2, RoundingMode.HALF_UP)
                                : zero;

                        String[] valeursJour = {
                                espJour.toPlainString(),
                                mmJour.toPlainString(),
                                totJour.toPlainString()
                        };

                        float jourHeaderHeight = calculerHauteur(recapHeaders, recapWidths, fontBold, fontSize);
                        float hauteurBlocJour = jourHeaderHeight
                                + calculerHauteur(valeursJour, recapWidths, fontBold, fontSize) + 28f;
                        if (yRef[0] - hauteurBlocJour < Y_MIN_NEW) {
                            stream[0] = tournerPage(document, stream[0]);
                            yRef[0] = PAGE_HEIGHT - MARGE;
                        }

                        yRef[0] -= 10;
                        stream[0].beginText();
                        stream[0].setFont(fontBold, 11);
                        stream[0].newLineAtOffset(MARGE, yRef[0]);
                        stream[0].showText("Récapitulatif Global Journée");
                        stream[0].endText();
                        yRef[0] -= 14;

                        dessinerRecapEncaissements(stream[0], recapHeaders, recapWidths, tableWidth,
                                valeursJour, fondRecapJour, java.awt.Color.BLACK, fontBold, fontSize, yRef);
                    }

                } else {
                    String filtreCible = "08H - 14H";
                    String cleStats = "08H-14H";
                    if ("S2".equalsIgnoreCase(typeFiltre)) {
                        filtreCible = "14H - 20H";
                        cleStats = "14H-20H";
                    } else if ("S3".equalsIgnoreCase(typeFiltre)) {
                        filtreCible = "20H - 08H";
                        cleStats = "20H-08H";
                    }

                    List<InfoPDFBilanJournalier> sousListeFiltree = new ArrayList<>();
                    for (InfoPDFBilanJournalier s : source) {
                        String lib = s.getLibelleBilan();
                        if (lib != null && (lib.contains(filtreCible) || lib.contains(cleStats))) {
                            sousListeFiltree.add(s);
                        }
                    }

                    stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                    yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);
                    int num = 1;

                    if (sousListeFiltree.isEmpty()) {
                        float rowHeight = 18f;
                        stream[0].setLineWidth(0.5f);
                        stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                        stream[0].addRect(MARGE, yRef[0] - rowHeight, tableWidth, rowHeight);
                        stream[0].stroke();

                        String messageVide = "Aucune vente enregistrée pour cette plage";
                        float textWidth = font.getStringWidth(messageVide) / 1000 * 9;
                        float textX = MARGE + (tableWidth - textWidth) / 2;
                        float textY = yRef[0] - 13;

                        stream[0].beginText();
                        stream[0].setFont(font, 9);
                        stream[0].newLineAtOffset(textX, textY);
                        stream[0].showText(messageVide);
                        stream[0].endText();

                        yRef[0] -= rowHeight;
                    } else {
                        for (InfoPDFBilanJournalier s : sousListeFiltree) {
                            BigDecimal ligneTotal = s.getPrixTotal() != null
                                    ? s.getPrixTotal().setScale(2, RoundingMode.HALF_UP)
                                    : zero;

                            String[] data = {
                                    String.valueOf(num++),
                                    s.getNomProduit(),
                                    String.valueOf(s.getQuantiteDepart()),
                                    String.valueOf(s.getQuantiteConsomme()),
                                    String.valueOf(s.getQuantiteRestante()),
                                    s.getPrixUnitaire() != null
                                            ? s.getPrixUnitaire().setScale(2, RoundingMode.HALF_UP).toPlainString()
                                            : "0.00",
                                    ligneTotal.toPlainString()
                            };

                            float ligneHauteur = calculerHauteur(data, colWidths, font, fontSize);
                            if (yRef[0] - ligneHauteur < Y_MIN_NEW) {
                                stream[0] = tournerPage(document, stream[0]);
                                yRef[0] = PAGE_HEIGHT - MARGE;
                                stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                                yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);
                            }

                            yRef[0] = drawTableRow(stream[0], data, colWidths, yRef[0], font, fontSize);
                        }
                    }

                    TotauxEncaissement statsPlage = recapMap.get(cleStats);
                    BigDecimal especes = (statsPlage != null && statsPlage.getTotalEspeces() != null)
                            ? statsPlage.getTotalEspeces().setScale(2, RoundingMode.HALF_UP)
                            : zero;
                    BigDecimal mobileMoney = (statsPlage != null && statsPlage.getTotalMobileMoney() != null)
                            ? statsPlage.getTotalMobileMoney().setScale(2, RoundingMode.HALF_UP)
                            : zero;
                    BigDecimal totalEnc = (statsPlage != null && statsPlage.getTotalGeneral() != null)
                            ? statsPlage.getTotalGeneral().setScale(2, RoundingMode.HALF_UP)
                            : zero;

                    String[] valeursPlage = {
                            especes.toPlainString(),
                            mobileMoney.toPlainString(),
                            totalEnc.toPlainString()
                    };

                    float recapHeaderHeight = calculerHauteur(recapHeaders, recapWidths, fontBold, fontSize);
                    float hauteurBlocRecap = recapHeaderHeight
                            + calculerHauteur(valeursPlage, recapWidths, fontBold, fontSize) + 10f;
                    if (yRef[0] - hauteurBlocRecap < Y_MIN_NEW) {
                        stream[0] = tournerPage(document, stream[0]);
                        yRef[0] = PAGE_HEIGHT - MARGE;
                    }

                    yRef[0] -= 6;
                    dessinerRecapEncaissements(stream[0], recapHeaders, recapWidths, tableWidth,
                            valeursPlage, fondRecapPlage, bordureRecapPlage, fontBold, fontSize, yRef);
                }

            } finally {
                if (stream[0] != null) {
                    try {
                        stream[0].close();
                    } catch (IOException ignored) {
                    }
                }
            }

            String cheminRacine = System.getProperty("user.home") + "\\Documents\\GESTOCKS\\Bilan\\";
            String nomduFichier = "bilan_journalier_" + (typeFiltre != null ? typeFiltre.toLowerCase() : "all") + "_"
                    + maintenant.format(formatterFichier) + ".pdf";
            String cheminFichier = cheminRacine + nomduFichier;

            java.io.File dossier = new java.io.File(cheminRacine);
            if (!dossier.exists()) {
                dossier.mkdirs();
            }

            document.save(cheminFichier);
            System.out.println("PDF Bilan généré avec succès : " + cheminFichier);
            Functions.ouvrirPdfDansNavigateur(cheminFichier);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void BilanJournalierDetailVentesPdf(List<StructureDonnee.LigneVenteJournalier> ventes,
            LocalDate dateBilan) {
        LocalDate dateEffective = (dateBilan != null) ? dateBilan : LocalDate.now();
        Map<String, TotauxEncaissement> totauxParTranche = BilanVente.TotauxEncaissementParTranche(dateEffective);
        BilanJournalierDetailVentesPdf(ventes, dateEffective, totauxParTranche);
    }

    public static void BilanJournalierDetailVentesPdf(List<StructureDonnee.LigneVenteJournalier> ventes,
            LocalDate dateBilan, Map<String, TotauxEncaissement> totauxParTranche) {
        LocalDate dateEffective = (dateBilan != null) ? dateBilan : LocalDate.now();
        String dateFormatee = dateEffective.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String cheminRacine = System.getProperty("user.home") + "\\Documents\\GESTOCKS\\Bilan\\";
        String nomDuFichier = "bilan_journalier_ventes_"
                + dateEffective.format(java.time.format.DateTimeFormatter.ofPattern("yyyy_MM_dd"))
                + "_" + maintenant.format(formatterFichier) + ".pdf";
        String cheminFichier = cheminRacine + nomDuFichier;

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            float fontSize = 8.5f;
            float[] yRef = { PAGE_HEIGHT - 50 };

            PDPageContentStream[] stream = { new PDPageContentStream(document, page) };
            try {
                String titreTexte = "DETAIL DES VENTES JOURNALIERES - " + dateFormatee;

                stream[0].beginText();
                stream[0].setFont(fontBold, 12);
                float titreWidth = fontBold.getStringWidth(titreTexte) / 1000 * 12;
                float titreX = (PDRectangle.A4.getWidth() - titreWidth) / 2;
                stream[0].newLineAtOffset(titreX, yRef[0]);
                stream[0].showText(titreTexte);
                stream[0].endText();

                float underlineY = yRef[0] - 2;
                stream[0].moveTo(titreX, underlineY);
                stream[0].lineTo(titreX + titreWidth, underlineY);
                stream[0].stroke();
                yRef[0] -= 28;

                stream[0].setFont(fontBold, 10);
                stream[0].beginText();
                stream[0].newLineAtOffset(MARGE, yRef[0]);
                stream[0].showText("Généré le " + dateHeureAffichage);
                stream[0].endText();

                stream[0].beginText();
                stream[0].newLineAtOffset(MARGE + 4 * 100, yRef[0]);
                stream[0].showText("PAR GESTOCKS");
                stream[0].endText();
                yRef[0] -= 28;

                String[] enTetes = {
                        "N°", "N° Reçu", "Vendeur / Caissier", "Encaissement", "Statut", "Montant"
                };
                float[] colWidths = { 25, 95, 155, 95, 65, 70 };
                float tableWidth = 0;
                for (float w : colWidths) {
                    tableWidth += w;
                }

                String[] recapHeaders = { "Espèces", "Mobile Money", "Total Encaissements" };
                float[] recapWidths = {
                        tableWidth / 3f,
                        tableWidth / 3f,
                        tableWidth - (2 * (tableWidth / 3f))
                };

                java.awt.Color fondRecapPlage = new java.awt.Color(214, 228, 245);
                java.awt.Color bordureRecapPlage = new java.awt.Color(110, 145, 185);
                java.awt.Color fondRecapJour = new java.awt.Color(185, 208, 232);

                List<StructureDonnee.LigneVenteJournalier> source = (ventes != null) ? ventes : new ArrayList<>();
                Map<String, List<StructureDonnee.LigneVenteJournalier>> parPlage = new LinkedHashMap<>();
                parPlage.put("08H-14H", new ArrayList<>());
                parPlage.put("14H-20H", new ArrayList<>());
                parPlage.put("20H-08H", new ArrayList<>());

                for (StructureDonnee.LigneVenteJournalier v : source) {
                    String plage = determinerPlageHoraire(v.getHeureVente());
                    parPlage.get(plage).add(v);
                }

                Map<String, TotauxEncaissement> recapMap = (totauxParTranche != null)
                        ? totauxParTranche
                        : BilanVente.TotauxEncaissementParTranche(dateEffective);

                BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                String[] clesPlages = { "08H-14H", "14H-20H", "20H-08H" };
                String[] titresPlages = {
                        "Plage 1 (08H - 14H)",
                        "Plage 2 (14H - 20H)",
                        "Plage 3 (20H - 08H)"
                };

                for (int i = 0; i < clesPlages.length; i++) {
                    String cle = clesPlages[i];
                    List<StructureDonnee.LigneVenteJournalier> lignesPlage = parPlage.get(cle);

                    if (yRef[0] < 150) {
                        stream[0] = tournerPage(document, stream[0]);
                        yRef[0] = PAGE_HEIGHT - MARGE;
                    }

                    yRef[0] -= 14;
                    stream[0].beginText();
                    stream[0].setFont(fontBold, 10.5f);
                    stream[0].newLineAtOffset(MARGE, yRef[0]);
                    stream[0].showText(titresPlages[i]);
                    stream[0].endText();
                    yRef[0] -= 14;

                    stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                    yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);

                    if (lignesPlage.isEmpty()) {
                        float rowHeight = 18f;
                        stream[0].setLineWidth(0.5f);
                        stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                        stream[0].addRect(MARGE, yRef[0] - rowHeight, tableWidth, rowHeight);
                        stream[0].stroke();

                        String msg = "Aucune vente enregistrée pour cette plage";
                        float textWidth = font.getStringWidth(msg) / 1000 * 9;
                        float textX = MARGE + (tableWidth - textWidth) / 2;
                        stream[0].beginText();
                        stream[0].setFont(font, 9);
                        stream[0].newLineAtOffset(textX, yRef[0] - 13);
                        stream[0].showText(msg);
                        stream[0].endText();
                        yRef[0] -= rowHeight;
                    } else {
                        int num = 1;
                        for (StructureDonnee.LigneVenteJournalier v : lignesPlage) {
                            BigDecimal montant = v.getMontantTotal() != null
                                    ? v.getMontantTotal().setScale(2, RoundingMode.HALF_UP)
                                    : zero;

                            String[] row = {
                                    String.valueOf(num++),
                                    v.getNumeroRecu(),
                                    v.getIdentifiantBinome(),
                                    v.getTypeEncaissement(),
                                    v.getStatutVente(),
                                    montant.toPlainString()
                            };

                            float h = calculerHauteur(row, colWidths, font, fontSize);
                            if (yRef[0] - h < Y_MIN_NEW) {
                                stream[0] = tournerPage(document, stream[0]);
                                yRef[0] = PAGE_HEIGHT - MARGE;
                                stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                                yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);
                            }

                            yRef[0] = drawTableRow(stream[0], row, colWidths, yRef[0], font, fontSize);
                        }
                    }

                    TotauxEncaissement statsPlage = recapMap.get(cle);
                    String[] valeursPlage = extraireValeursRecap(statsPlage, zero);

                    float recapH = calculerHauteur(recapHeaders, recapWidths, fontBold, fontSize);
                    if (yRef[0] - (recapH + 30f) < Y_MIN_NEW) {
                        stream[0] = tournerPage(document, stream[0]);
                        yRef[0] = PAGE_HEIGHT - MARGE;
                    }

                    yRef[0] -= 6;
                    dessinerRecapEncaissements(stream[0], recapHeaders, recapWidths, tableWidth,
                            valeursPlage, fondRecapPlage, bordureRecapPlage, fontBold, fontSize, yRef);
                    yRef[0] -= 18;
                }

                TotauxEncaissement recapJour = recapMap.get("TOTAL_JOUR");
                if (recapJour != null) {
                    String[] valeursJour = extraireValeursRecap(recapJour, zero);
                    float jourH = calculerHauteur(recapHeaders, recapWidths, fontBold, fontSize);
                    if (yRef[0] - (jourH + 42f) < Y_MIN_NEW) {
                        stream[0] = tournerPage(document, stream[0]);
                        yRef[0] = PAGE_HEIGHT - MARGE;
                    }

                    yRef[0] -= 8;
                    stream[0].beginText();
                    stream[0].setFont(fontBold, 10.5f);
                    stream[0].newLineAtOffset(MARGE, yRef[0]);
                    stream[0].showText("Récapitulatif Global Journée");
                    stream[0].endText();
                    yRef[0] -= 14;

                    dessinerRecapEncaissements(stream[0], recapHeaders, recapWidths, tableWidth,
                            valeursJour, fondRecapJour, java.awt.Color.BLACK, fontBold, fontSize, yRef);
                }

            } finally {
                if (stream[0] != null) {
                    try {
                        stream[0].close();
                    } catch (IOException ignored) {
                    }
                }
            }

            java.io.File dossier = new java.io.File(cheminRacine);
            if (!dossier.exists()) {
                dossier.mkdirs();
            }

            document.save(cheminFichier);
            System.out.println("PDF Détail Ventes généré avec succès : " + cheminFichier);
            Functions.ouvrirPdfDansNavigateur(cheminFichier);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String determinerPlageHoraire(String heureVente) {
        if (heureVente == null || heureVente.isBlank()) {
            return "20H-08H";
        }
        try {
            int heure = Integer.parseInt(heureVente.split(":")[0].trim());
            if (heure >= 8 && heure < 14) {
                return "08H-14H";
            }
            if (heure >= 14 && heure < 20) {
                return "14H-20H";
            }
            return "20H-08H";
        } catch (Exception e) {
            return "20H-08H";
        }
    }

    private static String[] extraireValeursRecap(TotauxEncaissement stats, BigDecimal zero) {
        BigDecimal esp = (stats != null && stats.getTotalEspeces() != null)
                ? stats.getTotalEspeces().setScale(2, RoundingMode.HALF_UP)
                : zero;
        BigDecimal mm = (stats != null && stats.getTotalMobileMoney() != null)
                ? stats.getTotalMobileMoney().setScale(2, RoundingMode.HALF_UP)
                : zero;
        BigDecimal tot = (stats != null && stats.getTotalGeneral() != null)
                ? stats.getTotalGeneral().setScale(2, RoundingMode.HALF_UP)
                : zero;
        return new String[] { esp.toPlainString(), mm.toPlainString(), tot.toPlainString() };
    }

    public static void BilanMensuelPdf(List<InfoPDFBilanMensuel> liste, int mois, int annee) {
        TotauxEncaissement totauxMensuels = BilanVente.TotauxEncaissementMensuel(mois, annee);
        BilanMensuelPdf(liste, mois, annee, totauxMensuels);
    }

    public static void BilanMensuelPdf(List<InfoPDFBilanMensuel> liste, int mois, int annee,
            TotauxEncaissement totauxEncaissement) {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            float fontSize = 9f;
            float[] yRef = { PAGE_HEIGHT - 50 };
            String moisDeuxChiffres = String.format("%02d", mois);

            PDPageContentStream[] stream = { new PDPageContentStream(document, page) };
            try {
                String libelleMois = java.time.Month.of(mois)
                        .getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.FRENCH)
                        .toUpperCase(java.util.Locale.FRENCH);
                String titreTexte = "BILAN MENSUEL - " + libelleMois + " " + annee;

                // Titre centré
                stream[0].beginText();
                stream[0].setFont(fontBold, 12);
                float titreWidth = fontBold.getStringWidth(titreTexte) / 1000 * 12;
                float titreX = (PDRectangle.A4.getWidth() - titreWidth) / 2;
                stream[0].newLineAtOffset(titreX, yRef[0]);
                stream[0].showText(titreTexte);
                stream[0].endText();

                float underlineY = yRef[0] - 2;
                stream[0].moveTo(titreX, underlineY);
                stream[0].lineTo(titreX + titreWidth, underlineY);
                stream[0].stroke();
                yRef[0] -= 28;

                // Sous-titre date de génération + signature
                stream[0].setFont(fontBold, 10);
                float subtitleX = MARGE;
                stream[0].beginText();
                stream[0].newLineAtOffset(subtitleX, yRef[0]);
                stream[0].showText("Généré le " + dateHeureAffichage);
                stream[0].endText();

                stream[0].beginText();
                stream[0].newLineAtOffset(subtitleX + 4 * 100, yRef[0]);
                stream[0].showText("PAR GESTOCKS");
                stream[0].endText();
                yRef[0] -= 16;

                // Précision du point de départ mensuel (01/MM/AAAA à 08h00)
                String referenceDebut = "Stock initial (Qté Déb.) arrêté au 01/" + moisDeuxChiffres + "/" + annee
                        + " à 08h00";
                stream[0].beginText();
                stream[0].setFont(font, 8.5f);
                stream[0].newLineAtOffset(subtitleX, yRef[0]);
                stream[0].showText(referenceDebut);
                stream[0].endText();
                yRef[0] -= 22;

                // En-têtes du tableau produits (7 colonnes)
                String[] enTetes = {
                        "N°", "Nom Produit", "Qté Déb.", "Qté Cons.", "Qté Rest.", "P.U. (FCFA)", "Total (FCFA)"
                };
                float[] colWidths = { 25, 165, 55, 60, 55, 75, 70 };

                float tableWidth = 0;
                for (float w : colWidths) {
                    tableWidth += w;
                }

                stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);

                int num = 1;
                BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                BigDecimal totalMontant = zero;

                if (liste == null || liste.isEmpty()) {
                    float rowHeight = 18f;

                    if (yRef[0] - rowHeight < Y_MIN_NEW) {
                        stream[0] = tournerPage(document, stream[0]);
                        yRef[0] = PAGE_HEIGHT - MARGE;
                        stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                        yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);
                    }

                    stream[0].setLineWidth(0.5f);
                    stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                    stream[0].addRect(MARGE, yRef[0] - rowHeight, tableWidth, rowHeight);
                    stream[0].stroke();

                    String messageVide = "Aucune vente enregistrée pour ce mois";
                    float textWidth = font.getStringWidth(messageVide) / 1000 * 9;
                    float textX = MARGE + (tableWidth - textWidth) / 2;
                    float textY = yRef[0] - 13;

                    stream[0].beginText();
                    stream[0].setFont(font, 9);
                    stream[0].newLineAtOffset(textX, textY);
                    stream[0].showText(messageVide);
                    stream[0].endText();

                    yRef[0] -= rowHeight;
                } else {
                    for (InfoPDFBilanMensuel item : liste) {
                        BigDecimal prixUnitaire = item.getPrixUnitaire() != null
                                ? item.getPrixUnitaire().setScale(2, RoundingMode.HALF_UP)
                                : zero;

                        BigDecimal ligneTotal = item.getPrixTotal() != null
                                ? item.getPrixTotal().setScale(2, RoundingMode.HALF_UP)
                                : zero;

                        totalMontant = totalMontant.add(ligneTotal);

                        String[] data = {
                                String.valueOf(num++),
                                item.getNomProduit(),
                                String.valueOf(item.getQuantiteDepart()),
                                String.valueOf(item.getQuantiteConsomme()),
                                String.valueOf(item.getQuantiteRestante()),
                                prixUnitaire.toPlainString(),
                                ligneTotal.toPlainString()
                        };

                        float ligneHauteur = calculerHauteur(data, colWidths, font, fontSize);

                        if (yRef[0] - ligneHauteur < Y_MIN_NEW) {
                            stream[0] = tournerPage(document, stream[0]);
                            yRef[0] = PAGE_HEIGHT - MARGE;
                            stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                            yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);
                        }

                        yRef[0] = drawTableRow(stream[0], data, colWidths, yRef[0], font, fontSize);
                    }
                }

                // Ligne de chiffre d'affaires produits mensuel
                String[] dataTotal = {
                        "",
                        "Chiffre d'affaires (Produits)",
                        "",
                        "",
                        "",
                        "",
                        totalMontant.setScale(2, RoundingMode.HALF_UP).toPlainString()
                };
                float hauteurTotal = calculerHauteur(dataTotal, colWidths, fontBold, fontSize);
                if (yRef[0] - hauteurTotal < Y_MIN_NEW) {
                    stream[0] = tournerPage(document, stream[0]);
                    yRef[0] = PAGE_HEIGHT - MARGE;
                    stream[0].setStrokingColor(new java.awt.Color(180, 180, 180));
                    yRef[0] = drawTableHeader(stream[0], enTetes, colWidths, yRef[0], fontBold);
                }

                stream[0].setLineWidth(1.0f);
                stream[0].setStrokingColor(java.awt.Color.BLACK);
                yRef[0] = drawTableRow(stream[0], dataTotal, colWidths, yRef[0], fontBold, fontSize);

                // ==========================================
                // RÉCAPITULATIF MENSUEL DES ENCAISSEMENTS
                // ==========================================
                TotauxEncaissement statsMois = (totauxEncaissement != null)
                        ? totauxEncaissement
                        : BilanVente.TotauxEncaissementMensuel(mois, annee);

                BigDecimal especes = (statsMois != null && statsMois.getTotalEspeces() != null)
                        ? statsMois.getTotalEspeces().setScale(2, RoundingMode.HALF_UP)
                        : zero;
                BigDecimal mobileMoney = (statsMois != null && statsMois.getTotalMobileMoney() != null)
                        ? statsMois.getTotalMobileMoney().setScale(2, RoundingMode.HALF_UP)
                        : zero;
                BigDecimal totalEnc = (statsMois != null && statsMois.getTotalGeneral() != null)
                        ? statsMois.getTotalGeneral().setScale(2, RoundingMode.HALF_UP)
                        : zero;

                String[] recapHeaders = { "Espèces", "Mobile Money", "Total Encaissements" };
                float[] recapWidths = {
                        tableWidth / 3f,
                        tableWidth / 3f,
                        tableWidth - (2 * (tableWidth / 3f))
                };
                String[] valeursMois = {
                        especes.toPlainString(),
                        mobileMoney.toPlainString(),
                        totalEnc.toPlainString()
                };

                float recapHeaderHeight = calculerHauteur(recapHeaders, recapWidths, fontBold, fontSize);
                float hauteurBlocRecap = recapHeaderHeight
                        + calculerHauteur(valeursMois, recapWidths, fontBold, fontSize) + 36f;

                if (yRef[0] - hauteurBlocRecap < Y_MIN_NEW) {
                    stream[0] = tournerPage(document, stream[0]);
                    yRef[0] = PAGE_HEIGHT - MARGE;
                }

                yRef[0] -= 18;
                stream[0].beginText();
                stream[0].setFont(fontBold, 11);
                stream[0].newLineAtOffset(MARGE, yRef[0]);
                stream[0].showText("Récapitulatif Mensuel des Encaissements");
                stream[0].endText();
                yRef[0] -= 14;

                dessinerRecapEncaissements(
                        stream[0],
                        recapHeaders,
                        recapWidths,
                        tableWidth,
                        valeursMois,
                        new java.awt.Color(185, 208, 232),
                        java.awt.Color.BLACK,
                        fontBold,
                        fontSize,
                        yRef);

            } finally {
                if (stream[0] != null) {
                    try {
                        stream[0].close();
                    } catch (IOException ignored) {
                    }
                }
            }

            // Sauvegarde du document
            String cheminRacine = System.getProperty("user.home") + "\\Documents\\GESTOCKS\\Bilan\\";
            String nomDuFichier = "bilan_mensuel_" + annee + "_" + moisDeuxChiffres + "_"
                    + maintenant.format(formatterFichier) + ".pdf";
            String cheminFichier = cheminRacine + nomDuFichier;

            java.io.File dossier = new java.io.File(cheminRacine);
            if (!dossier.exists()) {
                dossier.mkdirs();
            }

            document.save(cheminFichier);
            System.out.println("PDF Bilan mensuel généré avec succès : " + cheminFichier);
            Functions.ouvrirPdfDansNavigateur(cheminFichier);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static float drawTableHeader(PDPageContentStream content, String[] entetes, float[] widths, float y,
            PDFont font) throws IOException {
        float x = MARGE;
        float rowHeight = 20;

        // 1. Définir la couleur de fond (Vert RGB : 7, 157, 64) via java.awt.Color
        content.setNonStrokingColor(new java.awt.Color(7, 157, 64));

        for (int i = 0; i < entetes.length; i++) {
            content.addRect(x, y - rowHeight, widths[i], rowHeight);

            // 2. Remplir le fond ET tracer la bordure en même temps
            content.fillAndStroke();

            // 3. Mettre la couleur en BLANC (ou NOIR) pour le texte de l'en-tête (le vert
            // foncé est un fond sombre, le blanc ressortira mieux)
            content.setNonStrokingColor(java.awt.Color.WHITE);

            // Écrire le texte
            drawText(content, entetes[i], font, 9, x + 3, y - 14);

            // 4. Remettre la couleur de fond verte pour la cellule suivante
            content.setNonStrokingColor(new java.awt.Color(7, 157, 64));

            x += widths[i];
        }

        // Remettre proprement la couleur en noir à la fin pour la suite du document
        content.setNonStrokingColor(java.awt.Color.BLACK);
        return y - rowHeight;
    }

    public static float drawTableRow(PDPageContentStream content, String[] data, float[] widths, float y, PDFont font,
            float fontSize) throws IOException {
        float height = calculerHauteur(data, widths, font, fontSize);
        float x = MARGE;

        for (int i = 0; i < data.length; i++) {
            content.addRect(x, y - height, widths[i], height);
            content.stroke();
            drawMultilineCellule(content, data[i], font, fontSize, x, y - height, widths[i], height);
            x += widths[i];
        }
        return y - height;
    }

    public static void drawText(PDPageContentStream content, String text, PDFont font, float size, float x, float y)
            throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, y);
        content.showText(text);
        content.endText();
    }

    public static void drawMultilineCellule(PDPageContentStream content, String text, PDFont font, float fontSize,
            float x, float y, float width, float height) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();

        for (String word : text.split(" ")) {
            String tentative = line + (line.length() == 0 ? "" : " ") + word;
            float w = font.getStringWidth(tentative) / 1000 * fontSize;
            if (w > width - 6) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(tentative);
            }
        }
        if (line.length() > 0)
            lines.add(line.toString());

        float textY = y + height - fontSize - 4;
        for (String l : lines) {
            content.beginText();
            content.setFont(font, fontSize);
            content.newLineAtOffset(x + 3, textY);
            content.showText(l);
            content.endText();
            textY -= fontSize;
        }
    }

    public static float calculerHauteur(String[] data, float[] widths, PDFont font, float fontSize) throws IOException {
        float max = 0;
        for (int i = 0; i < data.length; i++) {
            int lignes = 1;
            StringBuilder currentLine = new StringBuilder();
            for (String word : data[i].split(" ")) {
                String tentative = currentLine + (currentLine.length() == 0 ? "" : " ") + word;
                float w = font.getStringWidth(tentative) / 1000 * fontSize;
                if (w > widths[i] - 6) {
                    lignes++;
                    currentLine = new StringBuilder(word);
                } else {
                    currentLine = new StringBuilder(tentative);
                }
            }
            float h = lignes * fontSize + 6;
            if (h > max)
                max = h;
        }
        return max;
    }

    //// Generation pdf bilan annuel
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
            stream.showText("Statut : " + statut + "  |   Édité le " + dateGen);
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
