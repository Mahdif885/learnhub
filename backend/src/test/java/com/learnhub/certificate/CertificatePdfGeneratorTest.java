package com.learnhub.certificate;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class CertificatePdfGeneratorTest {

    private final CertificatePdfGenerator generator = new CertificatePdfGenerator();

    @Test
    void generatesALandscapePdfWithPersonalizedText() throws Exception {
        var data = new CertificateData("LH-2026-ABCD1234", "Amira Trabelsi", "Introduction à React",
                "Sami Ben Ali", Instant.parse("2026-10-28T10:00:00Z"), 87.5, "2 modules, 5 leçons et 1 quiz",
                "http://localhost:3000/certificates/verify/LH-2026-ABCD1234");

        byte[] pdf = generator.generate(data);

        assertThat(pdf).isNotEmpty();
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            assertThat(doc.getNumberOfPages()).isEqualTo(1);
            var box = doc.getPage(0).getMediaBox();
            assertThat(box.getWidth()).isGreaterThan(box.getHeight());

            String text = new PDFTextStripper().getText(doc);
            assertThat(text)
                    .contains("Amira Trabelsi")
                    .contains("Introduction à React")
                    .contains("Sami Ben Ali")
                    .contains("LH-2026-ABCD1234")
                    .contains("88 %")
                    .contains("2 modules, 5 leçons et 1 quiz");
        }
    }

    @Test
    void replacesCharactersTheStandardFontCannotPrint() {
        assertThat(CertificatePdfGenerator.toWinAnsi("l’apprenant — Ōsaka")).isEqualTo("l'apprenant - Osaka");
        assertThat(CertificatePdfGenerator.toWinAnsi("محمد")).isEqualTo("????");
    }
}
