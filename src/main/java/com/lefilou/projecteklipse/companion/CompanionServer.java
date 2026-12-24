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
	private static volatile ServerSocket socket;
	private static volatile String pairingCode;
	private static long eventIndex;
	private static final java.util.concurrent.Semaphore CLIENT_SLOTS = new java.util.concurrent.Semaphore(16);
	private static final java.util.concurrent.atomic.AtomicInteger CODE_FAILURES =
			new java.util.concurrent.atomic.AtomicInteger();
	private static volatile long codeLockedUntil;
	/** Appareils appairés vus récemment (IP -> dernier /events valide). */
	private static final java.util.concurrent.ConcurrentHashMap<String, Long> DEVICES =
			new java.util.concurrent.ConcurrentHashMap<>();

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
		synchronized (EVENTS) {
			EVENTS.clear();
			eventIndex = 0;
		}
		RUNNING.set(true);
		ServerSocket serverSocket = socket;
		Thread thread = new Thread(() -> acceptLoop(serverSocket), "project-eklipse-companion");
		thread.setDaemon(true);
		thread.start();
		ProjectEklipse.LOGGER.info("Serveur compagnon PROJECT: EKLIPSE sur le port {}", port);
		return pairingCode;
	}

	public static synchronized void stop() {
		RUNNING.set(false);
		pairingCode = null;
		DEVICES.clear();
		synchronized (EVENTS) {
			EVENTS.clear();
		}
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

	/** Nombre d'appareils appairés actifs (vus il y a moins d'une minute). */
	public static int connectedDevices() {
		long cutoff = System.currentTimeMillis() - 60_000;
		DEVICES.entrySet().removeIf(e -> e.getValue() < cutoff);
		return DEVICES.size();
	}

	/** Adresse IP locale à afficher pour l'appairage (réseau maison). */
	public static String localAddress() {
		try {
			var interfaces = java.net.NetworkInterface.getNetworkInterfaces();
			while (interfaces.hasMoreElements()) {
				var ni = interfaces.nextElement();
				if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
					continue;
				}
				var addresses = ni.getInetAddresses();
				while (addresses.hasMoreElements()) {
					var addr = addresses.nextElement();
					if (addr instanceof java.net.Inet4Address
							&& addr.isSiteLocalAddress()) {
						return addr.getHostAddress();
					}
				}
			}
		} catch (Exception ignored) {
		}
		return "<ip-de-ce-pc>";
	}

	/** Émet un événement horreur vers tous les compagnons appairés. */
	public static void emit(String type, String message) {
		// Rien n'est accumulé compagnons éteints : avant, les anciens
		// événements (screamer compris) étaient rejoués à l'appairage.
		if (!RUNNING.get()) {
			return;
		}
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
		StringBuilder out = new StringBuilder(s.length() + 8);
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
				case '\\' -> out.append("\\\\");
				case '"' -> out.append("\\\"");
				case '\n' -> out.append("\\n");
				case '\r' -> out.append("\\r");
				case '\t' -> out.append("\\t");
				default -> {
					if (c < 0x20) {
						out.append(String.format("\\u%04x", (int) c));
					} else {
						out.append(c);
					}
				}
			}
		}
		return out.toString();
	}

	private static void acceptLoop(ServerSocket serverSocket) {
		while (RUNNING.get()) {
			try {
				Socket client = serverSocket.accept();
				if (!CLIENT_SLOTS.tryAcquire()) {
					client.close();
					continue;
				}
				Thread t = new Thread(() -> {
					try {
						handle(client);
					} finally {
						CLIENT_SLOTS.release();
					}
				}, "project-eklipse-companion-client");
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
		try {
			client.setSoTimeout(5000);
		} catch (IOException ignored) {
		}
		try (client;
				BufferedReader in = new BufferedReader(
						new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
				OutputStream out = client.getOutputStream()) {
			String requestLine = readLineLimited(in, 2048);
			if (requestLine == null) {
				return;
			}
			String path = requestLine.split(" ").length > 1 ? requestLine.split(" ")[1] : "/";
			if (path.startsWith("/events")) {
				if (!codeMatches(path)) {
					respond(out, 403, "application/json", "{\"error\":\"code invalide\"}");
					return;
				}
				DEVICES.put(client.getInetAddress().getHostAddress(),
						System.currentTimeMillis());
				long since = parseSince(path);
				StringBuilder body = new StringBuilder("{\"events\":[");
				long last;
				synchronized (EVENTS) {
					last = eventIndex;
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
				body.append("],\"last\":").append(last).append('}');
				respond(out, 200, "application/json", body.toString());
			} else {
				respond(out, 200, "text/html; charset=utf-8", CompanionPage.HTML);
			}
		} catch (IOException ignored) {
		}
	}

	/** Lecture bornée : readLine() sans limite gonflait la mémoire
	 *  sur une ligne sans \n jusqu'au timeout. */
	private static String readLineLimited(BufferedReader in, int max) throws IOException {
		StringBuilder line = new StringBuilder();
		int c;
		while ((c = in.read()) != -1) {
			if (c == '\n') {
				break;
			}
			if (line.length() >= max) {
				return null;
			}
			if (c != '\r') {
				line.append((char) c);
			}
		}
		return line.length() == 0 && c == -1 ? null : line.toString();
	}

	/** Comparaison exacte du paramètre code (pas de préfixe accepté). */
	private static boolean codeMatches(String path) {
		// Anti brute-force du code à 6 chiffres : 20 échecs = 60 s de blocage.
		if (System.currentTimeMillis() < codeLockedUntil) {
			return false;
		}
		String expected = pairingCode;
		if (expected == null) {
			return false;
		}
		int i = path.indexOf("code=");
		if (i < 0) {
			return false;
		}
		String given = path.substring(i + 5).split("&")[0];
		boolean ok = java.security.MessageDigest.isEqual(
				given.getBytes(StandardCharsets.UTF_8),
				expected.getBytes(StandardCharsets.UTF_8));
		if (ok) {
			CODE_FAILURES.set(0);
		} else if (CODE_FAILURES.incrementAndGet() >= 20) {
			CODE_FAILURES.set(0);
			codeLockedUntil = System.currentTimeMillis() + 60_000;
		}
		return ok;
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
