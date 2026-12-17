package fr.cogip.flotte;

import jakarta.persistence.*;

@Entity
@DiscriminatorValue("VE")
public class VoitureElectrique extends Vehicule implements Rechargeable {
    protected VoitureElectrique() {}
    public VoitureElectrique(String codeParc, int kmRevision) { super(codeParc, kmRevision); }
    @Override protected int intervalleRevision() { return 20_000; }
}
