package com.learnhub.certificate;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.text.Normalizer;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * Generates a personalized landscape A4 certificate with PDFBox:
 * learner name, course, trainer, date, score, unique code and a QR code to the public verification page.
 */
@Component
public class CertificatePdfGenerator {

    // LearnHub colors (frontend theme tokens): forest ink, saffron for achievement, muted green-grey
    private static final Color PRIMARY = new Color(0x17, 0x32, 0x2B);
    private static final Color ACCENT = new Color(0xE8, 0xB2, 0x3A);
    private static final Color GREEN = new Color(0x1E, 0x6B, 0x52);
    private static final Color MUTED = new Color(0x55, 0x64, 0x5E);
    private static final DateTimeFormatter DATE_FR =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH).withZone(ZoneId.of("Africa/Tunis"));

    private final PDType1Font titleFont = new PDType1Font(Standard14Fonts.FontName.TIMES_BOLD);
    private final PDType1Font nameFont = new PDType1Font(Standard14Fonts.FontName.TIMES_BOLD_ITALIC);
    private final PDType1Font bodyFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDType1Font bodyBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public byte[] generate(CertificateData data) {
        PDRectangle landscape = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(landscape);
            doc.addPage(page);
            setMetadata(doc, data);

            float w = landscape.getWidth();
            float h = landscape.getHeight();
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                drawBorders(cs, w, h);
                drawLogo(cs, 62, h - 92);

                centered(cs, titleFont, 38, PRIMARY, "CERTIFICAT DE RÉUSSITE", w, h - 135);
                centered(cs, bodyFont, 14, MUTED, "Ce certificat est décerné à", w, h - 180);
                centered(cs, nameFont, 34, PRIMARY, data.learnerName(), w, h - 228);

                cs.setStrokingColor(ACCENT);
                cs.setLineWidth(1.5f);
                cs.moveTo(w / 2 - 180, h - 242);
                cs.lineTo(w / 2 + 180, h - 242);
                cs.stroke();

                centered(cs, bodyFont, 14, MUTED, "pour avoir complété avec succès la formation", w, h - 276);
                centered(cs, bodyBold, 22, GREEN, data.courseTitle(), w, h - 308);
                float y = h - 334;
                if (data.programSummary() != null) {
                    centered(cs, bodyFont, 12, MUTED, data.programSummary(), w, y);
                    y -= 20;
                }
                if (data.finalScore() != null) {
                    centered(cs, bodyFont, 12, MUTED,
                            "avec un score final de %.0f %%".formatted(data.finalScore()), w, y);
                }

                // Footer: date (left), trainer signature line (center)
                text(cs, bodyFont, 11, MUTED, "Délivré le", 90, 120);
                text(cs, bodyBold, 13, PRIMARY, DATE_FR.format(data.issuedAt()), 90, 102);

                cs.setStrokingColor(MUTED);
                cs.setLineWidth(0.8f);
                cs.moveTo(w / 2 - 110, 118);
                cs.lineTo(w / 2 + 110, 118);
                cs.stroke();
                centered(cs, bodyBold, 13, PRIMARY, data.trainerName(), w, 100);
                centered(cs, bodyFont, 10, MUTED, "Formateur", w, 86);

                // QR code + verification code (right)
                PDImageXObject qr = LosslessFactory.createFromImage(doc, qrCode(data.verificationUrl(), 300));
                cs.drawImage(qr, w - 175, 78, 90, 90);
                text(cs, bodyFont, 8, MUTED, "Code : " + data.code(), w - 182, 66);

                centered(cs, bodyFont, 9, MUTED, "Vérifiez l'authenticité de ce certificat : " + data.verificationUrl(), w, 52);
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Certificate generation failed", e);
        }
    }

    /** The LearnHub mark (ink square, white L, saffron dot) and wordmark, bottom-left corner at (x, y). */
    private void drawLogo(PDPageContentStream cs, float x, float y) throws IOException {
        float size = 26;
        float s = size / 32f; // the mark is drawn on a 32-unit grid, like frontend/public/favicon.svg
        cs.setNonStrokingColor(PRIMARY);
        cs.addRect(x, y, size, size);
        cs.fill();
        // "L": SVG path M8 22 V10 h3 v9.5 h6 V22 z (y axis pointing down in SVG, up in PDF)
        cs.setNonStrokingColor(Color.WHITE);
        cs.moveTo(x + 8 * s, y + (32 - 22) * s);
        cs.lineTo(x + 8 * s, y + (32 - 10) * s);
        cs.lineTo(x + 11 * s, y + (32 - 10) * s);
        cs.lineTo(x + 11 * s, y + (32 - 19.5f) * s);
        cs.lineTo(x + 17 * s, y + (32 - 19.5f) * s);
        cs.lineTo(x + 17 * s, y + (32 - 22) * s);
        cs.closePath();
        cs.fill();
        circle(cs, x + 22.5f * s, y + (32 - 11.5f) * s, 3 * s, ACCENT);
        text(cs, bodyBold, 15, PRIMARY, "LearnHub", x + size + 8, y + 8);
    }

    /** Filled circle from four Bézier curves (PDF has no circle operator). */
    private static void circle(PDPageContentStream cs, float cx, float cy, float r, Color color) throws IOException {
        float k = 0.5523f * r;
        cs.setNonStrokingColor(color);
        cs.moveTo(cx + r, cy);
        cs.curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r);
        cs.curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy);
        cs.curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r);
        cs.curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy);
        cs.closePath();
        cs.fill();
    }

    private void drawBorders(PDPageContentStream cs, float w, float h) throws IOException {
        cs.setStrokingColor(PRIMARY);
        cs.setLineWidth(6);
        cs.addRect(24, 24, w - 48, h - 48);
        cs.stroke();
        cs.setStrokingColor(ACCENT);
        cs.setLineWidth(1.5f);
        cs.addRect(36, 36, w - 72, h - 72);
        cs.stroke();
    }

    private void centered(PDPageContentStream cs, PDType1Font font, float size, Color color, String value, float pageWidth, float y)
            throws IOException {
        String safe = toWinAnsi(value);
        float textWidth = font.getStringWidth(safe) / 1000 * size;
        text(cs, font, size, color, safe, (pageWidth - textWidth) / 2, y);
    }

    private void text(PDPageContentStream cs, PDType1Font font, float size, Color color, String value, float x, float y)
            throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.setNonStrokingColor(color);
        cs.newLineAtOffset(x, y);
        cs.showText(toWinAnsi(value));
        cs.endText();
    }

    /**
     * Standard 14 fonts only support WinAnsi (Latin) characters. Accented Latin letters are kept;
     * anything else is transliterated or replaced. To print Arabic names, embed a TTF font
     * with PDType0Font.load(doc, fontFile) instead.
     */
    public static String toWinAnsi(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value
                .replace('\u2019', '\'').replace('\u2018', '\'')
                .replace('\u201C', '"').replace('\u201D', '"')
                .replace('\u2013', '-').replace('\u2014', '-')
                .replace('\u202F', ' ').replace('\u00A0', ' ');
        StringBuilder sb = new StringBuilder();
        for (char c : normalized.toCharArray()) {
            if (c >= 0x20 && c < 0x7F || c >= 0xA0 && c < 0x100 || c == '\u20AC') { // the euro sign is in WinAnsi
                sb.append(c);
            } else {
                String stripped = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
                sb.append(stripped.length() == 1 && stripped.charAt(0) < 256 ? stripped : "?");
            }
        }
        return sb.toString();
    }

    private BufferedImage qrCode(String content, int size) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size,
                    Map.of(EncodeHintType.MARGIN, 1));
            return MatrixToImageWriter.toBufferedImage(matrix);
        } catch (WriterException e) {
            throw new IllegalStateException("QR code generation failed", e);
        }
    }

    private void setMetadata(PDDocument doc, CertificateData data) {
        PDDocumentInformation info = doc.getDocumentInformation();
        info.setTitle("Certificat - " + toWinAnsi(data.courseTitle()));
        info.setAuthor("LearnHub");
        info.setSubject(toWinAnsi(data.learnerName()));
        info.setKeywords(data.code());
    }
}
