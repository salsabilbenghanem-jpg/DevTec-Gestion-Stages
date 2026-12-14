package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.ModeleTache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModeleTacheRepository extends JpaRepository<ModeleTache, Integer> {
    List<ModeleTache> findAllByOrderByLibelleAsc();
    boolean existsByLibelleIgnoreCase(String libelle);
}
