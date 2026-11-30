package projectflow.model;

import java.time.LocalDate;

/**
 * Ligne de la table livrable (+ nom de la personne qui a déposé).
 * statut : EN_ATTENTE / VALIDE / REJETE.
 */
public record Livrable(int idLivrable, String nom, String cheminFichier, LocalDate dateDepot,
                       String statut, String motifRejet, int idJalon,
                       int idUtilisateur, String nomDeposant) {
}
