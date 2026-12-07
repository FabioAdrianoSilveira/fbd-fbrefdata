package fbd_api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DestaqueSetorDTO(
        String setorCodigo,
        String setorNome,
        Long atletaId,
        String atletaNome) {
}
