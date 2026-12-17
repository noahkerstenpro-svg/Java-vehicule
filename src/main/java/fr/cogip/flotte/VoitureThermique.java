package fr.cogip.flotte;

import jakarta.persistence.*;

@Entity
@DiscriminatorValue("VT")
public class VoitureThermique extends Vehicule {
    protected VoitureThermique() {}
    public VoitureThermique(String codeParc, int kmRevision) { super(codeParc, kmRevision); }
    @Override protected int intervalleRevision() { return 15_000; }
}
