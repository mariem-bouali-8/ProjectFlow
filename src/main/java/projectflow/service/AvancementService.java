
package projectflow.service;

import org.springframework.stereotype.Service;

@Service
public class AvancementService {

    /**
     * Calcule le pourcentage d'avancement d'un projet.
     *
     * @param poidsTotal poids total de toutes les tâches
     * @param poidsTermine poids des tâches terminées
     * @return pourcentage d'avancement
     */
    public double calculerAvancement(
            double poidsTotal,
            double poidsTermine) {

        // Vérifier que les poids sont positifs ou nuls
        if (poidsTotal < 0 || poidsTermine < 0) {
            throw new IllegalArgumentException(
                "Les poids ne peuvent pas être négatifs."
            );
        }

        // Vérifier que le poids total n'est pas nul
        if (poidsTotal == 0) {
            throw new IllegalArgumentException(
                "Le projet ne contient aucune tâche pondérée."
            );
        }

        // Vérifier que le poids terminé ne dépasse pas le total
        if (poidsTermine > poidsTotal) {
            throw new IllegalArgumentException(
                "Le poids des tâches terminées ne peut pas dépasser le poids total."
            );
        }

        // Calculer le pourcentage
        return (poidsTermine / poidsTotal) * 100;
    }
}
