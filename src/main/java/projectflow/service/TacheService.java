
package projectflow.service;

import java.time.LocalDate;

import org.springframework.stereotype.Service;

@Service
public class TacheService {

    /**
     * Vérifie les dates d'une tâche.
     * La tâche doit respecter :
     * date tâche <= date jalon <= date fin projet.
     */
    public void verifierEcheances(
            LocalDate dateTache,
            LocalDate dateJalon,
            LocalDate dateFinProjet) {

        // Vérifier les dates obligatoires
        if (dateTache == null ||
            dateJalon == null ||
            dateFinProjet == null) {

            throw new IllegalArgumentException(
                "Toutes les dates doivent être saisies."
            );
        }

        // Vérifier la date de la tâche
        if (dateTache.isAfter(dateJalon)) {

            throw new IllegalArgumentException(
                "La date de la tâche ne peut pas dépasser "
                + "la date d'échéance du jalon."
            );
        }

        // Vérifier la date du jalon
        if (dateJalon.isAfter(dateFinProjet)) {

            throw new IllegalArgumentException(
                "La date du jalon ne peut pas dépasser "
                + "la date de fin du projet."
            );
        }
    }
}
