package projectflow.model;

import java.time.LocalDate;

/** Ligne de la table projet (+ nom du chef pour l'affichage). idChef = projet.id_utilisateur. */
public record Projet(int idProjet, String titre, String description,
                     LocalDate dateDebut, LocalDate dateFin,
                     int idChef, String nomChef, String codeInvitation) {
}
