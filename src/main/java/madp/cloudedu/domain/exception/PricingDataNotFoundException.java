package madp.cloudedu.domain.exception;

public class PricingDataNotFoundException extends RuntimeException {
    
    public PricingDataNotFoundException(String serviceCode) {
        super("Pricing data not found for service: " + serviceCode);
    }
}