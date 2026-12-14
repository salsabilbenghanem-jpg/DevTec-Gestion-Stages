package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.AvancementTache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AvancementTacheRepository extends JpaRepository<AvancementTache, Integer> {
    List<AvancementTache> findByConvention_NumeroOrderByTache_IdTache(String numero);
    void deleteByTache_IdTache(Integer idTache);
    void deleteByConvention_Numero(String numero);
}
