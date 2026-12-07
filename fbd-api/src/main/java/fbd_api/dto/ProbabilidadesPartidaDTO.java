package fbd_api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProbabilidadesPartidaDTO(
        double vitoriaClubeA,
        double empate,
        double vitoriaClubeB) {
}
