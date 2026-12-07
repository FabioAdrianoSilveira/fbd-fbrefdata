package fbd_api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import fbd_api.model.EstatisticaLinha;

public interface EstatisticaLinhaRepository
        extends JpaRepository<EstatisticaLinha, Long> {

    //  Busca estatística de linha pelo ID do atleta.
    Optional<EstatisticaLinha> findByAtletaId(Long atletaId);
}
