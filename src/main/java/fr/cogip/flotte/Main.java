package fr.cogip.flotte;

import org.hibernate.*;
import org.hibernate.cfg.Configuration;
import java.time.LocalDate;
import java.util.List;

public class Main {

    public static String controleDepart(Rechargeable r, int niveau) {
        return r.rechargeConseillee(niveau) ? "RECHARGE CONSEILLEE" : "BATTERIE OK";
    }

    public static void main(String[] args) {
        SessionFactory sf = new Configuration()
                .addAnnotatedClass(Vehicule.class)
                .addAnnotatedClass(VoitureThermique.class)
                .addAnnotatedClass(VoitureElectrique.class)
                .addAnnotatedClass(UtilitaireThermique.class)
                .addAnnotatedClass(TrottinetteElectrique.class)
                .addAnnotatedClass(Releve.class)
                .addAnnotatedClass(Employe.class)
                .addAnnotatedClass(Emprunt.class)
                .buildSessionFactory();

        // 1. Insertion initiale du carnet et du registre
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Vehicule v1 = new VoitureThermique("CG-101-AA", 30_000);
            v1.ajouterReleve(LocalDate.of(2026, 3, 2), 44_920);
            v1.ajouterReleve(LocalDate.of(2026, 3, 3), 45_000);

            Vehicule v2 = new VoitureElectrique("CG-202-BB", 40_000);
            v2.ajouterReleve(LocalDate.of(2026, 3, 2), 59_900);
            v2.ajouterReleve(LocalDate.of(2026, 3, 3), 59_960);

            Vehicule v3 = new UtilitaireThermique("CG-303-CC", 10_000);

            Vehicule v4 = new TrottinetteElectrique("TR-004", 1_000);
            v4.ajouterReleve(LocalDate.of(2026, 3, 2), 1_996);
            v4.ajouterReleve(LocalDate.of(2026, 3, 3), 2_004);

            Employe e17 = new Employe("E17", "Nora Lopez");
            Employe e24 = new Employe("E24", "Yan Martin");

            s.persist(v1); s.persist(v2); s.persist(v3); s.persist(v4);
            s.persist(e17); s.persist(e24);

            s.persist(new Emprunt(e17, v1, LocalDate.of(2026, 2, 27)));
            s.persist(new Emprunt(e17, v1, LocalDate.of(2026, 3, 2)));
            s.persist(new Emprunt(e24, v4, LocalDate.of(2026, 3, 2)));
            s.persist(new Emprunt(e17, v4, LocalDate.of(2026, 3, 3)));

            tx.commit();
        }

        // 2. Vérifications dans une nouvelle session
        try (Session s = sf.openSession()) {
            System.out.println("=== ÉTAT DU PARC ===");
            List<Vehicule> parc = s.createQuery("FROM Vehicule ORDER BY codeParc", Vehicule.class).list();
            for (Vehicule v : parc) {
                int marge = v.margeAvantRevision();
                String decision = (marge <= 0) ? "CONVOQUER" : "OK";
                System.out.printf("%s | %s | compteur=%d | marge=%d | %s%n",
                        v.getCodeParc(), v.getClass().getSimpleName(), v.compteurCourant(), marge, decision);
            }

            System.out.println("\n=== CONTRÔLE RELEVÉ JAVA ===");
            Vehicule cg101 = parc.get(0);
            try {
                cg101.ajouterReleve(LocalDate.of(2026, 3, 4), 44_999);
            } catch (IllegalArgumentException ex) {
                System.out.println("Refus couche Java : " + ex.getMessage());
            }

            System.out.println("\n=== CONTRÔLE RECHARGE ===");
            for (Vehicule v : parc) {
                if (v instanceof Rechargeable r) {
                    System.out.println(v.getCodeParc() + " à 20% -> " + controleDepart(r, 20));
                    System.out.println(v.getCodeParc() + " à 21% -> " + controleDepart(r, 21));
                }
            }

            System.out.println("\n=== EMPRUNTS E17 ===");
            s.createQuery("FROM Emprunt e WHERE e.employe.matricule = 'E17' ORDER BY e.jour", Emprunt.class)
             .list()
             .forEach(e -> System.out.println(e.getJour() + " : " + e.getVehicule().getCodeParc()));

            System.out.println("\n=== EMPRUNTEURS DISTINCTS TR-004 ===");
            s.createQuery("SELECT DISTINCT e.employe FROM Emprunt e WHERE e.vehicule.codeParc = 'TR-004'", Employe.class)
             .list()
             .forEach(emp -> System.out.println(emp.getMatricule() + " - " + emp.getNom()));
        }

        System.out.println("\n=== CONFLIT DE PRÊT ===");
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            try {
                Employe e24 = s.createQuery("FROM Employe WHERE matricule = 'E24'", Employe.class).uniqueResult();
                Vehicule tr004 = s.createQuery("FROM Vehicule WHERE codeParc = 'TR-004'", Vehicule.class).uniqueResult();
                s.persist(new Emprunt(e24, tr004, LocalDate.of(2026, 3, 3)));
                tx.commit();
            } catch (Exception ex) {
                tx.rollback();
                System.out.println("Refus base de données (doublon véhicule/jour) : " + ex.getClass().getSimpleName());
            }
        }

        try (Session s = sf.openSession()) {
            Emprunt conserve = s.createQuery(
                "FROM Emprunt e WHERE e.vehicule.codeParc = 'TR-004' AND e.jour = :j", Emprunt.class)
                .setParameter("j", LocalDate.of(2026, 3, 3))
                .uniqueResult();
            Long total = s.createQuery("SELECT COUNT(e) FROM Emprunt e", Long.class).uniqueResult();
            System.out.println("Emprunteur conservé le 3 mars : " + conserve.getEmploye().getNom() + " | Total prêts : " + total);
        }

        sf.close();
    }
}
