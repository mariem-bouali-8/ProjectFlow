
(function () {

    "use strict";

    // ===== 1. Validation du formulaire de connexion =====

    var form = document.getElementById("login");

    var re = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    function check(input, errId, valid, msg) {

        document.getElementById(errId).textContent = valid ? "" : msg;

        input.classList.toggle("invalid", !valid);

        return valid;
    }

    if (form) {

        form.addEventListener("submit", function (e) {

            e.preventDefault();

            var email = document.getElementById("email");
            var mdp = document.getElementById("mdp");

            var a = check(
                email,
                "email-err",
                re.test(email.value.trim()),
                "Saisissez une adresse e-mail valide, par exemple prenom.nom@isitcom.tn."
            );

            var b = check(
                mdp,
                "mdp-err",
                mdp.value.length >= 6,
                "Le mot de passe contient au moins 6 caractères."
            );

            var sortie = document.getElementById("login-out");
            sortie.textContent =
                (a && b)
                    ? "Formulaire valide. Vérification de votre profil…"
                    : "";

            if (!(a && b)) return;

            // Connexion réelle : vérification de l'e-mail et du mot de passe dans MySQL
            fetch("/api/auth/connexion", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                credentials: "same-origin",
                body: JSON.stringify({ email: email.value.trim(), motDePasse: mdp.value })
            })
                .then(function (r) {
                    return r.json().then(function (d) {
                        if (!r.ok) throw new Error(d.message || "Connexion impossible.");
                        return d;
                    });
                })
                .then(function () {
                    window.location.href = "app.html"; // espace connecté
                })
                .catch(function (err) {
                    sortie.textContent = err.message;
                    mdp.value = "";
                    mdp.focus();
                });

        });
    }

    // Déjà connecté ? Le bouton « Connexion » du menu mène directement à l'espace.
    fetch("/api/auth/moi", { credentials: "same-origin" })
        .then(function (r) {
            if (!r.ok) return;
            var cta = document.querySelector(".nav-cta");
            if (cta) {
                cta.textContent = "Mon espace";
                cta.setAttribute("href", "app.html");
            }
        })
        .catch(function () { /* serveur arrêté : on garde la page telle quelle */ });

})();


// ===== 2. Animations =====

(function () {

    "use strict";

    var root = document.documentElement;

    var reduce = window.matchMedia(
        "(prefers-reduced-motion: reduce)"
    ).matches;

    if (reduce) return;

    root.classList.add("js");

    // Apparition au défilement

    var targets = document.querySelectorAll(
        ".features h2, .intro, .feature-card, .login-section > *"
    );

    targets.forEach(function (el, i) {

        el.setAttribute("data-reveal", "");

        if (el.classList.contains("feature-card")) {
            el.style.setProperty("--d", (i % 4) * 0.1 + "s");
        }

    });

    if ("IntersectionObserver" in window) {

        var io = new IntersectionObserver(
            function (entries) {

                entries.forEach(function (e) {

                    if (e.isIntersecting) {
                        e.target.classList.add("in");
                        io.unobserve(e.target);
                    }

                });

            },
            { threshold: 0.15 }
        );

        targets.forEach(function (el) {
            io.observe(el);
        });

    } else {

        targets.forEach(function (el) {
            el.classList.add("in");
        });

    }

    // Barre de lecture et ombre de l'en-tête

    var bar = document.createElement("div");

    bar.className = "scroll-progress";

    bar.setAttribute("aria-hidden", "true");

    document.body.appendChild(bar);

    var header = document.querySelector("header");

    function onScroll() {

        var max = root.scrollHeight - window.innerHeight;

        bar.style.transform = "scaleX(" +
            (max > 0 ? window.scrollY / max : 0) + ")";

        if (header) {
            header.classList.toggle("scrolled", window.scrollY > 10);
        }

    }

    window.addEventListener("scroll", onScroll, { passive: true });

    onScroll();

    // Menu actif selon la section visible

    var links = document.querySelectorAll("nav a:not(.nav-cta)");

    var sections = Array.prototype.map.call(
        links,
        function (a) {
            return document.querySelector(a.getAttribute("href"));
        }
    );

    if ("IntersectionObserver" in window) {

        var spy = new IntersectionObserver(
            function (entries) {

                entries.forEach(function (e) {

                    if (!e.isIntersecting) return;

                    links.forEach(function (a) {

                        a.classList.toggle(
                            "active",
                            a.getAttribute("href") === "#" + e.target.id
                        );

                    });

                });

            },
            { rootMargin: "-40% 0px -55% 0px" }
        );

        sections.forEach(function (s) {
            if (s) spy.observe(s);
        });

    }

    // Inclinaison de l'illustration du hero

    var art = document.querySelector(".hero-art");

    var hero = document.querySelector(".hero-band");

    if (
        art &&
        hero &&
        window.matchMedia("(hover: hover)").matches
    ) {

        hero.addEventListener("mousemove", function (e) {

            var r = art.getBoundingClientRect();

            var x = (
                e.clientX - (r.left + r.width / 2)
            ) / window.innerWidth;

            var y = (
                e.clientY - (r.top + r.height / 2)
            ) / window.innerHeight;

            art.style.transform =
                "perspective(900px) rotateY(" +
                (x * 10) +
                "deg) rotateX(" +
                (-y * 8) +
                "deg)";

        });

        hero.addEventListener("mouseleave", function () {
            art.style.transform = "";
        });

    }

})();


// ===== 3. Les tâches sont maintenant affichées dans l'espace connecté (app.html, js/espace.js) =====
