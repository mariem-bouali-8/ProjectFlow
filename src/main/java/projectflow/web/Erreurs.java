package projectflow.web;

/** Exceptions de l'API : chacune devient un code HTTP + un message lisible (voir ApiErreurs). */
public final class Erreurs {

    private Erreurs() { }

    /** 401 : personne n'est connecté (ou identifiants faux). */
    public static class NonConnecte extends RuntimeException {
        public NonConnecte(String message) { super(message); }
    }

    /** 403 : connecté, mais le profil n'a pas le droit de faire cette action. */
    public static class AccesRefuse extends RuntimeException {
        public AccesRefuse(String message) { super(message); }
    }

    /** 404 : l'élément demandé n'existe pas. */
    public static class Introuvable extends RuntimeException {
        public Introuvable(String message) { super(message); }
    }
}
