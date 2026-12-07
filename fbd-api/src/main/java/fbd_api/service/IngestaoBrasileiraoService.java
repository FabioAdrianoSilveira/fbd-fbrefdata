package fbd_api.service;

import java.text.Normalizer;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import fbd_api.dto.AtletaIngestaoDTO;
import fbd_api.dto.ClubeIngestaoDTO;
import fbd_api.dto.GoleiroIngestaoDTO;
import fbd_api.dto.IngestaoLoteRequestDTO;
import fbd_api.dto.IngestaoResumoResponseDTO;
import fbd_api.dto.LinhaIngestaoDTO;
import fbd_api.model.Atleta;
import fbd_api.model.Clube;
import fbd_api.model.EstatisticaGoleiro;
import fbd_api.model.EstatisticaLinha;
import fbd_api.repository.AtletaRepository;
import fbd_api.repository.ClubeRepository;
import fbd_api.repository.EstatisticaGoleiroRepository;
import fbd_api.repository.EstatisticaLinhaRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
public class IngestaoBrasileiraoService {

    private final ClubeRepository clubeRepository;
    private final AtletaRepository atletaRepository;
    private final EstatisticaGoleiroRepository estatisticaGoleiroRepository;
    private final EstatisticaLinhaRepository estatisticaLinhaRepository;

    @Transactional
    public IngestaoResumoResponseDTO ingerirLote(IngestaoLoteRequestDTO lote) {
        log.info(
                "Iniciando ingestão: {} clubes, {} atletas, {} goleiros, {} linhas.",
                lote.clubes().size(),
                lote.atletas().size(),
                lote.goleiros().size(),
                lote.linhas().size());

        Map<String, Clube> clubesPorChave = processarClubes(lote);
        Map<String, Atleta> atletasPorChave = processarAtletas(lote, clubesPorChave);
        int goleirosSalvos = processarGoleiros(lote, atletasPorChave);
        int linhasSalvas = processarLinhas(lote, atletasPorChave);

        return new IngestaoResumoResponseDTO(
                Instant.now(),
                clubesPorChave.size(),
                atletasPorChave.size(),
                goleirosSalvos,
                linhasSalvas,
                "Dados ingeridos e associados com sucesso.");
    }

    private Map<String, Clube> processarClubes(IngestaoLoteRequestDTO lote) {
        Map<String, Clube> mapaClubes = new HashMap<>();

        // Indexa clubes ja existentes no banco por chave canônica (sem
        // acento/travessão)
        Map<String, Clube> existentesPorChave = new HashMap<>();
        for (Clube c : clubeRepository.findAll()) {
            existentesPorChave.put(chaveCanonica(c.getNome()), c);
        }

        for (ClubeIngestaoDTO dto : lote.clubes()) {
            String nomeLimpo = normalizarTextoExibicao(dto.nome());
            String chave = chaveCanonica(nomeLimpo);

            Clube clube = Optional.ofNullable(existentesPorChave.get(chave))
                    .map(existente -> {
                        existente.atualizarEstatisticas(
                                dto.totalPartidas(),
                                dto.vitorias(),
                                dto.empates(),
                                dto.derrotas(),
                                dto.golsMarcados(),
                                dto.golsSofridos());
                        return existente;
                    })
                    .orElseGet(() -> new Clube(
                            nomeLimpo,
                            dto.totalPartidas(),
                            dto.vitorias(),
                            dto.empates(),
                            dto.derrotas(),
                            dto.golsMarcados(),
                            dto.golsSofridos()));

            Clube salvo = clubeRepository.save(clube);
            existentesPorChave.put(chave, salvo);
            mapaClubes.put(chave, salvo);
        }

        return mapaClubes;
    }

    private Map<String, Atleta> processarAtletas(
            IngestaoLoteRequestDTO lote,
            Map<String, Clube> clubesPorChave) {
        Map<String, Atleta> mapaAtletas = new HashMap<>();

        for (AtletaIngestaoDTO dto : lote.atletas()) {
            Clube clube = resolverClube(dto.clubeNome(), clubesPorChave);
            String nomeAtleta = normalizarTextoExibicao(dto.nome());

            Atleta atleta = atletaRepository.findByNomeAndClubeId(nomeAtleta, clube.getId())
                    .map(existente -> {
                        existente.atualizarDados(
                                dto.nacionalidade(),
                                dto.posicoes(),
                                dto.mediaPartidas(),
                                dto.cartaoAmarelo(),
                                dto.cartaoVermelho(),
                                dto.segundoCartaoAmarelo(),
                                clube);
                        return existente;
                    })
                    .orElseGet(() -> new Atleta(
                            nomeAtleta,
                            dto.nacionalidade(),
                            dto.posicoes(),
                            dto.mediaPartidas(),
                            dto.cartaoAmarelo(),
                            dto.cartaoVermelho(),
                            dto.segundoCartaoAmarelo(),
                            clube));

            clube.adicionarAtleta(atleta);
            Atleta salvo = atletaRepository.save(atleta);
            mapaAtletas.put(chaveAtleta(dto.clubeNome(), nomeAtleta), salvo);
        }

        return mapaAtletas;
    }

