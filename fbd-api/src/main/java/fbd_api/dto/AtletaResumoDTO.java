package fbd_api.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AtletaResumoDTO(
    Long id,
    String nome,
    String nacionalidade,
    List<String> posicoes,
    String tipoPosicao,
    boolean favoritado
) {
}