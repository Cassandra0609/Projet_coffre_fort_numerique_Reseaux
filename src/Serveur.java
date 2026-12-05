import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;


/**
 * Cette classe permet de créer un serveur TCP qui communique avec un client
 *
 * Le serveur écoute les connexions sur le port 4444 et attend qu'un client se connecte 
 * Une fois la connexion établie, il peut traiter ses commandes (inscription, connexion...)
 *
 * Les messages reçus sont convertis en texte avec l'encodage UTF-8
 * Le serveur renvoie une réponse au client pour chaque message reçu
 *
 */
public class Serveur {
	
	/**
	 * Numéro du port sur lequel le serveur attend les connexions
	 */
	public static final int PORT = 4444;
	
	/**
	 * Crée un gestionnaire de comptes
     * Le fichier comptes.txt contient les identifiants, les sels et les empreintes des mots de passe
	 */
	private final GestionComptes comptes = new GestionComptes(new File("comptes.txt"));

	/**
	 *  Identifiant de l'utilisateur connecté (null = pas de session) 
	 */
	private String utilisateur = null;
	
	
	/**
	 * Permet d'initialiser le serveur qui attend la connexion d'un client puis gère les échanges de messages jusqu'à la fermeture de la connexion
     *
	 * @param args arguments transmis au programme lors de son lancement
	 */
	public static void main(String[] args) {
		new Serveur().demarrer();
	}
	
	
	/**
	 * Permet d'attendre un client, communique avec lui puis attend un suivant si y en a un
	 */
	public void demarrer() {
		Socket clientSocket = null ;  // socket permettant de communiquer avec le client
		ServerSocket serverSocket = null ;  // // socket serveur attendant les demandes de connexion
		//Création du serveur qui écoute sur le port 4444
		try{
			serverSocket = new ServerSocket (PORT);
			System.out.println("Serveur en attente de connexion...");			
			while (true) {
				//Attente d'un client et acceptation d'une connexion avec un client
				clientSocket = serverSocket.accept();
				System.out.println("un client est connecté");
				utilisateur = null ;  // réinitialise l'utilisateur pour commencer une nouvelle session
				traiterClient(clientSocket);  // lance le traitement des échanges avec le client qui vient de se connecter
				System.out.println("Client déconnecté, en attente du suivant... ");
			}
		}
		catch(IOException e) {
			System.out.println("Erreur serveur : " + e.getMessage());;
		}
	}
	
	
	/**
	 * Permet de lire les commandes du client et y répond, jusqu'à QUIT ou déconnexion
	 * 
	 * @param clientSocket socket permettant de communiquer avec le client
	 */
	private void traiterClient(Socket clientSocket) {
		// try-with-resources : les ressources seront automatiquement fermées à la fin du bloc même si une erreur survient
		try (Socket s = clientSocket;  // utilise la socket du client pour récupérer les flux de communication
				DataInputStream in = new DataInputStream(s.getInputStream());  // recupere et lit 
				DataOutputStream out = new DataOutputStream(s.getOutputStream())) {  // envoie les données
			boolean continuer = true;  // variable qui permet de continuer ou d'arrêter la communication
			while (continuer) {
				Protocole.Message msg = Protocole.recevoirMessage(in);
				// Examine le type du message pour déterminer quelle commande exécuter
				switch (msg.type) {
				case Protocole.REGISTER:
					traiterRegister(msg, out);
					break;
				case Protocole.LOGIN:
					traiterLogin(msg, out);
					break;
				case Protocole.QUIT:
					repondre(out, Protocole.OK, "Au revoir");
					continuer = false;
					break;
				default:
					repondre(out, Protocole.ERR, "Commande inconnue");
				}
			}
		} catch (EOFException e) {
			System.out.println("Le client a fermé la connexion.");
		} catch (IOException e) {
			System.out.println("Erreur avec le client : " + e.getMessage());
		} catch (RuntimeException e) {
			System.out.println("Erreur interne : " + e);
		}
	}
	
	
	/**
	 * Traite une demande REGISTER
	 * REGISTER : 2 champs (identifiant, mot de passe)
	 * 
	 * @param msg message reçu du client
     * @param out flux permettant d'envoyer une réponse au client
     * @throws IOException si une erreur survient lors de l'envoi de la réponse
	 */
	private void traiterRegister(Protocole.Message msg, DataOutputStream out) throws IOException {
		// Vérifie que le message contient exactement deux champs
		if (msg.champs.length != 2) {
			repondre(out, Protocole.ERR, "REGISTER attend 2 champs");
			return;
		}
		String id = new String(msg.champs[0], StandardCharsets.UTF_8);  // transforme le premier champ (tableau de bytes) en String avec l'encodage UTF-8
		String mdp = new String(msg.champs[1], StandardCharsets.UTF_8); // transforme le deuxième champ en String
		// Essaie de créer le compte avec l'identifiant et le mot de passe reçus
		try {
			comptes.inscrire(id, mdp);  // vérifie l'identifiant, la robustesse du mot de passe et sauvegarde le compte
			System.out.println("Nouveau compte : " + id);
			repondre(out, Protocole.OK, "Compte créé");
		} catch (IllegalArgumentException | IllegalStateException e) {
			repondre(out, Protocole.ERR, e.getMessage());
		}
	}
	
	
	/**
	 *  Traite une demande LOGIN
	 * LOGIN : 2 champs (identifiant, mot de passe)
	 * 
	 * @param msg message reçu du client
     * @param out flux permettant d'envoyer une réponse au client
     * @throws IOException si une erreur survient lors de l'envoi de la réponse
	 */
	private void traiterLogin(Protocole.Message msg, DataOutputStream out) throws IOException {
		// Vérifie que le message contient exactement deux champs
		if (msg.champs.length != 2) {
			repondre(out, Protocole.ERR, "LOGIN attend 2 champs");
			return;
		}
		String id = new String(msg.champs[0], StandardCharsets.UTF_8); 
		String mdp = new String(msg.champs[1], StandardCharsets.UTF_8);
		// Vérifie si l'identifiant et le mot de passe correspondent à un compte enregistré
		if (comptes.authentifier(id, mdp)) {
			utilisateur = id;  // la session commence ici
			System.out.println("Connexion de " + id);
			repondre(out, Protocole.OK, "Connecté");
		} else {
			utilisateur = null;  // si l'authentification échoue, aucune session ne doit rester ouverte.
			repondre(out, Protocole.ERR, "Identifiant ou mot de passe incorrect");  // Utilise le même message si l'identifiant est inconnu ou si le mot de passe est faux
		}
	}
	
	
	/**
	 * Envoie une réponse au client
	 * 
	 * @param out flux de sortie vers le client
     * @param type type de réponse (OK ou ERR)
     * @param texte message explicatif à transmettre
     * @throws IOException si une erreur survient pendant l'envoi
	 */
	private void repondre(DataOutputStream out, byte type, String texte) throws IOException {
		Protocole.envoyerMessage(out, type, texte.getBytes(StandardCharsets.UTF_8));
	}

}
