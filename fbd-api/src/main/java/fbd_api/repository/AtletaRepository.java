package fbd_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import fbd_api.model.Atleta;

public interface AtletaRepository extends JpaRepository<Atleta, Long> {

    Optional<Atleta> findByNomeAndClubeId(String nome, Long clubeId);

    @EntityGraph(attributePaths = { "clube", "posicoes", "estatisticaGoleiro", "estatisticaLinha" })
    List<Atleta> findByClubeId(Long clubeId);

    @Override
    @EntityGraph(attributePaths = { "clube", "posicoes", "estatisticaGoleiro", "estatisticaLinha" })
    Optional<Atleta> findById(Long id);
}