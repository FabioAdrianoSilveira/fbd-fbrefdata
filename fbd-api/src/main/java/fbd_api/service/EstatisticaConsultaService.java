package fbd_api.service;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fbd_api.dto.AtletaDetalheResponseDTO;
import fbd_api.dto.AtletaResumoDTO;
import fbd_api.dto.ClubeResumoDTO;
import fbd_api.dto.EstatisticaGoleiroResponseDTO;
import fbd_api.dto.EstatisticaLinhaResponseDTO;
import fbd_api.model.Atleta;
import fbd_api.model.Clube;
import fbd_api.model.EstatisticaGoleiro;
import fbd_api.model.EstatisticaLinha;
import fbd_api.repository.AtletaRepository;
import fbd_api.repository.ClubeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class EstatisticaConsultaService {

    private static final Collator PT_BR_COLLATOR = Collator.getInstance(Locale.of("pt", "BR"));
    private static final Map<String, Integer> ORDEM_POSICAO = Map.of(
            "DF", 0,
            "MF", 1,
            "FW", 2);
    private static final Map<String, String> SETOR_POR_NOME = Map.of(
            "defesa", "DF",
            "meio", "MF",
            "ataque", "FW");

    static {
        PT_BR_COLLATOR.setStrength(Collator.PRIMARY);
    }

    private final ClubeRepository clubeRepository;
    private final AtletaRepository atletaRepository;

    public List<ClubeResumoDTO> listarClubes() {
        log.debug("Listando clubes ordenados por nome.");
        return clubeRepository.findAllByOrderByNomeAsc().stream()
                .map(this::toClubeResumoDTO)
                .toList();
    }

    public ClubeResumoDTO buscarClubePorId(Long id) {
        return toClubeResumoDTO(obterClubeEntidadePorId(id));
    }

    public List<AtletaResumoDTO> listarElenco(Long clubeId, String tipo, String setor) {
        Clube clube = obterClubeEntidadePorId(clubeId);
        List<Atleta> elenco = atletaRepository.findByClubeId(clube.getId());

        boolean filtrarPorTipo = tipo != null && !tipo.isBlank();
        boolean exigirGoleiro = "goleiro".equalsIgnoreCase(tipo);
        boolean exigirLinha = "linha".equalsIgnoreCase(tipo);

        String codigoSetor = resolverCodigoSetor(setor);

        Comparator<Atleta> comparador = exigirGoleiro
                ? Comparator.comparing(Atleta::getNome, PT_BR_COLLATOR)
                : Comparator.<Atleta, Integer>comparing(a -> rankPosicao(a))
                        .thenComparing(Atleta::getNome, PT_BR_COLLATOR);

        return elenco.stream()
                .filter(a -> {
                    if (!filtrarPorTipo) {
                        return true;
                    }
                    if (exigirGoleiro) {
                        return a.isGoleiro();
                    }
                    if (exigirLinha) {
                        return !a.isGoleiro();
                    }
                    return true;
                })
                .filter(a -> codigoSetor == null || (a.getPosicoes() != null && a.getPosicoes().contains(codigoSetor)))
                .sorted(comparador)
                .map(this::toAtletaResumoDTO)
                .toList();
    }

    public AtletaDetalheResponseDTO buscarAtletaDetalhe(Long atletaId) {
        Atleta atleta = obterAtletaEntidadePorId(atletaId);
        return toAtletaDetalheResponseDTO(atleta);
    }

    public Clube obterClubeEntidadePorId(Long id) {
        return clubeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Clube não encontrado com id: " + id));
    }

    public Atleta obterAtletaEntidadePorId(Long id) {
        return atletaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Atleta não encontrado com id: " + id));
    }

    public ClubeResumoDTO toClubeResumoDTO(Clube clube) {
        return new ClubeResumoDTO(
                clube.getId(),
                clube.getNome(),
                clube.getTotalPartidas(),
                clube.getVitorias(),
                clube.getEmpates(),
                clube.getDerrotas(),
                clube.getGolsMarcados(),
                clube.getGolsSofridos());
    }

    public AtletaResumoDTO toAtletaResumoDTO(Atleta atleta) {
        String tipoPosicao = atleta.isGoleiro() ? "GOLEIRO" : "LINHA";
        List<String> posicoes = atleta.getPosicoes() != null ? List.copyOf(atleta.getPosicoes()) : List.of();
        return new AtletaResumoDTO(
                atleta.getId(),
                atleta.getNome(),
                atleta.getNacionalidade(),
                posicoes,
                tipoPosicao,
                false);
    }

    public AtletaDetalheResponseDTO toAtletaDetalheResponseDTO(Atleta atleta) {
        EstatisticaGoleiroResponseDTO goleiroDto = null;
        EstatisticaLinhaResponseDTO linhaDto = null;

        if (atleta.isGoleiro()) {
            EstatisticaGoleiro g = atleta.getEstatisticaGoleiro();
            if (g != null) {
                goleiroDto = new EstatisticaGoleiroResponseDTO(
                        g.getGolsSofridos(),
                        g.getChutesSofridos(),
                        g.getDefesas(),
                        g.getPorcentagemDefesa(),
                        g.getJogosSemSofrerGols());
            }
        } else {
            EstatisticaLinha l = atleta.getEstatisticaLinha();
            if (l != null) {
                linhaDto = new EstatisticaLinhaResponseDTO(
                        l.getCruzamentos(),
                        l.getDesarmes(),
                        l.getGols(),
                        l.getAssistencias(),
                        l.getChutes(),
                        l.getChutesNoGol());
            }
        }

        String tipoPosicao = atleta.isGoleiro() ? "GOLEIRO" : "LINHA";
        List<String> posicoes = atleta.getPosicoes() != null ? List.copyOf(atleta.getPosicoes()) : List.of();
        Clube clube = atleta.getClube();

        return new AtletaDetalheResponseDTO(
                atleta.getId(),
                atleta.getNome(),
                clube != null ? clube.getId() : null,
                clube != null ? clube.getNome() : null,
                atleta.getNacionalidade(),
                posicoes,
                tipoPosicao,
                atleta.getMediaPartidas(),
                atleta.getCartaoAmarelo(),
                atleta.getCartaoVermelho(),
                atleta.getSegundoCartaoAmarelo(),
                false,
                goleiroDto,
                linhaDto);
    }

    private int rankPosicao(Atleta atleta) {
        if (atleta.getPosicoes() == null || atleta.getPosicoes().isEmpty()) {
            return 99;
        }
        return ORDEM_POSICAO.getOrDefault(atleta.getPosicoes().get(0), 99);
    }

    private String resolverCodigoSetor(String setor) {
        if (setor == null || setor.isBlank()) {
            return null;
        }
        String normalizado = setor.trim().toLowerCase(Locale.ROOT);
        if (SETOR_POR_NOME.containsKey(normalizado)) {
            return SETOR_POR_NOME.get(normalizado);
        }
        String maiusculo = setor.trim().toUpperCase(Locale.ROOT);
        if (List.of("GK", "DF", "MF", "FW").contains(maiusculo)) {
            return maiusculo;
        }
        throw new IllegalArgumentException("Setor inválido: " + setor);
    }
}