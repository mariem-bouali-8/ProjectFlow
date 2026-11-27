
package projectflow.controller;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import projectflow.service.TacheService;

@RestController
@RequestMapping("/api/taches")
@CrossOrigin(origins = "*")
public class TacheController {

    private final TacheService tacheService;

    public TacheController(TacheService tacheService) {
        this.tacheService = tacheService;
    }

    @PostMapping("/verifier-echeances")
    public ResponseEntity<Map<String, String>> verifierEcheances(

            @RequestParam LocalDate dateTache,
            @RequestParam LocalDate dateJalon,
            @RequestParam LocalDate dateFinProjet) {

        try {
            tacheService.verifierEcheances(
                dateTache,
                dateJalon,
                dateFinProjet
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

