import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;


/**
 * Cette classe permet de gérer le protocole de communication entre le client et le serveur pour l'envoi et la réception de tableaux byte
 *
 * Chaque tableau envoyé est précédé de sa longueur afin que le destinataire sache combien d'octets il doit lire
 * Une taille maximale est définie pour éviter de recevoir des tableaux trop volumineux et de provoquer une allocation excessive de mémoire
 *
 */
public class Protocole {
	
	/**
	 * taille maximale d'un tableau de byte acceptée (=50Mo).
	 * un tableau de byte trop volumineux sera rejetées pour éviter d'allouer la mémoire
	 
	 */
	public static final int taille_max = 50 * 1024 * 1024 ;
	
	/**
	 * Permet d'envoyer la taille du tableau de byte puis son contenu (les octets) à l'autre coté de la connexion
	 * 
	 * @param out flux de sortie vers l'autre côté de la connexion
	 * @param donnees les octets à envoyer
	 * @throws IOException si le tableau est null ou trop volumineux
	 */
	public static void envoyer (DataOutputStream out, byte[] donnees) throws IOException {
		//Vérification de la taille du tableau
		if (donnees == null || donnees.length > taille_max) {
			throw new IllegalArgumentException ("Tableau null ou trop volumineux (max :" + taille_max + ")");
		}
		out.writeInt(donnees.length);  // envoie la taille du tableau
		out.write(donnees);   // envoie le contenu du tableau soit les octets 
		out.flush();  //force l'envoi des deonnées immédiatemment
	}
	
	/**
	 * Reçoit un tableau de byte depuis l'autre coté de la connexion, la méthode permet de lire la longueur puis le nombre exact d'octets
	 * 
	 * @param in flux d'entrée depuis l'autre côté de la connexion
	 * @return le tableau d'octets reçu
	 * @throws EOFException si l'autre côté a fermé la connexion avant que la longueur ou le contenu du tableau ait été entièrement reçu
	 * @throws IOException si la longueur annoncée est invalide
	 */
	public static byte[] recevoir (DataInputStream in) throws IOException {
		int longueur = in.readInt();   // lit la longueur du tableau recue
		// Vérification de la longeuur du tableau reçu 
		if (longueur < 0 || longueur > taille_max) {
			throw new IOException ("Tableau refusé : longueur invalide (longueur max : " + taille_max + ")");
		}
		// Crée un nouveau tableau de bytes avec la taille annoncée
		byte[] donnees = new byte[longueur];
		in.readFully(donnees);   // permet de lire exactement le nombre d'octets attendu et les place dans le tableau crée
		return donnees;
	}


}
