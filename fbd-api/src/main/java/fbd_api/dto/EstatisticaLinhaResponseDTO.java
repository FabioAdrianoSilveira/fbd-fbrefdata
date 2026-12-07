package fbd_api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record EstatisticaLinhaResponseDTO(
    Integer cruzamentos,
    Integer desarmes,
    Integer gols,
    Integer assistencias,
    Integer chutes,
    Integer chutesNoGol
) {
}