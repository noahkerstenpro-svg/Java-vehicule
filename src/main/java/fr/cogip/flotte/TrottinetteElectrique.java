package fr.cogip.flotte;

import jakarta.persistence.*;

@Entity
@DiscriminatorValue("TE")
public class TrottinetteElectrique extends Vehicule implements Rechargeable {
    protected TrottinetteElectrique() {}
    public TrottinetteElectrique(String codeParc, int kmRevision) { super(codeParc, kmRevision); }
    @Override protected int intervalleRevision() { return 1_000; }
}
