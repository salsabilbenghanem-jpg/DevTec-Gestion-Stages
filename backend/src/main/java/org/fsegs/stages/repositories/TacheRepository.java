package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.Tache;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TacheRepository extends JpaRepository<Tache, Integer> {
    List<Tache> findByProjetStage_IdProjetOrderByIdTache(Integer idProjet);
    void deleteByProjetStage_IdProjet(Integer idProjet);

    /** Libellés distincts des tâches déjà créées dans les projets (réutilisables). */
    @Query("select distinct t.libelle from Tache t")
    List<String> libellesDistincts();
}
