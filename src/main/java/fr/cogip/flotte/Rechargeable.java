package fr.cogip.flotte;

public interface Rechargeable {
    default boolean rechargeConseillee(int niveau) {
        if (niveau < 0 || niveau > 100) {
            throw new IllegalArgumentException("Niveau de batterie invalide : " + niveau);
        }
        return niveau <= 20;
    }
}
