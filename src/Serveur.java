import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/*
 * 
 */
public class Serveur {

	public static void main(String[] args) {
		Socket clientSocket = null ;
		ServerSocket serverSocket = null ;
		//Création du serveur qui écoute sur le port 444
		try{
			serverSocket = new ServerSocket (4444);
			System.out.println("Serveur en attente de connexion...");
			
			//Attente d'un client et acceptation d'une connexion avec un client
			clientSocket = serverSocket.accept();
			System.out.println("un client est connecté");
			
			//Récupère les données reçu et les lit, il transforme le message d'octet en char
			DataInputStream in = new DataInputStream(clientSocket.getInputStream());
			//Envoie les données
			DataOutputStream out = new DataOutputStream(clientSocket.getOutputStream());
			
			try {
				//Lit le message du client
				while (true) {
					byte [] messageClient = Protocole.recevoir(in);
					System.out.println("Message du client reçu : " + messageClient.length + ", contenu : " + Arrays.toString(messageClient));
					String texteClient = new String(messageClient, StandardCharsets.UTF_8);
					System.out.println(" en texte : " + texteClient);
					//Vérifie si on envoie "bye"
					if (texteClient.equalsIgnoreCase("bye")) {
						Protocole.envoyer(out,"bye".getBytes(StandardCharsets.UTF_8));
						break;
					}
					//Réponse au client
					byte[] reponse = ("Bien reçu : " + texteClient).getBytes(StandardCharsets.UTF_8);
					Protocole.envoyer(out, reponse);
				}
			}
			catch (EOFException e) {
				System.out.println("Le client a fermé la connexion.");
			}
			
			
			clientSocket.close();
			System.out.println("Le client s'est déconnecté");
			serverSocket.close();			
			System.out.println("Connexion fermé");
		}
		catch(IOException e) {
			System.out.println("Erreur : " + e.getMessage());;
		}
		System.out.println("Fin du processus Serveur");	}

}
