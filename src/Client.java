import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Cette classe permet de créer un client TCP qui communique avec un serveur
 *
 * Le client se connecte au serveur sur le port 4444 et peut lui envoyer des messages saisis par l'utilisateur au clavier
 * Les messages sont convertis en tableaux de byte avec l'encodage UTF-8 puis envoyés grâce à la classe Protocole
 * Le client reçoit ensuite la réponse du serveur et l'affiche
 * Lorsque l'utilisateur saisit le message "bye", le client termine la communication et ferme la connexion.
 *
 */
public class Client {

	/**
	 * Permet d'établir la connexion avec le serveur, permet à l'utilisateur de saisir et d'envoyer des messages, puis récupère les réponses du serveur
	 * @param args arguments transmis au programme lors de son lancement
	 */
	public static void main(String[] args) {
		Socket echoSocket = null ;   // socket permettant de communiquer avec le serveur
		DataOutputStream out = null ; // le flux de sortie permettant d'envoyer des données au serveur
		DataInputStream in = null ;   // le flux d'entrée permettant de recevoir les données du serveur
		
		try{
			echoSocket = new Socket ("localhost",4444);  // création de la connexion avec le serveur
			System.out.println("Connecté au serveur");
			
			//Envoie les données
			out = new DataOutputStream(echoSocket.getOutputStream()) ;
			
			//Récupère les données reçu et les lit
			in = new DataInputStream(echoSocket.getInputStream());
			
			//Lire ce que l'utilisateur tape au clavier
			BufferedReader clavier = new BufferedReader(new InputStreamReader(System.in));
			
			try {
				String saisie;
				System.out.println("Message à envoyer : ");
				//Lit une ligne au clavier tant que l'utilisateur saisit du texte
				while ((saisie = clavier.readLine()) != null) {				
					byte []messageAEnvoyer = saisie.getBytes(StandardCharsets.UTF_8);  // convertit le texte saisi en tableau de bytes avec l'encodage UTF-8
					Protocole.envoyer(out, messageAEnvoyer);  // envoie le tableau de bytes au serveur grâce à la classe Protocole
					System.out.println("Envoyé : " + messageAEnvoyer.length + ", contenu : " + Arrays.toString(messageAEnvoyer));
					
					//Lit le message du serveur
					byte [] messageServeur = Protocole.recevoir(in);
					System.out.println("Réponse du Serveur : " + messageServeur.length + ", contenu : " + new String(messageServeur, StandardCharsets.UTF_8));
					
					// Vérifie si l'utilisateur a saisi "bye"
					if (saisie.equalsIgnoreCase("bye")) {
						break;
					}
				}		
			}
			catch (EOFException e) {
				System.out.println("Le serveur a fermé la connexion.");
			}
			
			// Ferme le flux de sortie utilisé pour envoyer les données
			out.close();
			// Ferme le flux d'entrée utilisé pour recevoir les données
			in.close();
			// Ferme le lecteur utilisé pour récupérer les saisies au clavier
			clavier.close();
			// Ferme la socket et termine la connexion avec le serveur
			echoSocket.close();
			System.out.println("Connexion fermée");
		}
		catch(UnknownHostException e){
			System.out.println("Destination inconnu : ");
		}
		catch(IOException e) {
			System.out.println("Impossible d'établir la connexion ou connexion perdue");;
		}
		System.out.println("Fin du processus Client");
	}

}
