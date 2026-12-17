package fr.iolabs.leaf.payment.models;

public class PaymentMethodCheckout {
	private String url;

	public PaymentMethodCheckout() {
	}

	public PaymentMethodCheckout(String url) {
		this.url = url;
	}

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}
}
