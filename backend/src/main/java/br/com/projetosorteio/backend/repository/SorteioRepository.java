package br.com.projetosorteio.backend.repository;

import br.com.projetosorteio.backend.entity.Sorteio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SorteioRepository extends JpaRepository<Sorteio, Long> {
    List<Sorteio> findByIdSessaoOrderByIdSorteioAsc(Long idSessao);
    void deleteByIdSessao(Long idSessao);
}