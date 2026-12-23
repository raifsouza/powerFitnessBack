package br.com.powerfitness.api.admin.users;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaLogRepository extends JpaRepository<AuditoriaLog, Long> {
    List<AuditoriaLog> findTop100ByOrderByDataHoraDesc();
}