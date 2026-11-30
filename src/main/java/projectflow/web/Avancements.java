package projectflow.web;

import java.util.List;

import org.springframework.stereotype.Component;

import projectflow.model.Jalon;
import projectflow.repository.TacheRepository;
import projectflow.service.AvancementService;

/** R2 : avancement d'un jalon ou d'un projet, calculé par l'AvancementService de Mariem à partir des poids. */
@Component
public class Avancements {

    private final AvancementService avancementService;
    private final TacheRepository taches;

    public Avancements(AvancementService avancementService, TacheRepository taches) {
        this.avancementService = avancementService;
        this.taches = taches;
    }

    public int jalon(int idJalon) {
        return calculer(taches.sommePoids(idJalon), taches.sommePoidsTerminees(idJalon));
    }

    public int projet(List<Jalon> jalons) {
        int total = 0, termine = 0;
        for (Jalon j : jalons) {
            total += taches.sommePoids(j.idJalon());
            termine += taches.sommePoidsTerminees(j.idJalon());
        }
        return calculer(total, termine);
    }

    private int calculer(int total, int termine) {
        if (total == 0) return 0; // aucune tâche pondérée : 0 % (le service refuse ce cas)
        return (int) Math.round(avancementService.calculerAvancement(total, termine));
    }
}
