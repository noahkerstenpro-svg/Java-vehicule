package fr.cogip.flotte;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "emprunt")
public class Emprunt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "employe_id", nullable = false)
    private Employe employe;

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicule_id", nullable = false)
    private Vehicule vehicule;

    @Column(nullable = false)
    private LocalDate jour;

    protected Emprunt() {}
    public Emprunt(Employe employe, Vehicule vehicule, LocalDate jour) {
        this.employe = employe;
        this.vehicule = vehicule;
        this.jour = jour;
        employe.ajouterEmpruntInterne(this);
        vehicule.ajouterEmpruntInterne(this);
    }

    public Employe getEmploye() { return employe; }
    public Vehicule getVehicule() { return vehicule; }
    public LocalDate getJour() { return jour; }
}
