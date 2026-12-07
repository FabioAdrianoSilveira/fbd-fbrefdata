package fbd_api.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AtletaDetalheResponseDTO(
    Long id,
    String nome,
    Long clubeId,
    String clubeNome,
    String nacionalidade,
    List<String> posicoes,
    String tipoPosicao,
    Double mediaPartidas,
    Integer cartaoAmarelo,
    Integer cartaoVermelho,
    Integer segundoCartaoAmarelo,
    boolean favoritado,
    EstatisticaGoleiroResponseDTO estatisticasGoleiro,
    EstatisticaLinhaResponseDTO estatisticasLinha
) {
}