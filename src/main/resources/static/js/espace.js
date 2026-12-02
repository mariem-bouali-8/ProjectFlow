/* =====================================================================
   ProjectFlow — espace connecté (Étudiant 3 : IHM, recherche, filtres)
   Pages : #accueil (tableau de bord), #taches, #livrables, #projets
   Le rôle dépend du projet ouvert : chef du projet qu'on a créé, membre de celui qu'on a rejoint.
   Toutes les données viennent de l'API Spring Boot (/api/...) reliée à MySQL.
   ===================================================================== */
(function () {
    "use strict";

    // =================================================================
    //  1. Petits utilitaires
    // =================================================================

    var $ = function (sel, el) { return (el || document).querySelector(sel); };
    var $$ = function (sel, el) { return Array.prototype.slice.call((el || document).querySelectorAll(sel)); };

    /** Échappe le texte avant de l'insérer dans le HTML (évite l'injection de code). */
    function esc(v) {
        return String(v == null ? "" : v).replace(/[&<>"']/g, function (c) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
        });
    }

    // Libellé affiché + couleur du badge pour chaque valeur stockée en base
    var STATUT_T = { A_FAIRE: ["À faire", "info"], EN_COURS: ["En cours", "warn"], TERMINEE: ["Terminée", "ok"] };
    var PRIO = { HAUTE: ["Haute", "bad"], MOYENNE: ["Moyenne", "warn"], BASSE: ["Basse", "neutre"] };
    var STATUT_L = { EN_ATTENTE: ["En attente", "warn"], VALIDE: ["Validé", "ok"], REJETE: ["Rejeté", "bad"] };
    var ORDRE_PRIO = { HAUTE: 0, MOYENNE: 1, BASSE: 2 };

    var ICONES = {
        crayon: '<svg viewBox="0 0 24 24"><path d="M4 20h4L19 9l-4-4L4 16z"/><path d="M13.5 6.5l4 4"/></svg>',
        membres: '<svg viewBox="0 0 24 24"><circle cx="9" cy="8" r="3"/><path d="M3 20a6 6 0 0 1 12 0M16 5a3 3 0 0 1 0 6M21 20a6 6 0 0 0-4-5.6"/></svg>',
        poubelle: '<svg viewBox="0 0 24 24"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/></svg>',
        liste: '<svg viewBox="0 0 24 24"><path d="M9 6h11M9 12h11M9 18h11"/><path d="M3.5 6l1.5 1.5L7.5 5M3.5 12l1.5 1.5 2.5-2.5M3.5 18l1.5 1.5 2.5-2.5"/></svg>',
        dossierPlus: '<svg viewBox="0 0 24 24"><path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><path d="M12 10v6M9 13h6"/></svg>',
        personnePlus: '<svg viewBox="0 0 24 24"><circle cx="9" cy="8" r="3"/><path d="M3 20a6 6 0 0 1 12 0"/><path d="M17 8v6M14 11h6"/></svg>'
    };

    /** Petit bouton carré avec une icône (le texte apparaît au survol et pour les lecteurs d'écran). */
    function boutonIcone(action, id, texte, icone, classe) {
        return '<button class="btn-ico' + classe + '" data-action="' + action + '" data-id="' + id + '" title="' + esc(texte)
            + '" aria-label="' + esc(texte) + '">' + icone + "</button>";
    }

    function badge(texte, ton) { return '<span class="badge ' + ton + '">' + esc(texte) + "</span>"; }
    function dateFr(iso) { return iso ? iso.split("-").reverse().join("/") : ""; }
    function isoDans(jours) {
        var d = new Date();
        d.setDate(d.getDate() + jours);
        return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
    }
    function initiales(u) { return ((u.prenom || "").charAt(0) + (u.nom || "").charAt(0)).toUpperCase(); }
    function nomComplet(u) { return u.prenom + " " + u.nom; }
    function options(liste, valeurActuelle) {
        return liste.map(function (o) {
            return '<option value="' + esc(o[0]) + '"' + (String(o[0]) === String(valeurActuelle) ? " selected" : "") + ">" + esc(o[1]) + "</option>";
        }).join("");
    }

    /** Appel à l'API. Renvoie le JSON, ou lance une erreur avec le message du serveur (règle métier...). */
    function api(methode, url, corps, estFormulaire) {
        var opt = { method: methode, headers: {}, credentials: "same-origin" };
        if (corps !== undefined) {
            if (estFormulaire) {
                opt.body = corps;
            } else {
                opt.headers["Content-Type"] = "application/json";
                opt.body = JSON.stringify(corps);
            }
        }
        return fetch(url, opt).then(function (r) {
            if (r.status === 401 && url !== "/api/auth/connexion") {
                window.location.href = "index.html#connexion";
                throw new Error("Veuillez vous connecter.");
            }
            return r.text().then(function (txt) {
                var data = null;
                try { data = txt ? JSON.parse(txt) : null; } catch (e) { data = null; }
                if (!r.ok) throw new Error((data && data.message) || ("Erreur " + r.status));
                return data;
            });
        });
    }

    function toast(message, erreur) {
        var t = document.createElement("div");
        t.className = "toast" + (erreur ? " erreur" : "");
        t.textContent = message;
        $("#toasts").appendChild(t);
        setTimeout(function () { t.remove(); }, erreur ? 6000 : 3500);
    }

    // =================================================================
    //  2. État de la page (données chargées depuis l'API)
    // =================================================================

    var etat = {
        moi: null,
        taches: [], jalons: [], projets: [], livrables: [], membres: [],
        projet: null, // projet ouvert
        tri: {}
    };

    function estChef() { return etat.moi && etat.moi.role === "CHEF_PROJET"; }

    /** Qui suis-je dans le projet ouvert ? (le rôle change quand on change de projet) */
    function chargerMoi() {
        return api("GET", "/api/auth/moi").then(function (moi) {
            etat.moi = moi;
            document.body.classList.toggle("est-chef", estChef());
            document.body.classList.toggle("est-membre", moi.role === "MEMBRE");
            $("#moi-avatar").textContent = initiales(moi);
            $("#moi-nom").textContent = nomComplet(moi);
            $("#moi-role").textContent = estChef() ? "Chef de projet" : moi.role === "MEMBRE" ? "Membre" : "Aucun projet ouvert";
        });
    }

    function chargerTout() {
        return Promise.all([chargerMoi(), api("GET", "/api/projets")]).then(function (r) {
            etat.projets = r[1];
            etat.projet = etat.projets.filter(function (p) { return p.ouvert; })[0] || null;
            rendreSelecteur();
            document.body.classList.toggle("sans-projet", !etat.projet);
            if (!etat.projet) {
                etat.taches = []; etat.jalons = []; etat.livrables = []; etat.membres = [];
                afficherVue();
                return;
            }
            return Promise.all([
                api("GET", "/api/taches"), api("GET", "/api/jalons"),
                api("GET", "/api/livrables"), api("GET", "/api/utilisateurs/membres")
            ]).then(function (d) {
                etat.taches = d[0]; etat.jalons = d[1]; etat.livrables = d[2]; etat.membres = d[3];
                remplirFiltres();
                afficherVue();
            });
        }).catch(function (e) { toast(e.message, true); });
    }

    // =================================================================
    //  2 bis. Projets : sélecteur, création (chef) et adhésion par code (membre)
    // =================================================================

    var ROLE = { CHEF_PROJET: "Chef de projet", MEMBRE: "Membre" };

    function rendreSelecteur() {
        var p = etat.projet;
        $("#pa-titre").textContent = p ? p.titre : "Aucun projet";
        $("#pa-role").textContent = p ? ROLE[p.role] : "Créez ou rejoignez un projet";
        $("#menu-projets").innerHTML = etat.projets.map(function (x) {
            return '<button type="button" data-ouvrir="' + x.idProjet + '"' + (x.ouvert ? ' class="actif"' : "") + ">"
                + '<span class="titre">' + esc(x.titre) + "</span>"
                + badge(x.role === "CHEF_PROJET" ? "Chef" : "Membre", x.role === "CHEF_PROJET" ? "ok" : "info") + "</button>";
        }).join("") + (etat.projets.length ? '<div class="sep"></div>' : "")
            + '<button type="button" class="ajouter" data-ouvrir="nouveau">+ Créer ou rejoindre un projet</button>';
    }

    function basculerMenuProjets(ouvrir) {
        var m = $("#menu-projets");
        m.hidden = ouvrir === undefined ? !m.hidden : !ouvrir;
        $("#btn-projet").setAttribute("aria-expanded", String(!m.hidden));
    }

    function ouvrirProjet(id) {
        basculerMenuProjets(false);
        api("PUT", "/api/projets/" + id + "/ouvrir").then(function () {
            etat.tri = {};
            reinitFiltres();
            return chargerTout();
        }).then(function () {
            toast("Projet « " + etat.projet.titre + " » ouvert : vous êtes " + ROLE[etat.projet.role].toLowerCase() + ".");
        }).catch(function (e) { toast(e.message, true); });
    }

    /** Le bouton « + » : deux choix, chef de projet (créer) ou membre (rejoindre avec un code). */
    function choisirRole() {
        basculerMenuProjets(false);
        ouvrirModal("Créer ou rejoindre un projet",
            '<p class="doux" style="margin-bottom:.8rem">Dans ce projet, vous serez :</p><div class="choix-role">'
            + '<button class="carte choix" type="button" data-choix="creer"><span class="choix-ico chef">' + ICONES.dossierPlus + "</span>"
            + '<strong>Chef de projet</strong><span class="doux petit">Je crée le projet et j’invite mon équipe avec un code.</span></button>'
            + '<button class="carte choix" type="button" data-choix="rejoindre"><span class="choix-ico membre">' + ICONES.personnePlus + "</span>"
            + '<strong>Membre</strong><span class="doux petit">J’ai reçu un code de mon chef de projet.</span></button></div>',
            null);
        $("#modal-ok").hidden = true;
    }

    function creerProjet() {
        ouvrirModal("Nouveau projet · vous serez chef de projet", formulaireProjet(), function (fd) {
            return api("POST", "/api/projets", lireProjet(fd)).then(function (rep) {
                reinitFiltres();
                return chargerTout().then(function () { montrerCode(rep.codeInvitation); return "garder"; });
            });
        }, "Créer le projet");
    }

    function montrerCode(code) {
        ouvrirModal("Projet créé !",
            '<div class="code-grand"><span class="doux">Code d’invitation</span><b id="code-cree">' + esc(code) + "</b>"
            + '<button class="btn-mini" type="button" data-copier="' + esc(code) + '">Copier le code</button></div>'
            + '<p class="doux">Envoyez ce code aux membres de votre équipe. Ils choisissent « Membre » puis saisissent le code pour rejoindre le projet. Vous le retrouvez à tout moment dans « Projet & Jalons ».</p>',
            function () { return Promise.resolve(); }, "Terminé");
        $("#modal-annuler").hidden = true;
    }

    function rejoindreProjet() {
        ouvrirModal("Rejoindre un projet · vous serez membre",
            champ("Code d'invitation", '<input name="code" class="code" placeholder="PF-XXXXXX" autocomplete="off">',
                "Le code vous a été envoyé par le chef de projet."),
            function (fd) {
                return api("POST", "/api/projets/rejoindre", { code: fd.get("code") }).then(function (rep) {
                    toast(rep.message);
                    reinitFiltres();
                    return chargerTout();
                });
            }, "Rejoindre");
    }

    function copier(texte) {
        var fini = function () { toast("Code " + texte + " copié."); };
        if (navigator.clipboard) navigator.clipboard.writeText(texte).then(fini, fini); else fini();
    }

    /** Après une action (ajout, suppression...) : message + rechargement des données. */
    function apres(promesse) {
        return promesse.then(function (rep) {
            if (rep && rep.message) toast(rep.message);
            return chargerTout();
        });
    }

    // =================================================================
    //  3. Navigation entre les pages (#accueil, #taches, ...)
    // =================================================================

    var VUES = { accueil: "Tableau de bord", taches: "Tâches", livrables: "Livrables", projets: "Projet & Jalons" };

    function vueCourante() {
        var v = window.location.hash.replace("#", "");
        return VUES[v] ? v : "accueil";
    }

    function afficherVue() {
        var v = vueCourante();
        $("#vue-bienvenue").hidden = !!etat.projet;
        if (!etat.projet) {
            Object.keys(VUES).forEach(function (k) { $("#vue-" + k).hidden = true; });
            $("#titre-vue").textContent = "Bienvenue";
            $("#bienvenue-titre").textContent = "Bienvenue, " + (etat.moi ? etat.moi.prenom : "");
            document.title = "ProjectFlow | Bienvenue";
            return;
        }
        Object.keys(VUES).forEach(function (k) { $("#vue-" + k).hidden = (k !== v); });
        $$(".nav a").forEach(function (a) { a.classList.toggle("actif", a.dataset.vue === v); });
        $("#titre-vue").textContent = VUES[v];
        document.title = "ProjectFlow | " + VUES[v];
        $("#sidebar").classList.remove("ouvert");
        if (v === "accueil") rendreAccueil();
        if (v === "taches") rendreTaches();
        if (v === "livrables") rendreLivrables();
        if (v === "projets") rendreProjets();
    }

    // =================================================================
    //  4. Tableau générique triable (clic sur l'en-tête = tri)
    // =================================================================

    function comparer(x, y) {
        if (typeof x === "string" && typeof y === "string") return x.localeCompare(y, "fr");
        return x < y ? -1 : x > y ? 1 : 0;
    }

    /**
     * colonnes : [{cle, titre, rendu(ligne), tri(ligne)?, classe?}]
     * opts : {vide, attributs(ligne), retracer()}
     */
    function tableau(idConteneur, colonnes, lignes, opts) {
        var tri = etat.tri[idConteneur];
        var rangs = lignes.slice();
        if (tri) {
            var col = colonnes.filter(function (c) { return c.cle === tri.cle; })[0];
            if (col && col.tri) rangs.sort(function (a, b) { return comparer(col.tri(a), col.tri(b)) * tri.sens; });
        }
        var entete = colonnes.map(function (c) {
            if (!c.tri) return "<th>" + esc(c.titre) + "</th>";
            var actif = tri && tri.cle === c.cle;
            return '<th class="triable' + (actif ? " trie" : "") + '" data-cle="' + c.cle + '">' + esc(c.titre)
                + '<span class="fleche">' + (actif ? (tri.sens > 0 ? "▲" : "▼") : "↕") + "</span></th>";
        }).join("");
        var corps = rangs.length
            ? rangs.map(function (l) {
                return "<tr " + (opts.attributs ? opts.attributs(l) : "") + ">" + colonnes.map(function (c) {
                    return '<td class="' + (c.classe || "") + '">' + c.rendu(l) + "</td>";
                }).join("") + "</tr>";
            }).join("")
            : '<tr><td colspan="' + colonnes.length + '" class="vide">' + esc(opts.vide || "Aucun élément.") + "</td></tr>";

        var el = document.getElementById(idConteneur);
        el.innerHTML = "<table><thead><tr>" + entete + "</tr></thead><tbody>" + corps + "</tbody></table>";
        $$("th.triable", el).forEach(function (th) {
            th.addEventListener("click", function () {
                var t = etat.tri[idConteneur];
                etat.tri[idConteneur] = (t && t.cle === th.dataset.cle) ? { cle: th.dataset.cle, sens: -t.sens } : { cle: th.dataset.cle, sens: 1 };
                opts.retracer();
            });
        });
    }

    // =================================================================
    //  5. Fenêtre de formulaire (modal)
    // =================================================================

    var actionModal = null;

    function ouvrirModal(titre, corpsHtml, quandValide, libelleOk) {
        $("#modal-titre").textContent = titre;
        $("#modal-corps").innerHTML = corpsHtml;
        $("#modal-erreur").textContent = "";
        $("#modal-ok").textContent = libelleOk || "Enregistrer";
        actionModal = quandValide;
        $("#modal-ok").hidden = false;
        $("#modal-annuler").hidden = false;
        if (!$("#modal").open) $("#modal").showModal();
        var premier = $("#modal-corps input, #modal-corps textarea, #modal-corps select");
        if (premier) premier.focus();
    }

    function champ(label, html, aide) {
        return '<div class="champ"><label>' + esc(label) + "</label>" + html + (aide ? '<span class="aide">' + esc(aide) + "</span>" : "") + "</div>";
    }

    // =================================================================
    //  6. Tableau de bord
    // =================================================================

    function rendreAccueil() {
        var t = etat.taches;
        var terminees = t.filter(function (x) { return x.statut === "TERMINEE"; }).length;
        var enRetard = t.filter(function (x) { return x.enRetard; }).length;
        var attente = etat.livrables.filter(function (l) {
            return l.statut === "EN_ATTENTE" && (estChef() || l.idUtilisateur === etat.moi.idUtilisateur);
        }).length;
        var pct = t.length ? Math.round(terminees * 100 / t.length) : 0;

        $("#salut-titre").textContent = "Bonjour, " + etat.moi.prenom;
        $("#salut-resume").textContent = enRetard
            ? enRetard + " tâche(s) en retard demandent votre attention."
            : "Tout est à jour : aucune tâche en retard.";

        var kpis = [
            [estChef() ? "Tâches des projets" : "Mes tâches", t.length, pct + " % terminées", "var(--accent)", "var(--accent-doux)", "taches"],
            ["Terminées", terminees, (t.length - terminees) + " restante(s)", "var(--ok)", "var(--ok-doux)", "taches"],
            ["En retard", enRetard, enRetard ? "Échéance dépassée" : "Rien à signaler", "var(--bad)", "var(--bad-doux)", "taches"],
            ["Livrables en attente", attente, estChef() ? "À valider ou rejeter" : "En cours de vérification", "var(--warn)", "var(--warn-doux)", "livrables"]
        ];
        $("#kpis").innerHTML = kpis.map(function (k) {
            return '<button class="carte kpi" type="button" data-aller="' + k[5] + '">'
                + '<span class="kpi-pastille" style="color:' + k[3] + ";background:" + k[4] + '"></span>'
                + '<span class="kpi-titre">' + esc(k[0]) + '</span><span class="kpi-valeur">' + k[1] + "</span>"
                + '<span class="kpi-detail">' + esc(k[2]) + "</span></button>";
        }).join("");

        var auj = isoDans(0);
        $("#liste-jalons").innerHTML = etat.jalons.length ? etat.jalons.map(function (j) {
            var depasse = j.dateEcheance < auj && j.avancement < 100;
            var ton = j.avancement >= 100 ? "ok" : depasse ? "bad" : "";
            return '<div class="ligne-jalon ' + ton + '"><div class="haut"><span>' + esc(j.titre) + '</span><span class="pct">' + j.avancement + " %</span></div>"
                + '<span class="piste"><span class="rempli" style="width:' + j.avancement + '%"></span></span>'
                + '<span class="doux petit">Échéance ' + dateFr(j.dateEcheance) + " · " + j.nbTerminees + "/" + j.nbTaches + " tâches terminées"
                + (depasse ? ' · <b style="color:var(--bad)">échéance dépassée</b>' : "") + "</span></div>";
        }).join("") : '<p class="vide">Aucun jalon pour le moment.</p>';

        var limite = isoDans(7);
        var alertes = t.filter(function (x) { return x.statut !== "TERMINEE" && x.dateEcheance <= limite; })
            .sort(function (a, b) { return comparer(a.dateEcheance, b.dateEcheance); }).slice(0, 6);
        $("#liste-alertes").innerHTML = alertes.length ? alertes.map(function (x) {
            return '<div class="ligne-alerte"><div><strong>' + esc(x.titre) + '</strong><span class="doux petit">'
                + esc(x.jalon) + " · échéance " + dateFr(x.dateEcheance) + "</span></div>"
                + (x.enRetard ? badge("En retard", "bad") : badge("Bientôt", "warn")) + "</div>";
        }).join("") : '<p class="vide">Rien à signaler pour les 7 prochains jours.</p>';
    }

    // =================================================================
    //  7. Tâches : recherche, filtres, tri, actions
    // =================================================================

    function remplirFiltres() {
        var garder = function (sel, liste) { var v = $(sel).value; $(sel).innerHTML = options(liste, v); };
        garder("#f-t-statut", [["", "Tous les statuts"]].concat(Object.keys(STATUT_T).map(function (k) { return [k, STATUT_T[k][0]]; })));
        garder("#f-t-priorite", [["", "Toutes les priorités"]].concat(Object.keys(PRIO).map(function (k) { return [k, PRIO[k][0]]; })));
        var jalons = [["", "Tous les jalons"]].concat(etat.jalons.map(function (j) { return [j.idJalon, j.titre]; }));
        garder("#f-t-jalon", jalons);
        garder("#f-l-jalon", jalons);
        garder("#f-t-membre", [["", "Tous les membres"]].concat(etat.membres.map(function (m) { return [m.idUtilisateur, nomComplet(m)]; })));
        garder("#f-l-statut", [["", "Tous les statuts"]].concat(Object.keys(STATUT_L).map(function (k) { return [k, STATUT_L[k][0]]; })));
        var deposants = {};
        etat.livrables.forEach(function (l) { deposants[l.idUtilisateur] = l.nomDeposant; });
        garder("#f-l-deposant", [["", "Tous les déposants"]].concat(Object.keys(deposants).map(function (k) { return [k, deposants[k]]; })));
    }

    /** RECHERCHE + FILTRES combinés (statut + priorité + jalon + membre + retard). */
    function tachesFiltrees() {
        var texte = $("#f-t-texte").value.trim().toLowerCase();
        var statut = $("#f-t-statut").value, prio = $("#f-t-priorite").value;
        var jalon = $("#f-t-jalon").value, membre = $("#f-t-membre").value;
        var retard = $("#f-t-retard").checked;
        return etat.taches.filter(function (x) {
            return (!texte || x.titre.toLowerCase().indexOf(texte) >= 0 || (x.description || "").toLowerCase().indexOf(texte) >= 0)
                && (!statut || x.statut === statut)
                && (!prio || x.priorite === prio)
                && (!jalon || String(x.idJalon) === jalon)
                && (!membre || x.membres.some(function (m) { return String(m.idUtilisateur) === membre; }))
                && (!retard || x.enRetard);
        });
    }

    function rendreTaches() {
        var lignes = tachesFiltrees();
        var colonnes = [
            { cle: "titre", titre: "Tâche", tri: function (x) { return x.titre; },
              rendu: function (x) { return "<strong>" + esc(x.titre) + '</strong><span class="sous">' + esc(x.description) + "</span>"; } },
            { cle: "jalon", titre: "Jalon", tri: function (x) { return x.jalon; }, rendu: function (x) { return esc(x.jalon); } },
            { cle: "priorite", titre: "Priorité", tri: function (x) { return ORDRE_PRIO[x.priorite]; },
              rendu: function (x) { return badge(PRIO[x.priorite][0], PRIO[x.priorite][1]); } },
            { cle: "statut", titre: "Statut", tri: function (x) { return x.statut; },
              rendu: function (x) {
                  return '<select class="statut-ligne" data-statut="' + x.idTache + '" aria-label="Statut de ' + esc(x.titre) + '">'
                      + options(Object.keys(STATUT_T).map(function (k) { return [k, STATUT_T[k][0]]; }), x.statut) + "</select>";
              } },
            { cle: "echeance", titre: "Échéance", tri: function (x) { return x.dateEcheance; },
              rendu: function (x) { return dateFr(x.dateEcheance) + (x.enRetard ? " " + badge("En retard", "bad") : ""); } },
            { cle: "poids", titre: "Poids", classe: "num", tri: function (x) { return x.poids; }, rendu: function (x) { return x.poids; } },
            { cle: "membres", titre: "Membres", rendu: function (x) {
                  return '<span class="membres">' + x.membres.map(function (m) {
                      return '<span class="avatar mini" title="' + esc(nomComplet(m)) + '">' + esc(initiales(m)) + "</span>";
                  }).join("") + "</span>";
              } }
        ];
        if (estChef()) {
            colonnes.push({ cle: "actions", titre: "", rendu: function (x) {
                return '<span class="actions">'
                    + boutonIcone("modifier-tache", x.idTache, "Modifier", ICONES.crayon, "")
                    + boutonIcone("membres-tache", x.idTache, "Affecter des membres", ICONES.membres, "")
                    + boutonIcone("supprimer-tache", x.idTache, "Supprimer", ICONES.poubelle, " danger") + "</span>";
            } });
        }
        tableau("table-taches", colonnes, lignes, {
            vide: "Aucune tâche ne correspond aux filtres.",
            attributs: function (x) { return x.enRetard ? 'class="en-retard"' : ""; },
            retracer: rendreTaches
        });

        var nbRetard = lignes.filter(function (x) { return x.enRetard; }).length;
        $("#info-taches").textContent = lignes.length + " tâche(s) sur " + etat.taches.length + " · " + nbRetard + " en retard";

        // R2 : avancement du jalon filtré (calculé côté serveur)
        var j = etat.jalons.filter(function (x) { return String(x.idJalon) === $("#f-t-jalon").value; })[0];
        var bloc = $("#avancement-filtre");
        bloc.hidden = !j;
        if (j) {
            bloc.className = "avancement-filtre " + (j.avancement >= 100 ? "ok" : "");
            $(".rempli", bloc).style.width = j.avancement + "%";
            $("b", bloc).textContent = "Avancement du jalon : " + j.avancement + " %";
        }
    }

    function formulaireTache(t) {
        t = t || { titre: "", description: "", poids: 1, priorite: "MOYENNE", statut: "A_FAIRE", dateEcheance: "", idJalon: "" };
        var jalons = etat.jalons.map(function (j) { return [j.idJalon, j.titre + " (échéance " + dateFr(j.dateEcheance) + ")"]; });
        return champ("Titre", '<input name="titre" value="' + esc(t.titre) + '" required>')
            + champ("Description", '<textarea name="description" rows="3">' + esc(t.description) + "</textarea>")
            + '<div class="champs-2">'
            + champ("Poids", '<input name="poids" type="number" min="1" value="' + esc(t.poids) + '">')
            + champ("Priorité", '<select name="priorite">' + options(Object.keys(PRIO).map(function (k) { return [k, PRIO[k][0]]; }), t.priorite) + "</select>")
            + champ("Statut", '<select name="statut">' + options(Object.keys(STATUT_T).map(function (k) { return [k, STATUT_T[k][0]]; }), t.statut) + "</select>")
            + champ("Échéance", '<input name="dateEcheance" type="date" value="' + esc(t.dateEcheance) + '">')
            + "</div>"
            + champ("Jalon", '<select name="idJalon">' + options(jalons, t.idJalon) + "</select>",
                "L'échéance de la tâche ne doit pas dépasser celle du jalon (règle R1).");
    }

    function lireTache(fd) {
        return {
            titre: fd.get("titre"), description: fd.get("description"),
            poids: fd.get("poids") ? Number(fd.get("poids")) : null,
            priorite: fd.get("priorite"), statut: fd.get("statut"),
            dateEcheance: fd.get("dateEcheance") || null,
            idJalon: fd.get("idJalon") ? Number(fd.get("idJalon")) : null
        };
    }

    function trouverTache(id) { return etat.taches.filter(function (x) { return x.idTache === Number(id); })[0]; }

    var actionsTaches = {
        "modifier-tache": function (id) {
            var t = trouverTache(id);
            ouvrirModal("Modifier la tâche", formulaireTache(t), function (fd) {
                return apres(api("PUT", "/api/taches/" + id, lireTache(fd)));
            });
        },
        "membres-tache": function (id) {
            var t = trouverTache(id);
            var ids = t.membres.map(function (m) { return m.idUtilisateur; });
            var cases = etat.membres.map(function (m) {
                return '<label class="case"><input type="checkbox" name="membre" value="' + m.idUtilisateur + '"'
                    + (ids.indexOf(m.idUtilisateur) >= 0 ? " checked" : "") + "> " + esc(nomComplet(m)) + "</label>";
            }).join("");
            ouvrirModal("Membres de « " + t.titre + " »", '<div class="cases-membres">' + (cases || "Aucun membre.") + "</div>", function (fd) {
                return apres(api("PUT", "/api/taches/" + id + "/membres", { membres: fd.getAll("membre").map(Number) }));
            });
        },
        "supprimer-tache": function (id) {
            var t = trouverTache(id);
            if (!window.confirm("Supprimer la tâche « " + t.titre + " » ? Cette action est définitive.")) return;
            apres(api("DELETE", "/api/taches/" + id)).catch(function (e) { toast(e.message, true); });
        }
    };

    // =================================================================
    //  8. Livrables
    // =================================================================

    function rendreLivrables() {
        var texte = $("#f-l-texte").value.trim().toLowerCase();
        var statut = $("#f-l-statut").value, jalon = $("#f-l-jalon").value, dep = $("#f-l-deposant").value;
        var lignes = etat.livrables.filter(function (l) {
            return (!texte || l.nom.toLowerCase().indexOf(texte) >= 0)
                && (!statut || l.statut === statut)
                && (!jalon || String(l.idJalon) === jalon)
                && (!dep || String(l.idUtilisateur) === dep);
        });
        var colonnes = [
            { cle: "nom", titre: "Livrable", tri: function (l) { return l.nom; },
              rendu: function (l) { return "<strong>" + esc(l.nom) + '</strong><span class="sous">' + esc(l.cheminFichier.split("/").pop()) + "</span>"; } },
            { cle: "jalon", titre: "Jalon", tri: function (l) { return l.jalon; }, rendu: function (l) { return esc(l.jalon); } },
            { cle: "deposant", titre: "Déposé par", tri: function (l) { return l.nomDeposant; }, rendu: function (l) { return esc(l.nomDeposant); } },
            { cle: "date", titre: "Dépôt", tri: function (l) { return l.dateDepot; }, rendu: function (l) { return dateFr(l.dateDepot); } },
            { cle: "statut", titre: "Statut", tri: function (l) { return l.statut; },
              rendu: function (l) { return badge(STATUT_L[l.statut][0], STATUT_L[l.statut][1]); } },
            { cle: "motif", titre: "Motif du rejet", rendu: function (l) { return esc(l.motifRejet || ""); } },
            { cle: "actions", titre: "", rendu: function (l) {
                  var b = '<span class="actions"><button class="btn-mini" data-action="telecharger" data-id="' + l.idLivrable + '">Télécharger</button>';
                  if (estChef() && l.statut !== "VALIDE") b += '<button class="btn-mini" data-action="valider" data-id="' + l.idLivrable + '">Valider</button>';
                  if (estChef() && l.statut !== "REJETE") b += '<button class="btn-mini danger" data-action="rejeter" data-id="' + l.idLivrable + '">Rejeter</button>';
                  return b + "</span>";
              } }
        ];
        tableau("table-livrables", colonnes, lignes, { vide: "Aucun livrable ne correspond aux filtres.", retracer: rendreLivrables });

        var attente = lignes.filter(function (l) { return l.statut === "EN_ATTENTE"; }).length;
        var info = lignes.length + " livrable(s) · " + attente + " en attente";
        var j = etat.jalons.filter(function (x) { return String(x.idJalon) === jalon; })[0];
        if (j) {
            var reste = j.nbTaches - j.nbTerminees;
            info += reste === 0 ? " · Jalon prêt : toutes les tâches sont terminées" : " · " + reste + " tâche(s) non terminée(s) dans ce jalon (R3)";
        }
        $("#info-livrables").textContent = info;
    }

    function trouverLivrable(id) { return etat.livrables.filter(function (l) { return l.idLivrable === Number(id); })[0]; }

    var actionsLivrables = {
        "telecharger": function (id) {
            fetch("/api/livrables/" + id + "/fichier", { credentials: "same-origin" }).then(function (r) {
                if (!r.ok) return r.json().then(function (d) { throw new Error(d.message); });
                return r.blob().then(function (blob) {
                    var a = document.createElement("a");
                    a.href = URL.createObjectURL(blob);
                    a.download = trouverLivrable(id).cheminFichier.split("/").pop();
                    a.click();
                    setTimeout(function () { URL.revokeObjectURL(a.href); }, 1000);
                });
            }).catch(function (e) { toast(e.message, true); });
        },
        "valider": function (id) {
            // R3 : le serveur refuse si une tâche du jalon n'est pas terminée
            apres(api("PATCH", "/api/livrables/" + id + "/valider")).catch(function (e) { toast(e.message, true); });
        },
        "rejeter": function (id) {
            var l = trouverLivrable(id);
            ouvrirModal("Rejeter « " + l.nom + " »",
                champ("Motif du rejet", '<textarea name="motif" rows="3"></textarea>', "Obligatoire (règle R3)."),
                function (fd) { return apres(api("PATCH", "/api/livrables/" + id + "/rejeter", { motif: fd.get("motif") })); },
                "Rejeter");
        }
    };

    function ouvrirDepot() {
        // Chef : tous les jalons de ses projets ; membre : les jalons où il a une tâche
        var mesJalons = {};
        if (estChef()) etat.jalons.forEach(function (j) { mesJalons[j.idJalon] = j.titre; });
        else etat.taches.forEach(function (t) { mesJalons[t.idJalon] = t.jalon; });
        var choix = Object.keys(mesJalons).map(function (k) { return [k, mesJalons[k]]; });
        if (!choix.length) {
            toast(estChef() ? "Créez d'abord un jalon." : "Vous n'avez aucune tâche, donc aucun jalon où déposer.", true);
            return;
        }
        ouvrirModal("Déposer un livrable",
            champ("Fichier", '<input name="fichier" type="file">')
            + champ("Nom affiché", '<input name="nom" placeholder="Par défaut : le nom du fichier">')
            + champ("Jalon", '<select name="idJalon">' + options(choix) + "</select>"),
            function (fd) {
                if (!fd.get("fichier") || !fd.get("fichier").name) return Promise.reject(new Error("Choisissez un fichier."));
                return apres(api("POST", "/api/livrables", fd, true));
            }, "Déposer");
    }

    // =================================================================
    //  9. Projets & jalons
    // =================================================================

    function projetSelectionne() { return etat.projet; }

    function rendreProjets() {
        var p = etat.projet;
        $("#code-projet").textContent = p.codeInvitation || "";
        $("#nb-membres").textContent = (p.nbMembres + 1) + " personne(s)";
        var ligne = function (nom, ini, role) {
            return '<div class="ligne-membre"><span class="avatar mini" style="margin:0">' + esc(ini) + "</span><span><strong>" + esc(nom)
                + '</strong><br><span class="doux">' + role + "</span></span></div>";
        };
        var iniChef = p.nomChef.split(" ").map(function (m) { return m.charAt(0); }).join("").slice(0, 2).toUpperCase();
        $("#liste-membres").innerHTML = ligne(p.nomChef, iniChef, "Chef de projet")
            + (etat.membres.length ? etat.membres.map(function (m) { return ligne(nomComplet(m), initiales(m), "Membre"); }).join("")
                : '<p class="vide">' + (estChef() ? "Aucun membre pour l'instant : envoyez-leur le code ci-dessus." : "Aucun autre membre.") + "</p>");

        $("#detail-projet").innerHTML = '<div class="entete-projet"><div><h2>' + esc(p.titre) + " " + badge(ROLE[p.role], p.role === "CHEF_PROJET" ? "ok" : "info")
            + '</h2><p class="doux">' + esc(p.description || "Pas de description.")
            + '</p><p class="doux petit">Du ' + dateFr(p.dateDebut) + " au " + dateFr(p.dateFin) + " · Chef : " + esc(p.nomChef) + " · " + p.nbJalons + " jalon(s)</p></div>"
            + '<div class="avancement-projet"><span class="doux petit">Avancement du projet</span><b>' + p.avancement + ' %</b>'
            + '<span class="piste"><span class="rempli" style="width:' + p.avancement + '%"></span></span></div></div>';

        var auj = isoDans(0);
        var jalons = etat.jalons.filter(function (j) { return j.idProjet === p.idProjet; });
        var colonnes = [
            { cle: "titre", titre: "Jalon", tri: function (j) { return j.titre; },
              rendu: function (j) { return "<strong>" + esc(j.titre) + '</strong><span class="sous">' + esc(j.description) + "</span>"; } },
            { cle: "echeance", titre: "Échéance", tri: function (j) { return j.dateEcheance; }, rendu: function (j) { return dateFr(j.dateEcheance); } },
            { cle: "taches", titre: "Tâches", classe: "num", tri: function (j) { return j.nbTaches; }, rendu: function (j) { return j.nbTerminees + "/" + j.nbTaches; } },
            { cle: "avancement", titre: "Avancement", tri: function (j) { return j.avancement; },
              rendu: function (j) {
                  return '<span class="' + (j.avancement >= 100 ? "ok" : "") + '" style="display:flex;align-items:center;gap:.6rem">'
                      + '<span class="piste" style="width:90px"><span class="rempli" style="width:' + j.avancement + '%"></span></span><b style="white-space:nowrap">' + j.avancement + " %</b></span>";
              } },
            { cle: "etat", titre: "État", rendu: function (j) {
                  if (!j.nbTaches) return badge("Aucune tâche", "neutre");
                  if (j.avancement >= 100) return badge("Terminé", "ok");
                  if (j.dateEcheance < auj) return badge("En retard", "bad");
                  return badge("En cours", "warn");
              } },
            { cle: "actions", titre: "", rendu: function (j) {
                  var b = '<span class="actions">' + boutonIcone("voir-taches", j.idJalon, "Voir les tâches du jalon", ICONES.liste, "");
                  if (estChef()) {
                      b += boutonIcone("modifier-jalon", j.idJalon, "Modifier", ICONES.crayon, "")
                          + boutonIcone("supprimer-jalon", j.idJalon, "Supprimer", ICONES.poubelle, " danger");
                  }
                  return b + "</span>";
              } }
        ];
        tableau("table-jalons", colonnes, jalons, { vide: "Aucun jalon dans ce projet.", retracer: rendreProjets });
    }

    function formulaireProjet(p) {
        p = p || { titre: "", description: "", dateDebut: isoDans(0), dateFin: "" };
        return champ("Titre", '<input name="titre" value="' + esc(p.titre) + '">')
            + champ("Description", '<textarea name="description" rows="3">' + esc(p.description) + "</textarea>")
            + '<div class="champs-2">' + champ("Date de début", '<input type="date" name="dateDebut" value="' + esc(p.dateDebut) + '">')
            + champ("Date de fin", '<input type="date" name="dateFin" value="' + esc(p.dateFin) + '">') + "</div>";
    }

    function lireProjet(fd) {
        return { titre: fd.get("titre"), description: fd.get("description"), dateDebut: fd.get("dateDebut") || null, dateFin: fd.get("dateFin") || null };
    }

    function formulaireJalon(j, p) {
        j = j || { titre: "", description: "", dateEcheance: "" };
        return champ("Titre", '<input name="titre" value="' + esc(j.titre) + '">')
            + champ("Description", '<textarea name="description" rows="3">' + esc(j.description) + "</textarea>")
            + champ("Échéance", '<input type="date" name="dateEcheance" value="' + esc(j.dateEcheance) + '">',
                "Entre le " + dateFr(p.dateDebut) + " et le " + dateFr(p.dateFin) + " (règle R1).");
    }

    function trouverJalon(id) { return etat.jalons.filter(function (j) { return j.idJalon === Number(id); })[0]; }

    var actionsProjets = {
        "voir-taches": function (id) {
            // Ouvre la page Tâches filtrée sur ce jalon
            $("#f-t-texte").value = ""; $("#f-t-statut").value = ""; $("#f-t-priorite").value = "";
            $("#f-t-membre").value = ""; $("#f-t-retard").checked = false;
            $("#f-t-jalon").value = String(id);
            window.location.hash = "#taches";
        },
        "modifier-jalon": function (id) {
            var j = trouverJalon(id), p = projetSelectionne();
            ouvrirModal("Modifier le jalon", formulaireJalon(j, p), function (fd) {
                return apres(api("PUT", "/api/jalons/" + id, { titre: fd.get("titre"), description: fd.get("description"), dateEcheance: fd.get("dateEcheance") || null }));
            });
        },
        "supprimer-jalon": function (id) {
            var j = trouverJalon(id);
            if (!window.confirm("Supprimer le jalon « " + j.titre + " » ? Cette action est définitive.")) return;
            apres(api("DELETE", "/api/jalons/" + id)).catch(function (e) { toast(e.message, true); });
        }
    };

    // =================================================================
    //  10. Thème clair / sombre
    // =================================================================

    function lireTheme() { try { return localStorage.getItem("pf-theme"); } catch (e) { return null; } }
    function ecrireTheme(t) { try { localStorage.setItem("pf-theme", t); } catch (e) { /* stockage indisponible */ } }
    function reinitFiltres() {
        ["#f-t-texte", "#f-t-statut", "#f-t-priorite", "#f-t-jalon", "#f-t-membre", "#f-l-texte", "#f-l-statut", "#f-l-jalon", "#f-l-deposant"]
            .forEach(function (s) { $(s).value = ""; });
        $("#f-t-retard").checked = false;
    }

    function appliquerTheme(t) {
        var sombre = t ? t === "dark" : window.matchMedia("(prefers-color-scheme: dark)").matches;
        document.documentElement.setAttribute("data-theme", sombre ? "dark" : "light");
    }

    // =================================================================
    //  11. Branchement des événements
    // =================================================================

    function brancher() {
        window.addEventListener("hashchange", afficherVue);

        $("#btn-theme").addEventListener("click", function () {
            var t = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
            ecrireTheme(t);
            appliquerTheme(t);
        });
        $("#btn-menu").addEventListener("click", function () { $("#sidebar").classList.toggle("ouvert"); });
        $("#btn-deconnexion").addEventListener("click", function () {
            api("POST", "/api/auth/deconnexion").finally(function () { window.location.href = "index.html"; });
        });

        // Filtres : chaque changement relance l'affichage immédiatement
        ["#f-t-texte", "#f-t-statut", "#f-t-priorite", "#f-t-jalon", "#f-t-membre", "#f-t-retard"].forEach(function (s) {
            $(s).addEventListener("input", rendreTaches);
        });
        ["#f-l-texte", "#f-l-statut", "#f-l-jalon", "#f-l-deposant"].forEach(function (s) {
            $(s).addEventListener("input", rendreLivrables);
        });
        $("#f-t-reset").addEventListener("click", function () {
            $("#f-t-texte").value = ""; $("#f-t-statut").value = ""; $("#f-t-priorite").value = "";
            $("#f-t-jalon").value = ""; $("#f-t-membre").value = ""; $("#f-t-retard").checked = false;
            rendreTaches();
        });

        // Projets : sélecteur, bouton « + », choix chef / membre, copie du code
        $("#btn-projet").addEventListener("click", function () { basculerMenuProjets(); });
        $("#btn-plus").addEventListener("click", choisirRole);
        $("#menu-projets").addEventListener("click", function (e) {
            var b = e.target.closest("[data-ouvrir]");
            if (!b) return;
            if (b.dataset.ouvrir === "nouveau") choisirRole(); else ouvrirProjet(b.dataset.ouvrir);
        });
        document.addEventListener("click", function (e) {
            if (!e.target.closest(".projet-actif")) basculerMenuProjets(false);
            var c = e.target.closest("[data-choix], [data-copier]");
            if (!c) return;
            if (c.dataset.copier) { copier(c.dataset.copier); return; }
            if (c.dataset.choix === "creer") creerProjet(); else rejoindreProjet();
        });
        $("#btn-copier-code").addEventListener("click", function () { copier(etat.projet.codeInvitation); });
        $("#f-l-reset").addEventListener("click", function () {
            $("#f-l-texte").value = ""; $("#f-l-statut").value = ""; $("#f-l-jalon").value = ""; $("#f-l-deposant").value = "";
            rendreLivrables();
        });

        // Boutons « nouveau »
        $("#btn-nouvelle-tache").addEventListener("click", function () {
            if (!etat.jalons.length) { toast("Créez d'abord un projet et un jalon.", true); return; }
            ouvrirModal("Nouvelle tâche", formulaireTache(), function (fd) { return apres(api("POST", "/api/taches", lireTache(fd))); });
        });
        $("#btn-deposer").addEventListener("click", ouvrirDepot);
        $("#btn-modifier-projet").addEventListener("click", function () {
            var p = projetSelectionne();
            if (!p) return;
            ouvrirModal("Modifier le projet", formulaireProjet(p), function (fd) { return apres(api("PUT", "/api/projets/" + p.idProjet, lireProjet(fd))); });
        });
        $("#btn-supprimer-projet").addEventListener("click", function () {
            var p = projetSelectionne();
            if (!p || !window.confirm("Supprimer le projet « " + p.titre + " » ? Cette action est définitive.")) return;
            apres(api("DELETE", "/api/projets/" + p.idProjet)).catch(function (e) { toast(e.message, true); });
        });
        $("#btn-nouveau-jalon").addEventListener("click", function () {
            var p = projetSelectionne();
            if (!p) { toast("Créez d'abord un projet.", true); return; }
            ouvrirModal("Nouveau jalon — " + p.titre, formulaireJalon(null, p), function (fd) {
                return apres(api("POST", "/api/jalons", { titre: fd.get("titre"), description: fd.get("description"), dateEcheance: fd.get("dateEcheance") || null, idProjet: p.idProjet }));
            });
        });

        // Clics dans le contenu : cartes du tableau de bord, boutons des lignes, liste des projets
        $("#contenu").addEventListener("click", function (e) {
            var cible = e.target.closest("[data-aller], [data-action]");
            if (!cible) return;
            if (cible.dataset.aller) { window.location.hash = "#" + cible.dataset.aller; return; }
            var a = cible.dataset.action, id = cible.dataset.id;
            var f = actionsTaches[a] || actionsLivrables[a] || actionsProjets[a];
            if (f) f(id);
        });

        // Changement de statut directement dans le tableau des tâches
        $("#table-taches").addEventListener("change", function (e) {
            var sel = e.target.closest("[data-statut]");
            if (!sel) return;
            apres(api("PATCH", "/api/taches/" + sel.dataset.statut + "/statut", { statut: sel.value }))
                .catch(function (err) { toast(err.message, true); rendreTaches(); });
        });

        // Fenêtre de formulaire
        $("#modal-annuler").addEventListener("click", function () { $("#modal").close(); });
        $("#modal-form").addEventListener("submit", function (e) {
            e.preventDefault();
            var bouton = $("#modal-ok");
            bouton.disabled = true;
            $("#modal-erreur").textContent = "";
            Promise.resolve()
                .then(function () { return actionModal(new FormData($("#modal-form"))); })
                .then(function (r) { if (r !== "garder") $("#modal").close(); })
                .catch(function (err) { $("#modal-erreur").textContent = err.message; }) // message de la règle métier
                .finally(function () { bouton.disabled = false; });
        });
    }

    // =================================================================
    //  12. Démarrage : qui est connecté ? puis chargement des données
    // =================================================================

    appliquerTheme(lireTheme());
    var d = new Date().toLocaleDateString("fr-FR", { weekday: "long", day: "numeric", month: "long", year: "numeric" });
    $("#date-jour").textContent = d.charAt(0).toUpperCase() + d.slice(1);

    chargerMoi().then(function () {
        brancher();
        return chargerTout();
    }).catch(function () { /* redirigé vers la connexion */ });
})();
