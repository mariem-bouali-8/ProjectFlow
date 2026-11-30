package projectflow.model;

import java.time.LocalDate;

/** Ligne de la table jalon. */
public record Jalon(int idJalon, String titre, String description, LocalDate dateEcheance, int idProjet) {
}
