import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * cette classe permet de gérer les comptes utilisateurs du coffre-fort : inscription, connexion, stockage
 * 
 * Les mots de passe ne sont jamais stockés en clair, on stocke un sel aléatoire et le hash PBKDF2 du mot de passe
 * Les méthodes sont synchronized car plusieurs threads pourront les appeler dans la V2
 * Format du fichier : une ligne par compte, "identifiant:selBase64:hashBase64"
 */
public class GestionComptes {

	/**
     * Nombre d'itérations utilisées par l'algorithme PBKDF2
     * Plus ce nombre est élevé, plus le calcul de l'empreinte est coûteux
     */
	private static final int ITERATIONS = 120_000;
	
	/**
     * Taille de l'empreinte du mot de passe en bits
     */
	private static final int TAILLE_CLE = 256;
	
	/**
     * Taille du sel aléatoire en octets
     * Chaque compte possède son propre sel de 16 octets
     */
	private static final int TAILLE_SEL = 16;
	
	/**
     * Modèle permettant de vérifier la validité d'un identifiant
     */
	private static final Pattern ID_VALIDE = Pattern.compile("[A-Za-z0-9_]{3,20}");

	
	/**
     * Structure qui stocke les comptes des utilisateurs
     *
     * La clé = l'identifiant de l'utilisateur
     * La valeur contient le sel et l'empreinte du mot de passe sous la forme : "selBase64:hashBase64"
     */
	private final ConcurrentHashMap<String, String> comptes = new ConcurrentHashMap<>();
	
	 /**
     * Fichier dans lequel les comptes sont sauvegardés.
     */
	private final File fichier;
	
	/**
     * Générateur utilisé pour créer des sels aléatoires et sécurisés
     */
	private final SecureRandom random = new SecureRandom();

	
	/**
	 * Constructeur de la classe GestionComptes
	 * Il reçoit le fichier dans lequel les comptes seront enregistrés puis charge les comptes déjà présents dans ce fichier
	 * 
	 * @param fichier fichier de sauvegarde des comptes (chargé s'il existe)
	 * 
	 */
	public GestionComptes(File fichier) {
		this.fichier = fichier;
		chargerCompte();
	}

	
	/**
	 * Crée un compte utilisateur
	 * 
	 * 
	 * @param id identifiant choisi par l'utilisateur
	 * @param mdp mot de passe choisi par l'utilisateur
	 * @throws IllegalArgumentException si l'identifiant est invalide, déjà utilisé ou si le mot de passe est faible
	 * 
	 */
	public synchronized void inscrire(String id, String mdp) {
		// Vérifie que l'identifiant n'est pas null et qu'il respecte le modèle défini dans la constante ID_VALIDE.
		if (id == null || !ID_VALIDE.matcher(id).matches()) {
			throw new IllegalArgumentException("ERREUR : Identifiant invalide (3 à 20 caractères : lettres, chiffres, _)");
		}
		// Vérifie si l'identifiant existe déjà dans la liste des comptes -> si c'est le cas : refus de la création du compte
		if (comptes.containsKey(id)) {
			throw new IllegalArgumentException("ERREUR : Cet identifiant existe deja");
		}
		// Vérfifie que le mot de passe respecte les règles de sécurité grace à al méthode crée plus bas
		String probleme = verifierMotDePasse(mdp);
		if (probleme != null) {
			throw new IllegalArgumentException(probleme);
		}
		byte[] sel = new byte[TAILLE_SEL];  // crée un tableau de bytes de 16 octets pour stocker le sel
		random.nextBytes(sel);  // remplit le tableau avec des valeurs aléatoires sécurisées, chaque compte reçoit donc un sel différent
		byte[] hash = hasherMdp(mdp, sel);  // calcule l'empreinte du mot de passe en utilisant PBKDF2 et le sel qui vient d'être généré
		String valeur = Base64.getEncoder().encodeToString(sel) + ":" + Base64.getEncoder().encodeToString(hash);  // Construit la valeur contenant le sel et l'empreinte encodés en Base64
		comptes.put(id, valeur);  // ajoute le compte dans la structure de données en mémoire
		try {
		    sauvegarder();
		} catch (IOException e) {
		    comptes.remove(id);
		    throw new IllegalStateException("ERREUR : Impossible de sauvegarder le compte", e);
		}
		
	} 

	
	/**
	 * Vérifie si un couple identifiant / mot de passe correspondent à un compte enregistré
	 * 
	 * @param id identifiant de l'utilisateur
	 * @param mdp mot de passe saisi par l'utilisateur
	 * @return true si les informations sont corretes, false sinon
	 * 
	 */
	public synchronized  boolean authentifier(String id, String mdp) {
		// Vérifie que l'identifiant et le mot de passe ne sont pas null -> si c'est le cas : refus de l'autehntification
		if (id == null || mdp == null) {
			return false;
		}
		// Recherche le compte correspondant à l'identifiant dans la Map
		String stocke = comptes.get(id);
		// Vérifie si aucun compte ne correspond à cet identifiant
		if (stocke == null) {
			hasherMdp(mdp, new byte[TAILLE_SEL]);  // calcul volontairement même si le compte n'existe pas pour limiter les différences de temps de réponse entre un identifiant existant et inexistant
			return false;
		}
		String[] parties = stocke.split(":");  // Sépare la chaîne enregistrée en deux parties : parties[0] contient le sel et parties[1] contient l'empreinte
		byte[] sel = Base64.getDecoder().decode(parties[0]);  // décode le sel enregistré en Base64 pour retrouver son tableau de bytes
		byte[] hashAttendu = Base64.getDecoder().decode(parties[1]);  // décode l'empreinte enregistrée en Base64 pour retrouver les octets d'origine
		byte[] hashCalcule = hasherMdp(mdp, sel);  // recalcule l'empreinte du mot de passe saisi avec le sel enregistré
		return MessageDigest.isEqual(hashAttendu, hashCalcule);  // compare l'empreinte enregistrée avec celle qui vient d'être calculé
	}

