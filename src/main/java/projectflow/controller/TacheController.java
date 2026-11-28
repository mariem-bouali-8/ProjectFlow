
package projectflow.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import projectflow.service.TacheService;
import projectflow.repository.TacheRepository;

@RestController
@RequestMapping("/api/taches")
@CrossOrigin(origins = "*")
public class TacheController {

    private final TacheService tacheService;
    private final TacheRepository tacheRepository;

    public TacheController(
            TacheService tacheService,
            TacheRepository tacheRepository) {
        this.tacheService = tacheService;
        this.tacheRepository = tacheRepository;
    }

    @GetMapping
    public List<Map<String, Object>> afficherToutesLesTaches() {
        return tacheRepository.trouverToutesLesTaches();
    }

    @PostMapping("/verifier-echeances")
    public ResponseEntity<Map<String, String>> verifierEcheances(
            @RequestParam LocalDate dateTache,
            @RequestParam LocalDate dateJalon,
            @RequestParam LocalDate dateFinProjet) {

        try {
            tacheService.verifierEcheances(
                dateTache, dateJalon, dateFinProjet
            );

            return ResponseEntity.ok(
                Map.of("message", "Les dates sont valides.")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                Map.of("message", e.getMessage())
            );
        }
    }
}
