package com.lefilou.projecteklipse.companion;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.horror.EklipseConfig;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Serveur d'événements pour les compagnons (PC multi-écran, téléphone
 * Android, page web iOS). Voir docs/PROTOCOLE-COMPAGNONS.md.
 *
 * Sécurité : ne démarre que si le joueur a donné son consentement ET
 * activé les compagnons (/eklipse compagnons oui). Chaque session
 * exige un code d'appairage à 6 chiffres affiché en jeu.
 * Protocole HTTP minimal, sans dépendance externe :
 *   GET /              page web (iOS / navigateur)
 *   GET /events?code=XXXXXX&since=N   événements JSON depuis l'index N
 */
public final class CompanionServer {
	private static final int MAX_EVENTS = 200;
	private static final Deque<String> EVENTS = new ArrayDeque<>();
	private static final AtomicBoolean RUNNING = new AtomicBoolean(false);
	private static ServerSocket socket;
	private static String pairingCode;
	private static long eventIndex;

	private CompanionServer() {
	}

	public static synchronized String start() {
		if (RUNNING.get()) {
			return pairingCode;
		}
		if (!EklipseConfig.companionsEnabled()) {
			return null;
		}
		pairingCode = String.format("%06d", new SecureRandom().nextInt(1_000_000));
		int port = EklipseConfig.companionPort();
		try {
			socket = new ServerSocket(port);
		} catch (IOException e) {
			ProjectEklipse.LOGGER.warn("Serveur compagnon: port {} indisponible", port, e);
			return null;
		}
		RUNNING.set(true);
		Thread thread = new Thread(CompanionServer::acceptLoop, "project-eklipse-companion");
		thread.setDaemon(true);
		thread.start();
		ProjectEklipse.LOGGER.info("Serveur compagnon PROJECT: EKLIPSE sur le port {}", port);
		return pairingCode;
	}

	public static synchronized void stop() {
		RUNNING.set(false);
		pairingCode = null;
		if (socket != null) {
			try {
				socket.close();
			} catch (IOException ignored) {
			}
			socket = null;
		}
	}

	public static boolean isRunning() {
		return RUNNING.get();
	}

	public static String pairingCode() {
		return pairingCode;
	}

	/** Émet un événement horreur vers tous les compagnons appairés. */
	public static void emit(String type, String message) {
		synchronized (EVENTS) {
			eventIndex++;
			String json = "{\"index\":" + eventIndex
					+ ",\"type\":\"" + escape(type)
					+ "\",\"message\":\"" + escape(message)
					+ "\",\"time\":" + System.currentTimeMillis() + "}";
			EVENTS.addLast(json);
			while (EVENTS.size() > MAX_EVENTS) {
				EVENTS.removeFirst();
			}
		}
	}

	private static String escape(String s) {
		return s.replace("\\", "\\\\").replace("\"", "\\\"");
	}

	private static void acceptLoop() {
		while (RUNNING.get()) {
			try {
				Socket client = socket.accept();
				Thread t = new Thread(() -> handle(client), "project-eklipse-companion-client");
				t.setDaemon(true);
				t.start();
			} catch (IOException e) {
				if (RUNNING.get()) {
					ProjectEklipse.LOGGER.warn("Serveur compagnon: accept échoué", e);
				}
			}
		}
	}

	private static void handle(Socket client) {
		try (client;
				BufferedReader in = new BufferedReader(
						new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
				OutputStream out = client.getOutputStream()) {
			String requestLine = in.readLine();
			if (requestLine == null) {
				return;
			}
			String path = requestLine.split(" ").length > 1 ? requestLine.split(" ")[1] : "/";
			if (path.startsWith("/events")) {
				if (!path.contains("code=" + pairingCode)) {
					respond(out, 403, "application/json", "{\"error\":\"code invalide\"}");
					return;
				}
				long since = parseSince(path);
				StringBuilder body = new StringBuilder("{\"events\":[");
				synchronized (EVENTS) {
					boolean first = true;
					for (String event : EVENTS) {
						long idx = Long.parseLong(event.substring(9, event.indexOf(',')));
						if (idx > since) {
							if (!first) {
								body.append(',');
							}
							body.append(event);
							first = false;
						}
					}
				}
				body.append("],\"last\":").append(eventIndex).append('}');
				respond(out, 200, "application/json", body.toString());
			} else {
				respond(out, 200, "text/html; charset=utf-8", CompanionPage.HTML);
			}
		} catch (IOException ignored) {
		}
	}

	private static long parseSince(String path) {
		int i = path.indexOf("since=");
		if (i < 0) {
			return 0;
		}
		String rest = path.substring(i + 6).split("&")[0];
		try {
			return Long.parseLong(rest);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private static void respond(OutputStream out, int status, String type, String body)
			throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		String head = "HTTP/1.1 " + status + " OK\r\nContent-Type: " + type
				+ "\r\nContent-Length: " + bytes.length
				+ "\r\nConnection: close\r\n\r\n";
		out.write(head.getBytes(StandardCharsets.UTF_8));
		out.write(bytes);
		out.flush();
	}
}
