package fbd_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import fbd_api.model.Clube;

public interface ClubeRepository extends JpaRepository<Clube, Long> {

    Optional<Clube> findByNome(String nome);

    Optional<Clube> findByNomeIgnoreCase(String nome);

    List<Clube> findAllByOrderByNomeAsc();
}
