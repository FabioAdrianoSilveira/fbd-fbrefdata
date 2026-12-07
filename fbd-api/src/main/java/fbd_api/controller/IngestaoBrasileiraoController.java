package fbd_api.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.RequestBody;

import fbd_api.dto.IngestaoLoteRequestDTO;
import fbd_api.dto.IngestaoResumoResponseDTO;
import fbd_api.service.IngestaoBrasileiraoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Tag(name = "ingestoes-brasileirao", description = "Endpoints de ingestão de dados extraídos no scraper.")
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/ingestoes-brasileirao")
public class IngestaoBrasileiraoController {

    private final IngestaoBrasileiraoService ingestaoService;

    @Operation(summary = "Ingerir lote de dados", description = "Persiste e associa clubes, atletas, goleiros e linhas.")
    @PostMapping
    public ResponseEntity<IngestaoResumoResponseDTO> ingerirLote(
            @Valid @RequestBody IngestaoLoteRequestDTO lote) {
        log.info("Recebida requisição de ingestão do scraper.");
        IngestaoResumoResponseDTO resumo = ingestaoService.ingerirLote(lote);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .build()
                .toUri();

        return ResponseEntity.created(location).body(resumo);
    }
}