    private int processarGoleiros(
            IngestaoLoteRequestDTO lote,
            Map<String, Atleta> atletasPorChave) {
        int contador = 0;

        for (GoleiroIngestaoDTO dto : lote.goleiros()) {
            String chave = chaveAtleta(dto.clubeNome(), dto.atletaNome());
            Atleta atleta = atletasPorChave.get(chave);

            if (atleta == null || !atleta.isGoleiro()) {
                log.warn("Registro de goleiro ignorado para chave: {}", chave);
                continue;
            }

            EstatisticaGoleiro estatistica = estatisticaGoleiroRepository
                    .findByAtletaId(atleta.getId())
                    .map(existente -> {
                        existente.atualizarMetricas(
                                dto.golsSofridos(),
                                dto.chutesSofridos(),
                                dto.defesas(),
                                dto.porcentagemDefesa(),
                                dto.jogosSemSofrerGols());
                        return existente;
                    })
                    .orElseGet(() -> new EstatisticaGoleiro(
                            dto.golsSofridos(),
                            dto.chutesSofridos(),
                            dto.defesas(),
                            dto.porcentagemDefesa(),
                            dto.jogosSemSofrerGols(),
                            atleta));

            atleta.vincularEstatisticaGoleiro(estatistica);
            estatisticaGoleiroRepository.save(estatistica);
            contador++;
        }

        return contador;
    }

    private int processarLinhas(
            IngestaoLoteRequestDTO lote,
            Map<String, Atleta> atletasPorChave) {
        int contador = 0;

        for (LinhaIngestaoDTO dto : lote.linhas()) {
            String chave = chaveAtleta(dto.clubeNome(), dto.atletaNome());
            Atleta atleta = atletasPorChave.get(chave);

            if (atleta == null || atleta.isGoleiro()) {
                log.warn("Registro de linha ignorado para chave: {}", chave);
                continue;
            }

            EstatisticaLinha estatistica = estatisticaLinhaRepository
                    .findByAtletaId(atleta.getId())
                    .map(existente -> {
                        existente.atualizarMetricas(
                                dto.cruzamentos(),
                                dto.desarmes(),
                                dto.gols(),
                                dto.assistencias(),
                                dto.chutes(),
                                dto.chutesNoGol());
                        return existente;
                    })
                    .orElseGet(() -> new EstatisticaLinha(
                            dto.cruzamentos(),
                            dto.desarmes(),
                            dto.gols(),
                            dto.assistencias(),
                            dto.chutes(),
                            dto.chutesNoGol(),
                            atleta));

            atleta.vincularEstatisticaLinha(estatistica);
            estatisticaLinhaRepository.save(estatistica);
            contador++;
        }

        return contador;
    }

    private Clube resolverClube(
            String nomeClube,
            Map<String, Clube> clubesPorChave) {
        String chave = chaveCanonica(nomeClube);
        Clube clube = clubesPorChave.get(chave);
        if (clube != null) {
            return clube;
        }
        return clubeRepository.findAll().stream()
                .filter(c -> chaveCanonica(c.getNome()).equals(chave))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Clube nao encontrado para associação: " + nomeClube));
    }

    private String normalizarTextoExibicao(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.trim().replaceAll("\\s+", " ");
    }

    private String chaveCanonica(String valor) {
        String base = normalizarTextoExibicao(valor)
                .replace("–", "-")
                .replace("—", "-")
                .toLowerCase(Locale.ROOT);
        String semAcentos = Normalizer.normalize(base, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcentos.replaceAll("[^a-z0-9]", "");
    }

    private String chaveAtleta(String clubeNome, String atletaNome) {
        return chaveCanonica(clubeNome) + "::" + chaveCanonica(atletaNome);
    }
}