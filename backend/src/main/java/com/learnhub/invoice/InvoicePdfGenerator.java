package com.learnhub.invoice;

import com.learnhub.certificate.CertificatePdfGenerator;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;

/**
 * A4 invoice for a paid purchase, drawn with PDFBox: number, buyer, line, amount excluding tax, VAT and total.
 * Prices are shown to learners tax included; the VAT is worked out from them at the Tunisian standard rate.
 * The platform only takes test payments, so every invoice says so in a banner: it is a demonstration document.
 */
@Component
public class InvoicePdfGenerator {

    private static final Color INK = new Color(0x17, 0x32, 0x2B);
    private static final Color GREEN = new Color(0x1E, 0x6B, 0x52);
    private static final Color SAFFRON = new Color(0xE8, 0xB2, 0x3A);
    private static final Color MUTED = new Color(0x55, 0x64, 0x5E);
    private static final Color LINE = new Color(0xD5, 0xDD, 0xDA);
    private static final Color BANNER = new Color(0xFD, 0xF3, 0xDC);
    /** Standard VAT rate in Tunisia, in percent. */
    static final int VAT_PERCENT = 19;
    private static final ZoneId ZONE = ZoneId.of("Africa/Tunis");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH).withZone(ZONE);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMMM yyyy 'à' HH:mm", Locale.FRENCH).withZone(ZONE);

    private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public byte[] generate(InvoiceData data) {
        PDRectangle a4 = PDRectangle.A4;
        float w = a4.getWidth();
        float h = a4.getHeight();
        float left = 56;
        float right = w - 56;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(a4);
            doc.addPage(page);
            metadata(doc, data);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                // Top band and logo
                fill(cs, INK, 0, h - 8, w, 8);
                logo(cs, left, h - 82);
                textRight(cs, bold, 24, INK, "FACTURE", right, h - 66);
                textRight(cs, regular, 10.5f, MUTED, "N° " + data.number(), right, h - 84);
                textRight(cs, regular, 10.5f, MUTED, "Date : " + DATE.format(data.paidAt()), right, h - 99);

                // Test-mode banner
                float bannerY = h - 160;
                fill(cs, BANNER, left, bannerY, right - left, 34);
                fill(cs, SAFFRON, left, bannerY, 4, 34);
                text(cs, bold, 10, INK, "Document de démonstration", left + 14, bannerY + 20);
                text(cs, regular, 9.5f, INK, "Paiement en mode test (" + providerLabel(data.provider())
                        + ") : aucune somme n'a été prélevée. Sans valeur comptable ni fiscale.", left + 14, bannerY + 8);

                // Seller and buyer
                float y = bannerY - 40;
                text(cs, bold, 9, MUTED, "ÉMETTEUR", left, y);
                text(cs, bold, 9, MUTED, "FACTURÉ À", w / 2 + 10, y);
                y -= 17;
                text(cs, bold, 11.5f, INK, "LearnHub", left, y);
                text(cs, bold, 11.5f, INK, data.buyerName(), w / 2 + 10, y);
                y -= 15;
                text(cs, regular, 10.5f, MUTED, "Plateforme de cours en ligne", left, y);
                text(cs, regular, 10.5f, MUTED, data.buyerEmail(), w / 2 + 10, y);
                y -= 14;
                text(cs, regular, 10.5f, MUTED, "Projet académique", left, y);

                // Lines table
                y -= 46;
                float qtyX = right - 170;
                float priceX = right;
                fill(cs, new Color(0xF1, 0xF5, 0xF3), left, y - 8, right - left, 26);
                text(cs, bold, 9.5f, INK, "DÉSIGNATION", left + 10, y);
                textRight(cs, bold, 9.5f, INK, "QTÉ", qtyX, y);
                textRight(cs, bold, 9.5f, INK, "MONTANT HT", priceX - 10, y);
                y -= 30;
                int net = netCents(data.amountCents());
                int vat = data.amountCents() - net;
                List<String> lines = wrap(data.description(), regular, 11, qtyX - left - 70);
                textRight(cs, regular, 11, INK, "1", qtyX, y);
                textRight(cs, regular, 11, INK, money(net, data.currency()), priceX - 10, y);
                for (String line : lines) {
                    text(cs, regular, 11, INK, line, left + 10, y);
                    y -= 15;
                }
                y -= 6;
                rule(cs, left, right, y);

                // Totals
                y -= 24;
                textRight(cs, regular, 10.5f, MUTED, "Total HT", qtyX, y);
                textRight(cs, regular, 10.5f, INK, money(net, data.currency()), priceX - 10, y);
                y -= 18;
                textRight(cs, regular, 10.5f, MUTED, "TVA (" + VAT_PERCENT + " %)", qtyX, y);
                textRight(cs, regular, 10.5f, INK, money(vat, data.currency()), priceX - 10, y);
                y -= 14;
                fill(cs, INK, qtyX - 110, y - 26, priceX - (qtyX - 110), 32);
                text(cs, bold, 11, Color.WHITE, "TOTAL TTC PAYÉ", qtyX - 98, y - 14);
                textRight(cs, bold, 14, SAFFRON, money(data.amountCents(), data.currency()), priceX - 10, y - 15);

                // Payment details
                y -= 70;
                text(cs, bold, 9, MUTED, "PAIEMENT", left, y);
                y -= 16;
                text(cs, regular, 10.5f, INK, "Payé le " + DATE_TIME.format(data.paidAt()) + " par " + providerLabel(data.provider()), left, y);
                if (data.providerReference() != null && !data.providerReference().isBlank()) {
                    y -= 14;
                    text(cs, regular, 9.5f, MUTED, "Référence : " + shorten(data.providerReference(), 70), left, y);
                }

                // Footer
                rule(cs, left, right, 70);
                text(cs, regular, 8.5f, MUTED, "LearnHub - projet de plateforme de cours en ligne. Facture générée automatiquement avec PDFBox.", left, 54);
                text(cs, regular, 8.5f, MUTED, "Accès au contenu acheté : rubrique « Mes cours » de votre compte.", left, 42);
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not generate the invoice", e);
        }
    }

    /** Amount excluding VAT from a price that includes it, to the cent: 49,00 € TTC -> 41,18 € HT (and 7,82 € of VAT). */
    static int netCents(int grossCents) {
        return (int) Math.round(grossCents * 100.0 / (100 + VAT_PERCENT));
    }

    /** "49,00 €" for euros, "49,00 USD" otherwise; plain spaces so the standard fonts can print it. */
    static String money(int cents, String currency) {
        String digits = String.valueOf(Math.abs(cents) / 100);
        StringBuilder grouped = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) {
                grouped.append(' ');
            }
            grouped.append(digits.charAt(i));
        }
        String amount = (cents < 0 ? "-" : "") + grouped + "," + String.format("%02d", Math.abs(cents) % 100);
        String code = currency == null ? "" : currency.toUpperCase(Locale.ROOT);
        return amount + " " + ("EUR".equals(code) ? "€" : code);
    }

    private static String providerLabel(String provider) {
        return "stripe".equals(provider) ? "Stripe (mode test)" : "paiement simulé";
    }

    private static String shorten(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max - 3) + "...";
    }

    /** Splits a text into lines that fit {@code width} points (the course title may be long). */
    private static List<String> wrap(String value, PDType1Font font, float size, float width) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : CertificatePdfGenerator.toWinAnsi(value).split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && font.getStringWidth(candidate) / 1000 * size > width) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines.isEmpty() ? List.of("") : lines;
    }

    private void logo(PDPageContentStream cs, float x, float y) throws IOException {
        float size = 28;
        float s = size / 32f;
        fill(cs, INK, x, y, size, size);
        cs.setNonStrokingColor(Color.WHITE);
        cs.moveTo(x + 8 * s, y + 10 * s);
        cs.lineTo(x + 8 * s, y + 22 * s);
        cs.lineTo(x + 11 * s, y + 22 * s);
        cs.lineTo(x + 11 * s, y + 12.5f * s);
        cs.lineTo(x + 17 * s, y + 12.5f * s);
        cs.lineTo(x + 17 * s, y + 10 * s);
        cs.closePath();
        cs.fill();
        fill(cs, SAFFRON, x + 20 * s, y + 18 * s, 5 * s, 5 * s);
        text(cs, bold, 17, INK, "LearnHub", x + size + 9, y + 8);
    }

    private static void fill(PDPageContentStream cs, Color color, float x, float y, float width, float height) throws IOException {
        cs.setNonStrokingColor(color);
        cs.addRect(x, y, width, height);
        cs.fill();
    }

    private static void rule(PDPageContentStream cs, float from, float to, float y) throws IOException {
        cs.setStrokingColor(LINE);
        cs.setLineWidth(0.8f);
        cs.moveTo(from, y);
        cs.lineTo(to, y);
        cs.stroke();
    }

    private static void text(PDPageContentStream cs, PDType1Font font, float size, Color color, String value, float x, float y)
            throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.setNonStrokingColor(color);
        cs.newLineAtOffset(x, y);
        cs.showText(CertificatePdfGenerator.toWinAnsi(value));
        cs.endText();
    }

    private static void textRight(PDPageContentStream cs, PDType1Font font, float size, Color color, String value, float rightX, float y)
            throws IOException {
        String safe = CertificatePdfGenerator.toWinAnsi(value);
        text(cs, font, size, color, safe, rightX - font.getStringWidth(safe) / 1000 * size, y);
    }

    private static void metadata(PDDocument doc, InvoiceData data) {
        PDDocumentInformation info = doc.getDocumentInformation();
        info.setTitle("Facture " + data.number());
        info.setAuthor("LearnHub");
        info.setSubject(data.description());
        info.setCreator("LearnHub (PDFBox)");
        GregorianCalendar created = GregorianCalendar.from(data.paidAt().atZone(ZONE));
        info.setCreationDate(created);
    }
}
