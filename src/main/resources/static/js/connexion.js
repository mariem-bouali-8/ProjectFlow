/* =====================================================================
   ProjectFlow — connexion et inscription (page index.html)
   ===================================================================== */
(function () {
    "use strict";

    var $ = function (s) { return document.querySelector(s); };
    var RE_EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    // ---------------- Thème clair / sombre (même réglage que l'espace) ----------------
    function lireTheme() { try { return localStorage.getItem("pf-theme"); } catch (e) { return null; } }
    function ecrireTheme(t) { try { localStorage.setItem("pf-theme", t); } catch (e) { /* indisponible */ } }
    function appliquerTheme(t) {
        var sombre = t ? t === "dark" : window.matchMedia("(prefers-color-scheme: dark)").matches;
        document.documentElement.setAttribute("data-theme", sombre ? "dark" : "light");
    }
    appliquerTheme(lireTheme());
    $("#btn-theme").addEventListener("click", function () {
        var t = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
        ecrireTheme(t);
        appliquerTheme(t);
    });

    // ---------------- Déjà connecté ? on va directement à l'espace ----------------
    fetch("/api/auth/moi", { credentials: "same-origin" })
        .then(function (r) { if (r.ok) window.location.replace("app.html"); })
        .catch(function () { /* serveur arrêté */ });

    // ---------------- Onglets Connexion / Inscription ----------------
    function montrer(nom) {
        var inscription = nom === "inscription";
        $("#form-connexion").hidden = inscription;
        $("#form-inscription").hidden = !inscription;
        $("#onglet-connexion").setAttribute("aria-selected", String(!inscription));
        $("#onglet-inscription").setAttribute("aria-selected", String(inscription));
        document.title = "ProjectFlow | " + (inscription ? "Inscription" : "Connexion");
        history.replaceState(null, "", inscription ? "#inscription" : "#connexion");
        (inscription ? $("#i-prenom") : $("#c-email")).focus();
    }
    $("#onglet-connexion").addEventListener("click", function () { montrer("connexion"); });
    $("#onglet-inscription").addEventListener("click", function () { montrer("inscription"); });
    document.querySelectorAll("[data-aller]").forEach(function (b) {
        b.addEventListener("click", function () { montrer(b.dataset.aller); });
    });
    if (window.location.hash === "#inscription") montrer("inscription");

    // ---------------- Afficher / masquer le mot de passe ----------------
    document.querySelectorAll(".oeil").forEach(function (b) {
        b.addEventListener("click", function () {
            var champ = document.getElementById(b.dataset.cible);
            var visible = champ.type === "password";
            champ.type = visible ? "text" : "password";
            b.setAttribute("aria-pressed", String(visible));
            b.setAttribute("aria-label", visible ? "Masquer le mot de passe" : "Afficher le mot de passe");
        });
    });

    // ---------------- Force du mot de passe (inscription) ----------------
    $("#i-mdp").addEventListener("input", function () {
        var m = this.value, score = 0;
        if (m.length >= 6) score++;
        if (m.length >= 10) score++;
        if (/[0-9]/.test(m) && /[a-zA-Z]/.test(m)) score++;
        $("#i-force").className = "force" + (m ? " f" + Math.max(1, score) : "");
    });

    // ---------------- Envoi à l'API ----------------
    function envoyer(url, donnees, idErreur, bouton) {
        bouton.disabled = true;
        $(idErreur).textContent = "";
        return fetch(url, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            credentials: "same-origin",
            body: JSON.stringify(donnees)
        })
            .then(function (r) {
                return r.json().catch(function () { return {}; }).then(function (d) {
                    if (!r.ok) throw new Error(d.message || "Erreur " + r.status);
                    window.location.href = "app.html"; // espace connecté
                });
            })
            .catch(function (e) {
                $(idErreur).textContent = e.message === "Failed to fetch" ? "Serveur injoignable. L'application est-elle lancée ?" : e.message;
            })
            .finally(function () { bouton.disabled = false; });
    }

    $("#form-connexion").addEventListener("submit", function (e) {
        e.preventDefault();
        var email = $("#c-email").value.trim(), mdp = $("#c-mdp").value;
        if (!RE_EMAIL.test(email)) { $("#c-erreur").textContent = "Saisissez une adresse e-mail valide."; return; }
        if (!mdp) { $("#c-erreur").textContent = "Saisissez votre mot de passe."; return; }
        envoyer("/api/auth/connexion", { email: email, motDePasse: mdp }, "#c-erreur", this.querySelector("[type=submit]"))
            .then(function () { $("#c-mdp").value = ""; });
    });

    $("#form-inscription").addEventListener("submit", function (e) {
        e.preventDefault();
        var d = {
            prenom: $("#i-prenom").value.trim(),
            nom: $("#i-nom").value.trim(),
            email: $("#i-email").value.trim(),
            motDePasse: $("#i-mdp").value
        };
        var err = $("#i-erreur");
        if (!d.prenom || !d.nom) { err.textContent = "Le prénom et le nom sont obligatoires."; return; }
        if (!RE_EMAIL.test(d.email)) { err.textContent = "Saisissez une adresse e-mail valide."; return; }
        if (d.motDePasse.length < 6) { err.textContent = "Le mot de passe doit contenir au moins 6 caractères."; return; }
        if (d.motDePasse !== $("#i-mdp2").value) { err.textContent = "Les deux mots de passe ne sont pas identiques."; return; }
        envoyer("/api/auth/inscription", d, "#i-erreur", this.querySelector("[type=submit]"));
    });
})();
