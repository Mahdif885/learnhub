package com.learnhub.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class StripeGatewayTest {

    @Test
    void formEncodesNestedKeysAndSkipsNulls() {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("line_items[0][price_data][product_data][name]", "SQL : interroger une base");
        form.put("success_url", "http://localhost:3000/payment/return?session_id={CHECKOUT_SESSION_ID}");
        form.put("customer_email", null);
        assertThat(StripeGateway.formEncode(form)).isEqualTo(
                "line_items%5B0%5D%5Bprice_data%5D%5Bproduct_data%5D%5Bname%5D=SQL+%3A+interroger+une+base"
                        + "&success_url=http%3A%2F%2Flocalhost%3A3000%2Fpayment%2Freturn%3Fsession_id%3D%7BCHECKOUT_SESSION_ID%7D");
    }

    @Test
    void readsSubscriptionState() throws Exception {
        var json = new ObjectMapper();
        var active = StripeGateway.subscription(json.readTree(
                "{\"id\":\"sub_1\",\"status\":\"active\",\"cancel_at_period_end\":true,\"current_period_end\":1800000000}"));
        assertThat(active.active()).isTrue();
        assertThat(active.cancelAtPeriodEnd()).isTrue();
        assertThat(active.currentPeriodEnd()).isEqualTo(Instant.ofEpochSecond(1_800_000_000L));

        var pastDue = StripeGateway.subscription(json.readTree("{\"id\":\"sub_1\",\"status\":\"past_due\"}"));
        assertThat(pastDue.active()).isFalse();
        assertThat(pastDue.currentPeriodEnd()).isNull();
    }
}
