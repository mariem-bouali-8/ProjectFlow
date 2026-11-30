
package projectflow.service;

import org.springframework.stereotype.Service;

@Service
public class LivrableService {

    /**
     * Vérifie si un livrable peut être validé.
     *
     * @param totalTaches nombre total de tâches du jalon
     * @param tachesTerminees nombre de tâches terminées
     */
    public void verifierValidationLivrable(
            int totalTaches,
            int tachesTerminees) {

        // Vérifier les valeurs
        if (totalTaches < 0 || tachesTerminees < 0) {
            throw new IllegalArgumentException(
                "Le nombre de tâches ne peut pas être négatif."
            );
        }

        if (tachesTerminees > totalTaches) {
            throw new IllegalArgumentException(
                "Le nombre de tâches terminées ne peut pas dépasser le total."
            );
        }

        if (totalTaches == 0) {
            throw new IllegalArgumentException(
                "Impossible de valider un livrable sans tâches associées."
            );
        }

        // Vérifier que toutes les tâches sont terminées
        if (tachesTerminees < totalTaches) {
            throw new IllegalArgumentException(
                "Le livrable ne peut pas être validé : "
                + "toutes les tâches du jalon doivent être terminées."
            );
        }
    }

    /**
     * Vérifie qu'un motif est fourni en cas de rejet.
     */
    public void verifierMotifRejet(String motif) {

        if (motif == null || motif.trim().isEmpty()) {
            throw new IllegalArgumentException(
                "Un motif de rejet est obligatoire."
            );
        }
    }
}
