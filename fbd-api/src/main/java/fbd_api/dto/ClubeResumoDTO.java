package fbd_api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ClubeResumoDTO(
    Long id,
    String nome,
    Integer totalPartidas,
    Integer vitorias,
    Integer empates,
    Integer derrotas,
    Integer golsMarcados,
    Integer golsSofridos
) {
}