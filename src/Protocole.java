import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class Protocole {
	
	/**
	 * taille maximale d'un tableau de byte acceptée (=1Mo).
	 * un tableau de byte trop volumineux sera rejetées pour éviter d'allouer la mémoire
	 
	 */
	public static final int taille_max = 1024 * 1024 ;
	
	/**
	 * Permet d'envoyer la taille du tableau de byte puis son contenu (les octets)
	 * 
	 * @param out flux de sortie vers l'autre côté de la connexion
	 * @param donnees les octets à envoyer
	 * @throws IOException si le tableau est null ou trop volumineux
	 */
	public static void envoyer (DataOutputStream out, byte[] donnees) throws IOException {
		//Vérification de la taille du tableau
		if (donnees == null || donnees.length > taille_max) {
			throw new IOException ("Tableau null ou trop volumineux (max :" + taille_max + ")");
		}
		out.writeInt(donnees.length);  // on envoie la taille du tableau
		out.write(donnees);   // on envoie le contenu, les octets 
		out.flush();  //force l'envoi immédiat
	}
	
	/**
	 * Reçoit un tableau de byte, la méthode permet de lire la longueur puis le nombre exact d'octets
	 * 
	 * @param in flux d'entrée depuis l'autre côté de la connexion
	 * @return le tableau d'octets reçu
	 * @throws EOFException si l'autre côté a fermé la connexion
	 * @throws IOException IOException si la longueur annoncée est invalide
	 */
	public static byte[] recevoir (DataInputStream in) throws IOException {
		int longueur = in.readInt();   // lit la longueur recue
		// Vérification de la longeuur lu 
		if (longueur < 0 || longueur > taille_max) {
			throw new IOException ("Tableau refusé : longueur invalide (longueur max : " + taille_max + ")");
		}
		byte[] donnees = new byte[longueur];
		in.readFully(donnees);   // permet de lire exactement longueur du contenu
		return donnees;
	}


}
