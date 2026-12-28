package com.cybersek.gestocks.Ticket;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TicketFormatter {

    private static final DateTimeFormatter MYSQL_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE_FMT = DateTimeFormatter.ofPattern("HH:mm");

    /**
     * Formate un montant en FCFA sans décimales avec séparateur de milliers (ex. 12 500 F).
     */
    public static String formaterFcfa(BigDecimal montant) {
        BigDecimal safe = montant != null ? montant : BigDecimal.ZERO;
        long arrondi = safe.setScale(0, RoundingMode.HALF_UP).longValueExact();
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        return df.format(arrondi) + " F";
    }

    /**
     * Formate un nombre entier ou décimal proprement (pour affichage prix unitaire / quantité).
     */
    public static String formaterNombre(BigDecimal valeur) {
        BigDecimal safe = valeur != null ? valeur : BigDecimal.ZERO;
        BigDecimal stripped = safe.stripTrailingZeros();
        if (stripped.scale() <= 0) {
            return stripped.setScale(0, RoundingMode.HALF_UP).toPlainString();
        }
        return stripped.toPlainString();
    }

    /**
     * Découpe un texte en lignes de largeur maximale sans couper au milieu d'un mot quand possible.
     */
    public static List<String> decouperLigne(String texte, int largeurMax) {
        List<String> resultat = new ArrayList<>();
        if (texte == null || texte.isBlank()) {
            resultat.add("");
            return resultat;
        }
        String[] mots = texte.trim().split("\\s+");
        StringBuilder ligneCourante = new StringBuilder();

        for (String mot : mots) {
            if (mot.length() > largeurMax) {
                if (ligneCourante.length() > 0) {
                    resultat.add(ligneCourante.toString());
                    ligneCourante.setLength(0);
                }
                int idx = 0;
                while (idx < mot.length()) {
                    int fin = Math.min(idx + largeurMax, mot.length());
                    resultat.add(mot.substring(idx, fin));
                    idx = fin;
                }
                continue;
            }

            if (ligneCourante.length() == 0) {
                ligneCourante.append(mot);
            } else if (ligneCourante.length() + 1 + mot.length() <= largeurMax) {
                ligneCourante.append(' ').append(mot);
            } else {
                resultat.add(ligneCourante.toString());
                ligneCourante.setLength(0);
                ligneCourante.append(mot);
            }
        }

        if (ligneCourante.length() > 0) {
            resultat.add(ligneCourante.toString());
        }
        return resultat;
    }

    /**
     * Aligne deux blocs (gauche et droite) sur une ligne de largeur exacte.
     */
    public static String alignerGaucheDroite(String gauche, String droite, int largeur) {
        String g = gauche != null ? gauche : "";
        String d = droite != null ? droite : "";
        if (g.length() + d.length() + 1 <= largeur) {
            int espaces = largeur - g.length() - d.length();
            return g + " ".repeat(espaces) + d;
        }
        if (d.length() >= largeur) {
            return d.substring(0, largeur);
        }
        int maxGauche = Math.max(0, largeur - d.length() - 1);
        String gTronque = g.length() > maxGauche ? g.substring(0, maxGauche) : g;
        int espaces = Math.max(1, largeur - gTronque.length() - d.length());
        return gTronque + " ".repeat(espaces) + d;
    }

    public static String separer(int largeur) {
        return "-".repeat(largeur);
    }

    public static String extraireDateJjMmAaaa(String dateVente) {
        if (dateVente == null || dateVente.isBlank()) {
            return "";
        }
        try {
            return LocalDateTime.parse(dateVente.trim(), MYSQL_FMT).format(DATE_FMT);
        } catch (DateTimeParseException e) {
            return dateVente.length() >= 10 ? dateVente.substring(0, 10) : dateVente;
        }
    }

    public static String extraireHeureHhMm(String dateVente) {
        if (dateVente == null || dateVente.isBlank()) {
            return "";
        }
        try {
            return LocalDateTime.parse(dateVente.trim(), MYSQL_FMT).format(HEURE_FMT);
        } catch (DateTimeParseException e) {
            return dateVente.length() >= 16 ? dateVente.substring(11, 16) : "";
        }
    }
}