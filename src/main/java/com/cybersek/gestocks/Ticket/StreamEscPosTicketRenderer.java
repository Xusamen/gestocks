package com.cybersek.gestocks.Ticket;

import com.github.anastaciocintra.escpos.EscPos;
import com.github.anastaciocintra.escpos.EscPosConst;
import com.github.anastaciocintra.escpos.Style;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Moteur ESC/POS commun écrivant sur un OutputStream (fichier, mémoire ou imprimante).
 */
public class StreamEscPosTicketRenderer implements TicketRenderer {

    private final OutputStream out;
    private final TicketLayoutBuilder layoutBuilder;
    private final String charsetName;

    public StreamEscPosTicketRenderer(OutputStream out, ConfigPharmacie config) {
        this.out = out;
        this.layoutBuilder = new TicketLayoutBuilder(config);
        this.charsetName = config != null && config.getCharsetImprimante() != null
                ? config.getCharsetImprimante()
                : "CP858";
    }

    @Override
    public void render(DonneesTicket donnees) throws IOException {
        List<String> lignes = layoutBuilder.construireLignes(donnees);
        Charset charset = resoudreCharset(charsetName);

        EscPos escpos = new EscPos(out);
        Style styleNormal = new Style()
                .setFontName(Style.FontName.Font_A_Default)
                .setJustification(EscPosConst.Justification.Left_Default);

        for (String ligne : lignes) {
            byte[] encoded = ligne.getBytes(charset);
            escpos.write(styleNormal, new String(encoded, charset));
            escpos.writeLF("");
        }

        // Avance de quelques lignes puis coupe du papier (commande ESC/POS GS V)
        escpos.feed(4);
        escpos.cut(EscPos.CutMode.PART);
        out.flush();
    }

    private Charset resoudreCharset(String codePage) {
        if ("CP1252".equalsIgnoreCase(codePage) || "WINDOWS-1252".equalsIgnoreCase(codePage)) {
            return Charset.forName("windows-1252");
        }
        try {
            return Charset.forName("IBM858");
        } catch (Exception ignored) {
            return StandardCharsets.ISO_8859_1;
        }
    }
}