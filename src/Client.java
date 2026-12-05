import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Cette classe permet de créer un client TCP, gère la connexion avec serveur et l'envoi des commandes
 *
 * Le client se connecte au serveur sur le port 4444 et peut lui envoyer des commandes
 * 
 */
public class Client {
	
	/**
	 * Socket représentant la connexion TCP entre le client et le serveur
	 */
	private final Socket socket;
	
	/**
	 * Flux permettant d'envoyer des données binaires au serveur
	 */
	private final DataOutputStream out;
	
	/**
	 * // Flux permettant de recevoir des données binaires du serveur
	 */
	private final DataInputStream in;
	
	/**
	 *  Dernier message texte renvoyé par le serveur (succès ou erreur) 
	 */
	private String dernierMessage = "";
	
	/**
	 * Indique si l'utilisateur est actuellement connecté, par défaut aucun utilisateur n'est connecté
	 */
	private boolean connecte = false;
	
	
	/**
	 * Constructeur
	 *
	 * @param hote adresse IP ou nom de domaine du serveur
     * @param port port utilisé par le serveur
     * @throws IOException si la connexion ne peut pas être établie
	 * 
	 */
	public Client(String hote, int port) throws IOException {
		this.socket = new Socket(hote, port);
		this.out = new DataOutputStream(socket.getOutputStream());
		this.in = new DataInputStream(socket.getInputStream());
	}
	
	
	/**
	 * Demande la création d'un nouveau compte auserveur
	 *
	 * @param id identifiant du nouvel utilisateur
     * @param mdp mot de passe du nouvel utilisateur
     * @return true si le compte a été créé et false sinon
     * @throws IOException en cas de problème de communication
	 * 
	 */
	public boolean register(String id, String mdp) throws IOException {
		return echanger(Protocole.REGISTER, id, mdp).type == Protocole.OK;
	}

	
	/**
	 * Demande l'ouverture d'une session au serveur en s'identifiant
	 *
	 * @param id identifiant de l'utilisateur
     * @param mdp mot de passe de l'utilisateur
     * @return true si l'authentification réussit et false sinon
     * @throws IOException en cas de problème de communication
	 * 
	 */
	public boolean login(String id, String mdp) throws IOException {
		boolean ok = echanger(Protocole.LOGIN, id, mdp).type == Protocole.OK;  // envoie une demande de connexion au serveur
		connecte = ok;  // met à jour l'état de connexion du client
		return ok;
	}
	
	
	/**
	 * Indique si l'utilisateur est connecté
     *
     * @return true si l'utilisateur est connecté et false sinon
     * 
	 */
	public boolean estConnecte() {
		return connecte;
	}

	
	/**
	 * Récupère le dernier message reçu du serveur
	 * @return le dernier message texte envoyé par le serveur
	 * 
	 */
	public String getDernierMessage() {
		return dernierMessage;
	}

	/** 
	 * Prévient le serveur (QUIT) puis ferme la connexion
	 * 
	 * @throws IOException si une erreur survient lors de la fermeture
	 * 
	 */
	public void fermer() throws IOException {
		try {
			echanger(Protocole.QUIT);  // envoie une demande de fermeture au serveur
		} catch (IOException e) {
			// le serveur est peut-être déjà parti : on ferme quand même
		}
		socket.close(); // ferme aussi les flux
		connecte = false;  // indique que le client n'est plus connecté
	}

	
	/**
	 * Envoie un message (une question) et lit la réponse (une réponse)
	 * Retient le texte de la réponse dans dernierMessage
	 * 
	 * @param type type de commande à envoyer
     * @param champs données associées à la commande
     * @return le message reçu en réponse du serveur
     * @throws IOException en cas de problème de communication
     * 
	 */
	private Protocole.Message echanger(byte type, String... champs) throws IOException {
		byte[][] donnees = new byte[champs.length][];  // crée un tableau de tableaux d'octets
		// Parcourt tous les champs à envoyer
		for (int i = 0; i < champs.length; i++) {
			donnees[i] = champs[i].getBytes(StandardCharsets.UTF_8);  // convertit chaque chaîne de caractères en tableau d'octets
		}
		Protocole.envoyerMessage(out, type, donnees);  // envoie le type de commande et les données au serveur
		Protocole.Message reponse = Protocole.recevoirMessage(in);  // attend et récupère la réponse envoyée par le serveur
		// Vérifie si le serveur a envoyé au moins un champ dans sa réponse
		if (reponse.champs.length > 0) {
			dernierMessage = new String(reponse.champs[0], StandardCharsets.UTF_8);  // convertit le premier champ de la réponse en chaîne de caractères UTF-8
		}
		return reponse;
	}
}