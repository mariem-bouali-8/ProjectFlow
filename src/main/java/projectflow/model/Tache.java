package projectflow.model;

import java.time.LocalDate;

/**
 * Ligne de la table tache.
 * priorite : HAUTE / MOYENNE / BASSE ; statut : A_FAIRE / EN_COURS / TERMINEE.
 */
public record Tache(int idTache, String titre, String description, int poids,
                    String priorite, String statut, LocalDate dateEcheance, int idJalon) {
}
