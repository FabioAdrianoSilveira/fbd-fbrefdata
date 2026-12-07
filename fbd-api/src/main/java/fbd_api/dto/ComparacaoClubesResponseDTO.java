package fbd_api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ComparacaoClubesResponseDTO(
        ClubeComparacaoDetalheDTO clubeA,
        ClubeComparacaoDetalheDTO clubeB,
        ProbabilidadesPartidaDTO probabilidades) {
}
