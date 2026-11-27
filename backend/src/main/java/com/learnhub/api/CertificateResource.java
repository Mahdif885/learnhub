package com.learnhub.api;

import com.learnhub.dto.certificate.CertificateVerificationDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.CertificateService;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

/**
 * <pre>
 * GET /api/certificates/{code}/pdf      the PDF (owner, course trainer, admin)
 * GET /api/certificates/verify/{code}   public check, used by the page behind the QR code
 * </pre>
 */
@Component
@Path("/certificates")
public class CertificateResource {

    private final CertificateService certificates;
    private final CurrentUser currentUser;

    public CertificateResource(CertificateService certificates, CurrentUser currentUser) {
        this.certificates = certificates;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/{code}/pdf")
    @Produces("application/pdf")
    public Response pdf(@PathParam("code") String code) {
        CertificateService.Pdf pdf = certificates.pdf(code, currentUser.get());
        return Response.ok(pdf.bytes(), "application/pdf")
                .header("Content-Disposition", "attachment; filename=\"" + pdf.fileName() + "\"")
                .header("Content-Length", pdf.bytes().length)
                .build();
    }

    @GET
    @Path("/verify/{code}")
    @Produces(MediaType.APPLICATION_JSON)
    public CertificateVerificationDto verify(@PathParam("code") String code) {
        return certificates.verify(code);
    }
}
