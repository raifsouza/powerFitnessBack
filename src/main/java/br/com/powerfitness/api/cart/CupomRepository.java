package br.com.powerfitness.api.cart;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CupomRepository extends JpaRepository<Cupom, Long> {
    boolean existsByCodigoIgnoreCase(String codigo);

    Optional<Cupom> findByCodigoIgnoreCase(String codigo);

    List<Cupom> findAllByOrderByIdDesc();
}
