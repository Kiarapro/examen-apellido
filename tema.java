package tema2;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Scanner;

import org.json.JSONArray;
import org.json.JSONObject;

public class tema {

	static ArrayList<JSONObject> historial = new ArrayList<>();
	static Scanner entrada = new Scanner(System.in);
	static ArrayList<String> listaNombresAgregados = new ArrayList<>();
	static ArrayList<Integer> listaSuscriptoresAgregados = new ArrayList<>();

	static String wrapTexto(String texto, int ancho) {
		StringBuilder sb = new StringBuilder();
		String[] palabras = texto.split(" ");
		int lineaActual = 0;
		for (String palabra : palabras) {
			if (lineaActual + palabra.length() > ancho) {
				sb.append("\n      ");
				lineaActual = 6;
			}
			sb.append(palabra).append(" ");
			lineaActual += palabra.length() + 1;
		}
		return sb.toString().trim();
	}

	// ===================== API =====================

	static String consultarIa(ArrayList<JSONObject> historial) throws Exception {

		JSONArray mensajes = new JSONArray();
		for (JSONObject msg : historial) {
			mensajes.put(msg);
		}

		String requestBody = new JSONObject().put("model", "llama-3.3-70b-versatile").put("max_tokens", 1000)
				.put("messages", mensajes).toString();

		HttpClient client = HttpClient.newHttpClient();
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
				.header("Authorization", "Bearer " + System.getenv("GROQ_API_KEY"))
				.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(requestBody))
				.build();

		HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
		JSONObject json = new JSONObject(response.body());
		return json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
	}

	public static void configurarIA() {
		historial.add(new JSONObject().put("role", "system").put("content",
				"Sos " + "un asistente de communitymanager del canal: conoce los datos y decide estrategia. "
						+ "simpático que responde siempre en español. " + "Tenés acceso a mi lista: "
						+ listaNombresAgregados + "Y también " + listaSuscriptoresAgregados
						+ "Sos conciso y directo."));
	}

	public static void chatearIA() throws Exception {
		System.out.println("=== CHAT CON managerIA ===");
		System.out.println("(escribí 'salir' para terminar)\n");

		// 1. Limpiamos el historial viejo y cargamos el system prompt con los datos
		// actuales
		historial.clear();
		configurarIA();

		// Limpiar el buffer del scanner antes de leer strings
		entrada.nextLine();

		while (true) {
			System.out.print("Vos: "); // Cambiado a System.out para evitar retrasos de consola
			String input = entrada.nextLine();

			if (input.equalsIgnoreCase("salir")) {
				System.out.println("managerIA: ¡Hasta luego!");
				break;
			}

			historial.add(new JSONObject().put("role", "user").put("content", input));

			String respuesta = consultarGroq(historial);
			System.out.println("managerIA: " + wrapTexto(respuesta, 80) + "\n");

			historial.add(new JSONObject().put("role", "assistant").put("content", respuesta));
		}
	}

	private static String consultarGroq(ArrayList<JSONObject> historial) throws Exception {

		// Pasamos la lista de mensajes a un JSONArray (el formato que viaja a Groq)
		JSONArray mensajes = new JSONArray();
		for (JSONObject msg : historial) {
			mensajes.put(msg);
		}

		// Armamos el cuerpo del pedido: qué modelo, largo máximo y la conversación
		// entera
		String requestBody = new JSONObject().put("model", "llama-3.3-70b-versatile") // qué modelo de IA usamos
				.put("max_tokens", 1000) // largo máximo de la respuesta
				.put("messages", mensajes) // todos los mensajes de la charla
				.toString(); // lo convertimos a texto para enviarlo

		HttpClient client = HttpClient.newHttpClient(); // el "cartero" que lleva el pedido
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create("https://api.groq.com/openai/v1/chat/completions")) // a dónde lo mandamos
				.header("Authorization", "Bearer " + System.getenv("GROQ_API_KEY")) // la clave, leída de afuera
				.header("Content-Type", "application/json") // avisamos que mandamos JSON
				.POST(HttpRequest.BodyPublishers.ofString(requestBody))// método POST con el cuerpo armado
				.build(); // construimos el pedido

		// Enviamos y esperamos la respuesta como texto
		HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
		JSONObject json = new JSONObject(response.body()); // convertimos el texto de respuesta en JSON
		// "Entramos" al JSON capa por capa hasta el texto que nos interesa
		return json.getJSONArray("choices") // lista de respuestas
				.getJSONObject(0) // la primera
				.getJSONObject("message") // su mensaje
				.getString("content"); // el texto final de la IA
	}

	// ===================== MAIN =======================

	public static void main(String[] args) throws Exception {

		menu();

	}

	private static void menu() throws Exception {
		int opcion;

		do {
			System.err.println("---MENU---");
			System.out.println("1. Agregar Streamer");
			System.out.println("2. modificar suscriptores");
			System.out.println("3. ordenar suscriptores");
			System.out.println("4.  Mostrar el top 3");
			System.out.println("5. Hablar con la IA");
			System.out.println("0. Salir");
			System.out.print("Opción: ");
			opcion = entrada.nextInt();

			if (opcion < 0 || opcion > 5) {
				System.err.println("opción invalida");
			}

			if (opcion == 1)
				agregarStreamer();
			else if (opcion == 2)
				modificarSuscriptores(listaSuscriptoresAgregados, listaNombresAgregados);
			else if (opcion == 3)
				ordenarPorSuscriptores(listaSuscriptoresAgregados);
			else if (opcion == 4)
				mostrarElTop3(listaSuscriptoresAgregados, listaNombresAgregados);
			else if (opcion == 5)
				chatearIA();
			else if (opcion == 0)
				break;

		} while (true);

	}
	

	private static void mostrarElTop3(ArrayList<Integer> listaSus, ArrayList<String> listaNom) {
		System.out.println("Lista creada por el usuario: ");
		
		if( listaNom.size() < 3 ) {
			System.out.println("Hay menos de 3 seguidores");
			return;
		}
		
		ordenarPorSuscriptores(listaSuscriptoresAgregados);
		
		for (int i = 0; i < 3; i++) {

			System.out.println((i + 1) + ": " + listaNom.get(i));

			System.out.println("suscriptores: " + listaSus.get(i));
		}

	

	}

	private static void ordenarPorSuscriptores(ArrayList<Integer> listaSus) {

		for (int i = 1; i < listaSuscriptoresAgregados.size(); i++) {
	    	int SuscriptoresActuales = listaSuscriptoresAgregados.get(i);
	    	String nombreActual = listaNombresAgregados.get(i);
	        int j = i - 1;
	        while (j >= 0 && listaSuscriptoresAgregados.get(j) > SuscriptoresActuales) {
	        	listaSuscriptoresAgregados.set(j+1, listaSuscriptoresAgregados.get(j));
	        	listaNombresAgregados.set(j+1, listaNombresAgregados.get(j));
	        	
	        	j--;          	            
	        }
	        listaSuscriptoresAgregados.set(j+1, SuscriptoresActuales);
	        listaNombresAgregados.set(j+1, nombreActual);
	        
	        System.out.println("Suscriptores ordenadas"+ SuscriptoresActuales + nombreActual );
	    }
        
	}

	private static void modificarSuscriptores(ArrayList<Integer> listaSus, ArrayList<String> listaNom) {

		System.out.println(listaNom);

		System.out.println("ingrese el nombre del Streamer para modificar sus suscriptores: ");
		String nombre = entrada.next();

		int posi = listaNom.indexOf(nombre);

		if (posi != -1) {
			System.out.print("Nuevos Suscriptores: ");
			int nuevosSus = entrada.nextInt();
			listaSus.set(posi, nuevosSus);
			System.out.println("suscriptores modificados" + nuevosSus);

		}

		else {
			System.err.println("No se encontró ese nombre. Vuelva a intentar");
			nombre = entrada.next();
		}

	}

	private static void agregarStreamer() {

		System.out.println("Escriba 'fin' para terminar");

		while (true) {

			System.out.println("Ingrese el nombre del streamer: ");
			String nombreIngresado = entrada.next();

			if (nombreIngresado.equalsIgnoreCase("fin")) {
				break;
			}
			listaNombresAgregados.add(nombreIngresado);

			System.out.println("Ingrese la cantidad de suscriptores: ");
			int suscriptoresIngresados = entrada.nextInt();

			listaSuscriptoresAgregados.add(suscriptoresIngresados);

			while (suscriptoresIngresados < 0) {

				System.err.println("Negativo NO. Ingrese nuevamente.");
				suscriptoresIngresados = entrada.nextInt();

			}

		}

	}

}
