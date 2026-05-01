package madp.cloudedu.domain.exception;

public class CloudMappingNotFoundException extends RuntimeException {
    
    public CloudMappingNotFoundException(String madpFunctionCode) {
        super("Cloud mapping not found for M-ADP function: " + madpFunctionCode);
    }
}