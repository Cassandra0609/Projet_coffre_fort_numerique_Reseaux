import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;


/**
 * Cette classe permet de gérer le protocole de communication entre le client et le serveur
 *
 * Chaque tableau envoyé est précédé de sa longueur afin que le destinataire sache combien d'octets il doit lire
 * Une taille maximale est définie pour éviter de recevoir des tableaux trop volumineux et de provoquer une allocation excessive de mémoire
 * Un message = [type (1 octet)] [nombre de champs (int)] [champ 1] [champ 2] ...
 * Exemple : type LOGIN, champs = ["alice", "motdepasse"]
 *
 */
public class Protocole {
	
	/**
	 * Taille maximale d'un gros champ (futur fichier chiffré) : 50 Mo
	 * taille maximale d'un tableau de byte acceptée (=50Mo) -> gros champ : futur fichier chiffré
	 * un tableau de byte trop volumineux sera rejetées pour éviter d'allouer la mémoire
	 *
	 */
	public static final int TAILLE_MAX = 50 * 1024 * 1024 ;
	
	/** 
	 * Taille maximale d'un champ de commande (identifiant, mot de passe...) : 1 Ko 
	 */
	public static final int TAILLE_MAX_COMMANDE = 1024;

	/** 
	 * Nombre maximal de champs dans un message 
	 */
	public static final int MAX_CHAMPS = 10;
	
	
	/**
	 * Types de messages envoyés par le client
	 */
	public static final byte REGISTER = 1;  // création d'un compte
    public static final byte LOGIN = 2;  // connexion
    public static final byte PUT = 3;  // envoi d'un fichier
    public static final byte LIST = 4;  // liste des fichiers
    public static final byte GET = 5;  // téléchargement d'un fichier
    public static final byte DELETE = 6;  // suppression d'un fichier
    public static final byte QUIT = 7;  // fermeture de la connexion
	
	
	/**
	 * Types de réponses du serveur
	 */
	public static final byte OK = 100;   // commande réussi
		public static final byte ERR = 101; // commande echouée
	
	
	/**
     * Cette classe représente un message reçu
     * Un message contient un type et plusieurs champs
     * 
     */
	public static class Message {
		public final byte type;   // type du message (REGISTER, LOGIN, etc.)
		public final byte[][] champs;  // tableau contenant les différents champs du message

		/**
		 * Constructeur permettant de créer un message
		 * 
		 * @param type type du message
		 * @param champs champs contenus dans le message
		 * 
		 */
		public Message(byte type, byte[][] champs) {
			this.type = type;
			this.champs = champs;
		}
	}
	
	
	/**
	 * Permet d'envoyer la taille du tableau de byte puis son contenu (les octets) à l'autre coté de la connexion
	 * 
	 * @param out flux de sortie vers l'autre côté de la connexion
	 * @param donnees les octets à envoyer
	 * @throws IllegalArgumentException si le tableau est null ou trop volumineux
	 * @throws IOException si une erreur survient pendant l'envoi
	 * 
	 */
	public static void envoyer (DataOutputStream out, byte[] donnees) throws IOException {
		//Vérification de la taille du tableau
		if (donnees == null || donnees.length > TAILLE_MAX) {
			throw new IllegalArgumentException ("Tableau null ou trop volumineux (max :" + TAILLE_MAX + ")");
		}
		out.writeInt(donnees.length);  // envoie la taille du tableau
		out.write(donnees);   // envoie le contenu du tableau soit les octets 
		out.flush();  //force l'envoi des deonnées immédiatemment
	}
	
