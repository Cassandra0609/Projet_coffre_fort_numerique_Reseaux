import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Cette classe permet de créer un serveur TCP qui communique avec un client
 *
 * Le serveur écoute les connexions sur le port 4444 et attend qu'un client se connecte 
 * Une fois la connexion établie, il peut recevoir et envoyer des tableaux byte grâce à la classe Protocole
 *
 * Les messages reçus sont convertis en texte avec l'encodage UTF-8
 * Le serveur renvoie une réponse au client pour chaque message reçu
 * Lorsque le client envoie le message "bye", le serveur lui répond puis ferme la connexion
 *
 */
public class Serveur {

	/**
	 * Permet d'initialiser le serveur qui attend la connexion d'un client puis gère les échanges de messages jusqu'à la fermeture de la connexion
     *
	 * @param args arguments transmis au programme lors de son lancement
	 */
	public static void main(String[] args) {
		Socket clientSocket = null ;  // socket permettant de communiquer avec le client
		ServerSocket serverSocket = null ;  // // socket serveur attendant les demandes de connexion
		//Création du serveur qui écoute sur le port 444
		try{
			serverSocket = new ServerSocket (4444);
			System.out.println("Serveur en attente de connexion...");
			
			//Attente d'un client et acceptation d'une connexion avec un client
			clientSocket = serverSocket.accept();
			System.out.println("un client est connecté");
			
			//Récupère les données reçu et les lit (flux d'entrée)
			DataInputStream in = new DataInputStream(clientSocket.getInputStream());
			//Envoie les données (flux de sortie)
			DataOutputStream out = new DataOutputStream(clientSocket.getOutputStream());
			
			try {
				while (true) {
					byte [] messageClient = Protocole.recevoir(in);  // reçoit le tableau d'octets envoyé par le client
					System.out.println("Message du client reçu : " + messageClient.length + ", contenu : " + Arrays.toString(messageClient));
					String texteClient = new String(messageClient, StandardCharsets.UTF_8);  // convertit le tableau de bytes reçu en une chaîne de caractères
					System.out.println(" en texte : " + texteClient);
					//Vérifie si le client termine la communication avec "bye"
					if (texteClient.equalsIgnoreCase("bye")) {
						// Envoie le message "bye" au client pour confirmer la fermeture
                        // getBytes() transforme la chaîne de caractères en tableau d'octets
						Protocole.envoyer(out,"bye".getBytes(StandardCharsets.UTF_8));
						break;
					}
					//Réponse au client
					byte[] reponse = ("Bien reçu : " + texteClient).getBytes(StandardCharsets.UTF_8);
					Protocole.envoyer(out, reponse);  // envoie la réponse au client grâce à la méthode envoyer() de la classe Protocole
				}
			}
			catch (EOFException e) {
				System.out.println("Le client a fermé la connexion.");
			}
			
			// Ferme la socket de communication avec le client
			clientSocket.close();
			System.out.println("Le client s'est déconnecté");
			// Ferme la socket serveur : il ne pourra plus accepter de nouvelles connexions
			serverSocket.close();			
			System.out.println("Connexion fermé");
		}
		catch(IOException e) {
			System.out.println("Erreur : " + e.getMessage());;
		}
		System.out.println("Fin du processus Serveur");	}

}
