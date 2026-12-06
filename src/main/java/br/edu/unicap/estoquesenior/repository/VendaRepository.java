package br.edu.unicap.estoquesenior.repository;

import br.edu.unicap.estoquesenior.model.Venda;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VendaRepository extends JpaRepository<Venda, Long> {
    @Override
    @EntityGraph(attributePaths = {"itens", "itens.produto"})
    List<Venda> findAll();

    @Override
    @EntityGraph(attributePaths = {"itens", "itens.produto"})
    Optional<Venda> findById(Long id);
}
