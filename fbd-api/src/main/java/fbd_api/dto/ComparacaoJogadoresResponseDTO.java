package fbd_api.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ComparacaoJogadoresResponseDTO(
        AtletaDetalheResponseDTO jogadorA,
        AtletaDetalheResponseDTO jogadorB,
        List<MetricaComparacaoDTO> metricas) {
}
