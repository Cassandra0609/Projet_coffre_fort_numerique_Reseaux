import java.io.IOException;

/**
 * Tests obligatoires du projet
 * Un seul client à la fois étant géré, chaque scénario ferme son client avant le suivant
 */
public class TestCoffre {

	private static final String HOTE = "localhost";

	public static void main(String[] args) throws IOException {
		// Identifiant unique à chaque exécution pour pouvoir relancer les tests
		String id = "alice" + (System.currentTimeMillis() % 100000);
		String mdpFort = "Abcdef12";

		System.out.println("--- Inscription ---");
		Client c1 = new Client(HOTE, Serveur.PORT);
		try {
			verifier("Mot de passe faible refusé", !c1.register(id, "abc"));
			verifier("Identifiant invalide refusé", !c1.register("a b", mdpFort));
			verifier("Inscription correcte acceptée", c1.register(id, mdpFort));
			verifier("Identifiant déjà pris refusé", !c1.register(id, mdpFort));
		} finally {
			c1.fermer(); // toujours exécuté même en cas d'erreur
		}

		System.out.println("--- Connexion ---");
		Client c2 = new Client(HOTE, Serveur.PORT);
		try {
			verifier("Mauvais mot de passe refusé", !c2.login(id, "Mauvais123"));
			verifier("Identifiant inconnu refusé", !c2.login("inconnu999", mdpFort));
			verifier("Pas connecté après un échec", !c2.estConnecte());
			verifier("Bon mot de passe accepté", c2.login(id, mdpFort));
			verifier("Connecté après un succès", c2.estConnecte());
		} finally {
			c2.fermer();
		}
		
		System.out.println("--- Limites ---");
		Client c3 = new Client(HOTE, Serveur.PORT);
		try {
			String tropLong = "a".repeat(2000);
			boolean refuse = false;
			try {
				c3.register(tropLong, mdpFort);
			} catch (IllegalArgumentException e) {
				refuse = true; // refusé côté client avant même l'envoi
			}
			verifier("Champ de plus de 1 Ko refusé", refuse);
		} finally {
			c3.fermer();
		}
	}
	
	

	/** Affiche Réussi ou ÉCHEC selon la condition. */
	private static void verifier(String nom, boolean condition) {
		System.out.println(nom + " : " + (condition ? "Réussi" : "ÉCHEC"));
	}
}

