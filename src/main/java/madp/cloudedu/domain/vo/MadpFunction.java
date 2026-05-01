package madp.cloudedu.domain.vo;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@EqualsAndHashCode
public class MadpFunction {
    
    private final String code;
    private final String name;
    private final LocalDate effectiveDate;

    public MadpFunction(String code, String name, LocalDate effectiveDate) {
        this.code = code;
        this.name = name;
        this.effectiveDate = effectiveDate;
    }

    public static MadpFunction of(String code, String name) {
        return new MadpFunction(code, name, LocalDate.now());
    }
}