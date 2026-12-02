package projectflow.repository;

import java.security.SecureRandom;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import projectflow.model.Projet;
import projectflow.model.Role;

/**
 * Accès aux tables projet et participer.
 *  - le chef d'un projet est projet.id_utilisateur (celui qui l'a créé) ;
 *  - les membres sont dans participer (ils ont rejoint le projet avec son code d'invitation).
 */
@Repository
public class ProjetRepository {

    private static final String SELECT =
            "SELECT p.*, CONCAT(u.prenom, ' ', u.nom) AS nom_chef"
                    + " FROM projet p JOIN utilisateur u ON u.id_utilisateur = p.id_utilisateur";

    /** Caractères du code d'invitation (sans 0/O ni 1/I, pour éviter les confusions à la lecture). */
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom HASARD = new SecureRandom();

    private final JdbcTemplate jdbc;

    public ProjetRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static Projet lire(ResultSet rs, int i) throws SQLException {
        return new Projet(rs.getInt("id_projet"), rs.getString("titre"), rs.getString("description"),
                rs.getObject("date_debut", LocalDate.class), rs.getObject("date_fin", LocalDate.class),
                rs.getInt("id_utilisateur"), rs.getString("nom_chef"), rs.getString("code_invitation"));
    }

    public Optional<Projet> trouver(int idProjet) {
        return jdbc.query(SELECT + " WHERE p.id_projet = ?", ProjetRepository::lire, idProjet).stream().findFirst();
    }

    public Optional<Projet> trouverParCode(String code) {
        return jdbc.query(SELECT + " WHERE p.code_invitation = ?", ProjetRepository::lire, code).stream().findFirst();
    }

    /** Tous les projets d'un utilisateur : ceux dont il est le chef et ceux qu'il a rejoints. */
    public List<Projet> trouverPourUtilisateur(int idUtilisateur) {
        return jdbc.query(SELECT + " WHERE p.id_utilisateur = ?"
                        + " OR p.id_projet IN (SELECT id_projet FROM participer WHERE id_utilisateur = ?)"
                        + " ORDER BY p.date_debut, p.id_projet",
                ProjetRepository::lire, idUtilisateur, idUtilisateur);
    }

    /** Rôle de l'utilisateur dans ce projet : CHEF_PROJET, MEMBRE, ou vide s'il n'en fait pas partie. */
    public Optional<Role> roleDans(int idProjet, int idUtilisateur) {
        Optional<Projet> p = trouver(idProjet);
        if (p.isEmpty()) return Optional.empty();
        if (p.get().idChef() == idUtilisateur) return Optional.of(Role.CHEF_PROJET);
        return estMembre(idProjet, idUtilisateur) ? Optional.of(Role.MEMBRE) : Optional.empty();
    }

    public boolean estMembre(int idProjet, int idUtilisateur) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM participer WHERE id_projet = ? AND id_utilisateur = ?",
                Integer.class, idProjet, idUtilisateur);
        return n != null && n > 0;
    }

    public void ajouterMembre(int idProjet, int idUtilisateur) {
        jdbc.update("INSERT INTO participer (id_projet, id_utilisateur, date_adhesion) VALUES (?, ?, CURDATE())",
                idProjet, idUtilisateur);
    }

    public int nombreMembres(int idProjet) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM participer WHERE id_projet = ?", Integer.class, idProjet);
        return n == null ? 0 : n;
    }

    /** Crée le projet avec un code d'invitation unique ; celui qui le crée en devient le chef. */
    public int creer(Projet p, int idChef) {
        String code = nouveauCode();
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO projet (titre, description, date_debut, date_fin, id_utilisateur, code_invitation)"
                            + " VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, p.titre());
            ps.setString(2, p.description());
            ps.setDate(3, Date.valueOf(p.dateDebut()));
            ps.setDate(4, Date.valueOf(p.dateFin()));
            ps.setInt(5, idChef);
            ps.setString(6, code);
            return ps;
        }, cle);
        return cle.getKey().intValue();
    }

    /** Code du type PF-7K3Q9M, tiré au hasard jusqu'à en trouver un libre. */
    private String nouveauCode() {
        while (true) {
            StringBuilder sb = new StringBuilder("PF-");
            for (int i = 0; i < 6; i++) sb.append(ALPHABET.charAt(HASARD.nextInt(ALPHABET.length())));
            String code = sb.toString();
            if (trouverParCode(code).isEmpty()) return code;
        }
    }

    public void modifier(int idProjet, Projet p) {
        jdbc.update("UPDATE projet SET titre = ?, description = ?, date_debut = ?, date_fin = ? WHERE id_projet = ?",
                p.titre(), p.description(), p.dateDebut(), p.dateFin(), idProjet);
    }

    public void supprimer(int idProjet) {
        jdbc.update("DELETE FROM projet WHERE id_projet = ?", idProjet);
    }
}
