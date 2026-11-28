package com.learnhub.api;

import com.learnhub.dto.payment.CheckoutRequest;
import com.learnhub.dto.payment.CheckoutResponse;
import com.learnhub.dto.payment.ConfirmRequest;
import com.learnhub.dto.payment.PaymentConfigDto;
import com.learnhub.dto.payment.PurchaseDto;
import com.learnhub.dto.payment.SubscriptionDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.InvoiceService;
import com.learnhub.service.PaymentService;
import com.learnhub.service.PremiumService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Course sales and Premium.
 * <pre>
 * GET  /api/payments/config                      public: {provider, currency, premiumMonthlyCents}
 * POST /api/payments/checkout                    {type: COURSE|PREMIUM, courseId?} -> {purchaseId, redirectUrl}
 * POST /api/payments/confirm                     {sessionId} (Stripe) or {purchaseId} -> the purchase, PAID once confirmed
 * GET  /api/payments/purchases/{id}              one of my purchases (simulated checkout page)
 * POST /api/payments/purchases/{id}/pay          simulated provider only: pay without money
 * POST /api/payments/purchases/{id}/cancel       left the payment page
 * GET  /api/payments/mine                        my paid purchases
 * GET  /api/payments/purchases/{id}/invoice      PDF invoice of one of my paid purchases
 * GET  /api/payments/subscription                my Premium
 * POST /api/payments/subscription/cancel|resume  stop or restart the monthly renewal
 * POST /api/payments/webhook                     public, Stripe events (signature checked)
 * </pre>
 */
@Component
@Path("/payments")
@Produces(MediaType.APPLICATION_JSON)
public class PaymentResource {

    private final PaymentService payments;
    private final PremiumService premium;
    private final InvoiceService invoices;
    private final CurrentUser currentUser;

    public PaymentResource(PaymentService payments, PremiumService premium, InvoiceService invoices, CurrentUser currentUser) {
        this.payments = payments;
        this.premium = premium;
        this.invoices = invoices;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/config")
    public PaymentConfigDto config() {
        return payments.config();
    }

    @POST
    @Path("/checkout")
    @Consumes(MediaType.APPLICATION_JSON)
    public CheckoutResponse checkout(@Valid @NotNull CheckoutRequest request) {
        return payments.checkout(request, currentUser.get());
    }

    @POST
    @Path("/confirm")
    @Consumes(MediaType.APPLICATION_JSON)
    public PurchaseDto confirm(@NotNull ConfirmRequest request) {
        return payments.confirm(request.sessionId(), request.purchaseId(), currentUser.get());
    }

    @GET
    @Path("/purchases/{id}/invoice")
    @Produces("application/pdf")
    public Response invoice(@PathParam("id") Long id) {
        InvoiceService.Pdf pdf = invoices.invoice(id, currentUser.get());
        return Response.ok(pdf.bytes(), "application/pdf")
                .header("Content-Disposition", "attachment; filename=\"" + pdf.fileName() + "\"")
                .header("Content-Length", pdf.bytes().length)
                .build();
    }

    @GET
    @Path("/purchases/{id}")
    public PurchaseDto purchase(@PathParam("id") Long id) {
        return payments.pending(id, currentUser.get());
    }

    @POST
    @Path("/purchases/{id}/pay")
    public PurchaseDto paySimulated(@PathParam("id") Long id) {
        return payments.paySimulated(id, currentUser.get());
    }

    @POST
    @Path("/purchases/{id}/cancel")
    public Response cancel(@PathParam("id") Long id) {
        payments.cancel(id, currentUser.get());
        return Response.noContent().build();
    }

    @GET
    @Path("/mine")
    public List<PurchaseDto> mine() {
        return payments.mine(currentUser.get());
    }

    @GET
    @Path("/subscription")
    public SubscriptionDto subscription() {
        return premium.mine(currentUser.get());
    }

    @POST
    @Path("/subscription/cancel")
    public SubscriptionDto cancelSubscription() {
        return premium.setRenewal(currentUser.get(), false);
    }

    @POST
    @Path("/subscription/resume")
    public SubscriptionDto resumeSubscription() {
        return premium.setRenewal(currentUser.get(), true);
    }

    /** Raw body: the signature is computed on the exact bytes Stripe sent. */
    @POST
    @Path("/webhook")
    @Consumes(MediaType.WILDCARD)
    public Map<String, Boolean> webhook(String payload, @HeaderParam("Stripe-Signature") String signature) {
        payments.webhook(payload, signature);
        return Map.of("received", true);
    }
}
