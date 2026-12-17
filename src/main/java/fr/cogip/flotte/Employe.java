package fr.cogip.flotte;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "employe")
public class Employe {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String matricule;

    @Column(nullable = false)
    private String nom;

    @OneToMany(mappedBy = "employe")
    private List<Emprunt> emprunts = new ArrayList<>();

    protected Employe() {}
    public Employe(String matricule, String nom) {
        this.matricule = matricule;
        this.nom = nom;
    }

    public String getMatricule() { return matricule; }
    public String getNom() { return nom; }
    void ajouterEmpruntInterne(Emprunt e) { emprunts.add(e); }
}
