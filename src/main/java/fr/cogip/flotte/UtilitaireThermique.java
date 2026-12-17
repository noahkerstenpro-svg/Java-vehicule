package fr.cogip.flotte;

import jakarta.persistence.*;

@Entity
@DiscriminatorValue("UT")
public class UtilitaireThermique extends Vehicule {
    protected UtilitaireThermique() {}
    public UtilitaireThermique(String codeParc, int kmRevision) { super(codeParc, kmRevision); }
    @Override protected int intervalleRevision() { return 15_000; }
}
