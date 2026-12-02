package projectflow.repository;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Au démarrage : met à niveau une base créée avec l'ancien script (rôle fixe dans utilisateur)
 * vers le modèle « un rôle par projet », sans perdre de données.
 *  - ajoute projet.code_invitation et donne un code à chaque projet existant ;
 *  - crée la table participer et y inscrit les membres déjà affectés à une tâche du projet.
 * Sur une base à jour (script actuel), rien n'est modifié.
 */
@Component
public class MiseAJourBase implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(MiseAJourBase.class);
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final JdbcTemplate jdbc;

    public MiseAJourBase(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!colonneExiste("projet", "code_invitation")) {
            LOG.info("Mise à jour de la base : ajout des codes d'invitation aux projets");
            jdbc.execute("ALTER TABLE projet ADD COLUMN code_invitation VARCHAR(12) NULL");
            SecureRandom hasard = new SecureRandom();
            Set<String> pris = new HashSet<>();
            for (Integer id : jdbc.queryForList("SELECT id_projet FROM projet", Integer.class)) {
                String code;
                do {
                    StringBuilder sb = new StringBuilder("PF-");
                    for (int i = 0; i < 6; i++) sb.append(ALPHABET.charAt(hasard.nextInt(ALPHABET.length())));
                    code = sb.toString();
                } while (!pris.add(code));
                jdbc.update("UPDATE projet SET code_invitation = ? WHERE id_projet = ?", code, id);
            }
            jdbc.execute("ALTER TABLE projet MODIFY code_invitation VARCHAR(12) NOT NULL");
            jdbc.execute("ALTER TABLE projet ADD UNIQUE KEY uq_projet_code (code_invitation)");
        }
        if (!tableExiste("participer")) {
            LOG.info("Mise à jour de la base : création de la table participer");
            jdbc.execute("CREATE TABLE participer ("
                    + " id_projet INT(11) NOT NULL, id_utilisateur INT(11) NOT NULL, date_adhesion DATE NOT NULL,"
                    + " PRIMARY KEY (id_projet, id_utilisateur),"
                    + " KEY fk_participer_utilisateur (id_utilisateur),"
                    + " CONSTRAINT fk_participer_projet FOREIGN KEY (id_projet) REFERENCES projet (id_projet) ON DELETE CASCADE ON UPDATE CASCADE,"
                    + " CONSTRAINT fk_participer_utilisateur FOREIGN KEY (id_utilisateur) REFERENCES utilisateur (id_utilisateur) ON DELETE CASCADE ON UPDATE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
            // les membres déjà affectés à une tâche (ou ayant déposé un livrable) font partie du projet
            jdbc.update("INSERT IGNORE INTO participer (id_projet, id_utilisateur, date_adhesion)"
                    + " SELECT DISTINCT j.id_projet, a.id_utilisateur, CURDATE() FROM affecter a"
                    + " JOIN tache t ON t.id_tache = a.id_tache JOIN jalon j ON j.id_jalon = t.id_jalon"
                    + " JOIN projet p ON p.id_projet = j.id_projet WHERE a.id_utilisateur <> p.id_utilisateur");
            jdbc.update("INSERT IGNORE INTO participer (id_projet, id_utilisateur, date_adhesion)"
                    + " SELECT DISTINCT j.id_projet, l.id_utilisateur, CURDATE() FROM livrable l"
                    + " JOIN jalon j ON j.id_jalon = l.id_jalon JOIN projet p ON p.id_projet = j.id_projet"
                    + " WHERE l.id_utilisateur <> p.id_utilisateur");
        }
    }

    private boolean colonneExiste(String table, String colonne) {
        List<Integer> n = jdbc.queryForList("SELECT COUNT(*) FROM information_schema.columns"
                + " WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?", Integer.class, table, colonne);
        return !n.isEmpty() && n.get(0) > 0;
    }

    private boolean tableExiste(String table) {
        List<Integer> n = jdbc.queryForList("SELECT COUNT(*) FROM information_schema.tables"
                + " WHERE table_schema = DATABASE() AND table_name = ?", Integer.class, table);
        return !n.isEmpty() && n.get(0) > 0;
    }
}
