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

/*
 * 
 */
public class Client {

	public static void main(String[] args) {
		Socket echoSocket = null ;
		DataOutputStream out = null ;
		DataInputStream in = null ;
		try{
			echoSocket = new Socket ("localhost",4444);
			System.out.println("Connecté au serveur");
			
			//Envoie les données
			out = new DataOutputStream(echoSocket.getOutputStream()) ;
			
			//Récupère les données reçu et les lit, il transforme le message d'octet en char
			in = new DataInputStream(echoSocket.getInputStream());
			
			//Lire ce que l'utilisateur tape au clavier
			BufferedReader clavier = new BufferedReader(new InputStreamReader(System.in));
			
			try {
				String saisie;
				System.out.println("Message à envoyer : ");
				while ((saisie = clavier.readLine()) != null) {				
					byte []messageAEnvoyer = saisie.getBytes(StandardCharsets.UTF_8);
					Protocole.envoyer(out, messageAEnvoyer);
					System.out.println("Envoyé : " + messageAEnvoyer.length + ", contenu : " + Arrays.toString(messageAEnvoyer));
					
					//Lit le message du serveur
					byte [] messageServeur = Protocole.recevoir(in);
					System.out.println("Réponse du Serveur : " + messageServeur.length + ", contenu : " + new String(messageServeur, StandardCharsets.UTF_8));
					
					if (saisie.equalsIgnoreCase("bye")) {
						break;
					}
				}		
			}
			catch (EOFException e) {
				System.out.println("Le serveur a fermé la connexion.");
			}
			
			out.close();
			in.close();
			clavier.close();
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
