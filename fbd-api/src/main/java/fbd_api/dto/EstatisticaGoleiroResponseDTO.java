package fbd_api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record EstatisticaGoleiroResponseDTO(
    Integer golsSofridos,
    Integer chutesSofridos,
    Integer defesas,
    Double porcentagemDefesa,
    Integer jogosSemSofrerGols
) {
}