	/**
	 * Reçoit un tableau de byte depuis l'autre coté de la connexion, la méthode permet de lire la longueur puis le nombre exact d'octets
	 * La longueur est vérifiée avant d'allouer le tableau
	 * 
	 * @param in flux d'entrée depuis l'autre côté de la connexion
	 * @param tailleMax taille maximale autorisée pour le tableau reçu
	 * @return le tableau d'octets reçu
	 * @throws IOException si la longueur annoncée est invalide
	 * 
	 */
	public static byte[] recevoir (DataInputStream in, int tailleMax) throws IOException {
		int longueur = in.readInt();   // lit la longueur du tableau recue
		// Vérification de la longeuur du tableau reçu 
		if (longueur < 0 || longueur > tailleMax) {
			throw new IOException ("Tableau refusé : longueur invalide (longueur max : " + tailleMax + ")");
		}
		// Crée un nouveau tableau de bytes avec la taille annoncée
		byte[] donnees = new byte[longueur];
		in.readFully(donnees);   // permet de lire exactement le nombre d'octets attendu et les place dans le tableau crée
		return donnees;
	}
	
	
	/**
	 * Envoie un message dont chaque champ est limité à 1 Ko (commandes) 
	 * 
	 * @param out flux de sortie
     * @param type type du message
     * @param champs champs à envoyer
     * @throws IOException si une erreur survient pendant l'envoi
	 * 
	 */
	public static void envoyerMessage(DataOutputStream out, byte type, byte[]... champs) throws IOException {
		envoyerMessage(out, type, TAILLE_MAX_COMMANDE, champs);  // appelle la 2e version de la méthode envoyerMessage
	}

	
	/**
	 * Envoie un message complet dont chaque champ est limité à tailleMaxChamp : type, nombre de champs, puis chaque champ. 
	 * 
	 * @param out flux de sortie
     * @param type type du message
     * @param tailleMaxChamp taille maximale autorisée pour chaque champ
     * @param champs champs à envoyer
     * @throws IOException si une erreur survient pendant l'envoi
	 * 
	 */
	public static void envoyerMessage(DataOutputStream out, byte type, int tailleMaxChamp, byte[]... champs) throws IOException {
		// Vérifie que le nombre de champs ne dépasse pas la limite autorisée
		if (champs.length > MAX_CHAMPS) {
			throw new IllegalArgumentException("Trop de champs (max : " + MAX_CHAMPS + ")");
		}
		// Parcourt tous les champs du message pour vérifier leur validité
		for (byte[] champ : champs) {
			// Vérifie si un champ est null ou si la taille dépasse la limite choisie
		    if (champ == null || champ.length > tailleMaxChamp) {
		        throw new IllegalArgumentException(
		            "Champ null ou trop volumineux"
		        );
		    }
		}
		out.writeByte(type);   // envoie le type du message sur 1 octet.
		out.writeInt(champs.length);  // envoie le nombre de champs contenus dans le message
		// Parcourt les différents champs du message
		for (byte[] champ : champs) {
			envoyer(out, champ);  // envoie chaque champ en utilisant la méthode envoyer
		}
		out.flush();  // force l'envoi du message complet
	}
	
	
	/**
	 * Reçoit un message complet, chaque champ étant limité à 1 Ko
	 * 
	 * @param in flux d'entrée
     * @return le message reçu
     * @throws IOException si une erreur survient pendant la réception
     * 
	 */
	public static Message recevoirMessage(DataInputStream in) throws IOException {
		return recevoirMessage(in, TAILLE_MAX_COMMANDE);  // eppelle la 2e version de recevoirMessage
	}
	
	
	/**
	 * Reçoit un message complet. Le nombre de champs est borné et chaque champ est limité à tailleMaxChamp
	 *
	 * @param in flux d'entrée
     * @param tailleMaxChamp taille maximale autorisée pour chaque champ
     * @return le message reçu
     * @throws IOException si le nombre de champs est invalide ou si la réception échoue
     * 
	 */
	public static Message recevoirMessage(DataInputStream in, int tailleMaxChamp) throws IOException {
		byte type = in.readByte();   // lit le type du message envoyé par l'expéditeur
		int nb = in.readInt();  // lit le nombre de champs contenus dans le message
		// Vérifie que le nombre de champs est compris entre 0 et MAX_CHAMPS
		if (nb < 0 || nb > MAX_CHAMPS) {
			throw new IOException("Nombre de champs invalide : " + nb);
		}
		byte[][] champs = new byte[nb][];  // tableau de bytes à deux dimensions qui contiendra tous les champs du message
		// Parcourt chaque emplacement du tableau
		for (int i = 0; i < nb; i++) {
			champs[i] = recevoir(in, tailleMaxChamp);  // reçoit le champ suivant en vérifiant sa taille maximale
		}
		return new Message(type, champs);  // crée et renvoie un objet Message contenant le type et tous les champs reçus
	}

}
