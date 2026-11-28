package com.learnhub.invoice;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InvoicePdfGeneratorTest {

    private final InvoicePdfGenerator generator = new InvoicePdfGenerator();

    @Test
    void generatesAnA4InvoiceMarkedAsATestPayment() throws Exception {
        var data = new InvoiceData("LH-2026-000042", Instant.parse("2026-11-20T09:30:00Z"), "Amira Trabelsi",
                "amira@example.tn", "Cours en ligne : Bases de données et SQL, un titre assez long pour passer à la ligne",
                4900, "eur", "simulated", null);

        try (PDDocument doc = Loader.loadPDF(generator.generate(data))) {
            assertThat(doc.getNumberOfPages()).isEqualTo(1);
            assertThat(doc.getDocumentInformation().getTitle()).isEqualTo("Facture LH-2026-000042");
            String text = new PDFTextStripper().getText(doc);
            assertThat(text)
                    .contains("FACTURE")
                    .contains("LH-2026-000042")
                    .contains("Amira Trabelsi")
                    .contains("amira@example.tn")
                    .contains("Bases de données et SQL")
                    .contains("49,00 €")
                    .contains("41,18 €")
                    .contains("TVA (19 %)")
                    .contains("7,82 €")
                    .contains("Document de démonstration")
                    .contains("20 novembre 2026");
        }
    }

    @Test
    void worksOutTheVatFromATaxIncludedPrice() {
        assertThat(InvoicePdfGenerator.netCents(4900)).isEqualTo(4118);
        assertThat(InvoicePdfGenerator.netCents(990)).isEqualTo(832);
        assertThat(InvoicePdfGenerator.netCents(0)).isZero();
    }

    @Test
    void formatsAmounts() {
        assertThat(InvoicePdfGenerator.money(4900, "EUR")).isEqualTo("49,00 €");
        assertThat(InvoicePdfGenerator.money(123456, "usd")).isEqualTo("1 234,56 USD");
        assertThat(InvoicePdfGenerator.money(5, "EUR")).isEqualTo("0,05 €");
    }
}
