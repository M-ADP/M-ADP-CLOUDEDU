package madp.cloudedu.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class ResourceParams {

    private Integer storage_size_gb;
    private Integer monthly_requests;
    private Integer data_transfer_gb;
    private String compute_instance_type;
    private Integer database_size_gb;
    private Integer v_cpu_count;
    private Integer memory_gb;
    private Integer network_gbps;
}