	/**
	 * Permet de verifier la robustesse d'un mot de passe
	 * Le modp doit contenir au moins 8 caractères avec 1 lettre minuscule, 1 lettre majuscule et 1 chiffre
	 * 
	 * @param mdp mot de passe à vérifier
	 * @return null si le mot de passe est assez fort, sinon le message d'erreur
	 * 
	 */
	private String verifierMotDePasse(String mdp) {
		// Vérifie que le mot de passe n'est pas null et qu'il contient au moins 8 caractères
		if (mdp == null || mdp.length() < 8) {
			return "ERREUR : Mot de passe trop faible -> 8 caractères minimum";
		}
		// Vérifie que le mot de passe contient au moins : 1 minuscule, 1 majuscule et 1 chiffre
		if (!mdp.matches(".*[a-z].*") || !mdp.matches(".*[A-Z].*") || !mdp.matches(".*[0-9].*")) {
			return "ERREUR : Mot de passe trop faible : il faut une minuscule, une majuscule et un chiffre";
		}
		return null;  // aucun problème détecté dans le mdp
	}

	/**
	 * Calcule le hash PBKDF2 du mot de passe avec le sel donné
	 * 
	 * @param mdp mot de passe à transformer
	 * @param sel  sel aléatoire associé au compte
	 * @return empreinte du mot de passe sous forme de tableau de bytes
	 * 
	 */
	private byte[] hasherMdp(String mdp, byte[] sel) {
	    PBEKeySpec spec = null;  // objet qui contiendra les paramètres du calcul PBKDF2
		try {
			// Transforme le mot de passe en tableau de caractères et crée la spécification nécessaire au calcul
			spec = new PBEKeySpec(mdp.toCharArray(), sel, ITERATIONS, TAILLE_CLE);
			// Récupère une fabrique de clés utilisant PBKDF2 avec HMAC-SHA-256
            // generateSecret() effectue le calcul de l'empreinte
            // getEncoded() récupère le résultat sous forme de tableau de bytes
			return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
		} catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
			throw new IllegalStateException("Erreur de hachage du mot de passe", e);
		} finally {
	        // Exécutée dans tous les cas que le calcul ait réussi ou qu'une erreur soit survenue
	        if (spec != null) {
	            spec.clearPassword();  // Efface la copie du mot de passe conservée dans PBEKeySpec
	        }
	    }
	}

	/**  
	 * Charge les comptes depuis le fichier (une ligne : id:sel:hash)
	 * 
	 * Chaque ligne du fichier contient un identifiant, un sel et une empreinte séparés par des caractères ":"
	 */
	private void chargerCompte() {
		// Vérifie si le fichier de sauvegarde existe
		if (!fichier.exists()) {
			return;
		}
		// Ouvre le fichier en lecture avec l'encodage UTF-8
        // try-with-resources permet de fermer automatiquement le lecteur lorsque la lecture est terminée même en cas d'erreur
		try (BufferedReader br = new BufferedReader(new FileReader(fichier, StandardCharsets.UTF_8))) {
			String ligne;  // contiendra chaque ligne du fichier
			// Lit le fichier ligne par ligne jusqu'à la fin
			while ((ligne = br.readLine()) != null) {
				int i = ligne.indexOf(':');  // recherche la position du premier caractère ":" dans la ligne
				// Vérifie que le caractère ":" existe et qu'il n'est pas placé au début de la ligne
				if (i > 0) {
					// Récupère tout ce qui se trouve avant ":" = identifiant.
                    // Récupère tout ce qui se trouve après ":" = sel suivi de l'empreinte
                    // Ajoute ensuite ces infos dans la Map
					comptes.put(ligne.substring(0, i), ligne.substring(i + 1));
				}
			}
		} catch (IOException e) {
			System.out.println("ERREUR : Impossible de lire le fichier des comptes : " + e.getMessage());
		}
	}

	/**
	 * Sauvegarde tous les comptes enregistrés dans la Map dans le fichier
	 * 
	 *  Chaque compte est écrit sur une ligne sous la forme -> identifiant:sel:hash
	 */
	private void sauvegarder() throws IOException {
	    try (BufferedWriter bw = new BufferedWriter(new FileWriter(fichier, StandardCharsets.UTF_8))) {
	        for (String id : comptes.keySet()) {
	            bw.write(id + ":" + comptes.get(id));
	            bw.newLine();
	        }
	    }
	}
}