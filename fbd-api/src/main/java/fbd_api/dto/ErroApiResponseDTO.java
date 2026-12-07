package fbd_api.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroApiResponseDTO(
        Instant ocorridoEm,
        int status,
        String erro,
        String mensagem,
        String caminho,
        List<CampoErroDTO> campos) {
}