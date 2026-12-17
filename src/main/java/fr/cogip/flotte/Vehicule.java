package fr.cogip.flotte;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "vehicule")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type_vehicule")
public abstract class Vehicule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code_parc", nullable = false, unique = true)
    private String codeParc;

    @Column(name = "km_revision", nullable = false)
    private int kmRevision;

    @OneToMany(mappedBy = "vehicule", cascade = CascadeType.PERSIST)
    @OrderBy("jour ASC")
    private List<Releve> releves = new ArrayList<>();

    @OneToMany(mappedBy = "vehicule")
    private List<Emprunt> emprunts = new ArrayList<>();

    protected Vehicule() {}

    protected Vehicule(String codeParc, int kmRevision) {
        if (kmRevision < 0) {
            throw new IllegalArgumentException("Kilométrage de révision négatif");
        }
        this.codeParc = codeParc;
        this.kmRevision = kmRevision;
    }

    public void ajouterReleve(LocalDate jour, int km) {
        if (km < 0) {
            throw new IllegalArgumentException("Le kilométrage doit être positif ou nul");
        }
        if (!releves.isEmpty()) {
            Releve dernier = releves.get(releves.size() - 1);
            if (!jour.isAfter(dernier.getJour())) {
                throw new IllegalArgumentException("Le jour doit être strictement postérieur au dernier relevé");
            }
            if (km < dernier.getKm()) {
                throw new IllegalArgumentException("Le kilométrage ne peut pas diminuer");
            }
        } else if (km < kmRevision) {
            throw new IllegalArgumentException("Le kilométrage ne peut pas être inférieur à la dernière révision");
        }
        releves.add(new Releve(this, jour, km));
    }

    protected abstract int intervalleRevision();

    public int compteurCourant() {
        return releves.isEmpty() ? kmRevision : releves.get(releves.size() - 1).getKm();
    }

    public int margeAvantRevision() {
        return (kmRevision + intervalleRevision()) - compteurCourant();
    }

    public String getCodeParc() { return codeParc; }
    public List<Releve> getReleves() { return Collections.unmodifiableList(releves); }
    public List<Emprunt> getEmprunts() { return Collections.unmodifiableList(emprunts); }
    void ajouterEmpruntInterne(Emprunt e) { emprunts.add(e); }
}
