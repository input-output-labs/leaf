package fr.iolabs.leaf.payment.stripe;

import javax.annotation.security.PermitAll;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.google.gson.JsonSyntaxException;

import fr.iolabs.leaf.common.errors.BadRequestException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.net.Webhook;

@RestController
@RequestMapping("/api/payment/stripe")
public class StripeController {

    private static final Logger LOGGER = LoggerFactory.getLogger(StripeController.class);

    @Value("${leaf.payment.stripe.api.key}")
    private String privateKey;

    @Value("${leaf.payment.stripe.api.webhook-secret}")
    private String endpointSecret;

    @Autowired
    private StripeHookService stripeHookService;

    /**
     * To uncomment for testing purposes
     *
     * @CrossOrigin @PostMapping("/payment-links") public Map<String, String>
     *              createPaymentLink(@RequestBody PaymentLinkCreationAction
     *              paymentLinkCreationAction) throws StripeException {
     *              Stripe.apiKey = this.privateKey; return
     *              this.stripeService.createPaymentLink(paymentLinkCreationAction);
     *              }
     *
     * @CrossOrigin @PostMapping("/payment-intent") public String
     *              createPaymentIntent(
     * @RequestBody PaymentIntentCreationAction paymentIntentCreationAction) throws
     *              StripeException { Stripe.apiKey = this.privateKey; return
     *              gson.toJson(this.stripeService.createPaymentIntent(paymentIntentCreationAction));
     *              }
     *
     * @CrossOrigin @PostMapping("/payment-intent/capture") public String
     *              capturePayment(
     * @RequestBody PaymentIntentCaptureAction paymentIntentCaptureAction) throws
     *              StripeException { Stripe.apiKey = this.privateKey; return
     *              gson.toJson(this.stripeService.capturePayment(paymentIntentCaptureAction));
     *              }
     *
     *              /** To uncomment for testing purposes
     *
     * @CrossOrigin @PostMapping("/payment-links") public Map<String, String>
     *              createPaymentLink(@RequestBody PaymentLinkCreationAction
     *              paymentLinkCreationAction) throws StripeException {
     *              Stripe.apiKey = this.privateKey; return
     *              this.stripeService.createPaymentLink(paymentLinkCreationAction);
     *              }
     *
     * @CrossOrigin @PostMapping("/checkout-sessions") public Map<String, Object>
     *              createCheckoutSession(
     * @RequestBody PaymentCheckoutCreationAction paymentCheckoutCreationAction)
     *              throws StripeException { Stripe.apiKey = this.privateKey; return
     *              this.stripeService.createCheckoutSession(paymentCheckoutCreationAction);
     *              }
     **/

    @PermitAll
    @CrossOrigin
    @PostMapping("/webhook")
    public ResponseEntity<Object> checkoutSessionWebhook(@RequestBody String eventReceived,
                                                         @RequestHeader("Stripe-Signature") String sigHeader) throws StripeException {
        Event event = null;

        try {
            event = Webhook.constructEvent(eventReceived, sigHeader, this.endpointSecret);
        } catch (JsonSyntaxException e) {
            LOGGER.warn("Stripe webhook payload rejected", e);
            throw new BadRequestException("Invalid payload");
        } catch (SignatureVerificationException e) {
            LOGGER.warn("Stripe webhook signature rejected", e);
            throw new BadRequestException("Invalid signature");
        }

        switch (event.getType()) {
            case "checkout.session.completed":
                this.stripeHookService.handleCheckoutSessionCompleted(event);
                break;
            case "customer.subscription.updated":
                // Subscription updated : check if trial is over
                this.stripeHookService.handleSubscriptionUpdated(event);
                break;
            case "customer.subscription.deleted":
                // Subscription deleted : no payment method at end of trial
                this.stripeHookService.handleSubscriptionDeleted(event);
                break;
            case "customer.subscription.trial_will_end":
                // Subscription trial will end in 3 days
                this.stripeHookService.handleSubscriptionTrialEnding(event);
                break;
        }
        return ResponseEntity.ok().build();
    }

}