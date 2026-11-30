# ProjectFlow

Application web de **suivi de projets étudiants, livrables et échéances**.
Mini-projet de Génie Logiciel — ISITCom Sousse (2LM).

- **Langage :** Java 21 — Spring Boot 4
- **Base de données :** MySQL (base `suivi_projets`)
- **Interface :** HTML / CSS / JavaScript (pages dans `src/main/resources/static`)

## Fonctionnalités

- Connexion et **inscription** (nouveau compte = profil Membre)
- **Deux profils :** Chef de projet (gère tout, valide les livrables) et Membre (suit ses tâches, dépose des livrables)
- **Tableau de bord :** chiffres clés, avancement des jalons, tâches à surveiller
- **Tâches :** recherche, filtres combinés (statut, priorité, jalon, membre, en retard), tri, affectation des membres
- **Livrables :** dépôt de fichier, téléchargement, validation / rejet
- **Projets & jalons :** création, modification, suppression, avancement
- Thème clair / sombre

### Règles métier

| Règle | Description |
|---|---|
| **R1** | Échéance d'une tâche ≤ échéance de son jalon ≤ date de fin du projet |
| **R2** | Avancement = poids des tâches terminées / poids total × 100 ; tâche *en retard* si non terminée et échéance dépassée |
| **R3** | Un livrable n'est validé que si toutes les tâches de son jalon sont terminées ; un rejet exige un motif |

## Lancer le projet

1. **Base de données :** dans MySQL Workbench, ouvrir `database/suivi_projets.sql` et l'exécuter (éclair).
2. **Mot de passe MySQL :** créer à côté de `pom.xml` un fichier `db-local.properties` contenant :
   ```
   spring.datasource.password=votre_mot_de_passe_mysql
   ```
   Ce fichier n'est pas envoyé sur GitHub (voir `.gitignore`).
3. **Lancer :** dans NetBeans, clic droit sur `ProjectflowApplication.java` → *Run File*
   (ou en ligne de commande : `mvnw spring-boot:run`).
4. **Ouvrir :** <http://localhost:8080>

### Comptes de test

| Profil | E-mail | Mot de passe |
|---|---|---|
| Chef de projet | `chef@isitcom.tn` | `chef123` |
| Membre | `sara@isitcom.tn` | `sara123` |
| Membre | `youssef@isitcom.tn` | `youssef123` |

## Architecture

```
src/main/java/projectflow/
 ├── model/        objets métier (Utilisateur, Projet, Jalon, Tache, Livrable, Role)
 ├── repository/   accès à MySQL (requêtes SQL avec JdbcTemplate)
 ├── service/      règles métier R1, R2, R3 et droits par profil
 ├── controller/   API REST (/api/auth, /api/taches, /api/jalons, /api/projets, /api/livrables)
 └── web/          contrôle d'accès, gestion des erreurs, calcul de l'avancement
src/main/resources/static/
 ├── index.html    connexion / inscription
 ├── app.html      espace connecté (tableau de bord, tâches, livrables, projets)
 ├── css/          styles
 └── js/           logique des pages
database/
 └── suivi_projets.sql   tables + données de test
```

## Équipe

| Membre | Rôle |
|---|---|
| Tasnim Abdeslem | Base de données (modèle relationnel, script SQL) |
| Mariem Bouali | Logique métier (services, règles R1/R2/R3, profils) |
| Nour Kbeili | Interface (pages web, recherche, filtres) et API |
