
package projectflow.service;

import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class TacheService {

    /**
     * Vérifie les échéances d'une tâche.
     * Date tâche <= date jalon <= date fin projet.
     */
    public void verifierEcheances(
            LocalDate dateTache,
            LocalDate dateJalon,
            LocalDate dateFinProjet) {

        // Vérifier que toutes les dates sont renseignées
        if (dateTache == null ||
            dateJalon == null ||
            dateFinProjet == null) {

            throw new IllegalArgumentException(
                "Toutes les dates doivent être saisies."
            );
        }

        // Vérifier que la tâche ne dépasse pas le jalon
        if (dateTache.isAfter(dateJalon)) {
            throw new IllegalArgumentException(
                "La date de la tâche ne peut pas dépasser "
                + "la date d'échéance du jalon."
            );
        }

        // Vérifier que le jalon ne dépasse pas le projet
        if (dateJalon.isAfter(dateFinProjet)) {
            throw new IllegalArgumentException(
                "La date du jalon ne peut pas dépasser "
                + "la date de fin du projet."
            );
        }
    }

    /**
     * Détecte si une tâche est en retard.
     */
    public boolean estEnRetard(
            LocalDate dateEcheance,
            String statut) {

        if (dateEcheance == null || statut == null) {
            throw new IllegalArgumentException(
                "La date d'échéance et le statut sont obligatoires."
            );
        }

        return dateEcheance.isBefore(LocalDate.now())
                && !statut.equals("TERMINEE");
    }
}
