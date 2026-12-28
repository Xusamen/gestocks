package com.cybersek.gestocks.Ticket;

import java.util.List;

public class ConfigPharmacie {
    public static final int LARGEUR_COLONNES = 48;

    private final List<String> lignesEnTete;
    private final String piedDePage;
    private final String charsetImprimante;

    public ConfigPharmacie(List<String> lignesEnTete, String piedDePage, String charsetImprimante) {
        this.lignesEnTete = List.copyOf(lignesEnTete);
        this.piedDePage = piedDePage;
        this.charsetImprimante = charsetImprimante;
    }

    public static ConfigPharmacie parDefaut() {
        return new ConfigPharmacie(
                List.of(
                        "PHARMACIE WEND ZINKRE",
                        "09 BP 1126 OUAGADOUGOU 09",
                        "TEL : 25 46 54 24 / 78 04 87 70"
                ),
                "MERCI POUR LA CONFIANCE & NOS SOUHAITS DE BONNE SANTE",
                "CP858"
        );
    }

    public List<String> getLignesEnTete() {
        return lignesEnTete;
    }

    public String getPiedDePage() {
        return piedDePage;
    }

    public String getCharsetImprimante() {
        return charsetImprimante;
    }
}